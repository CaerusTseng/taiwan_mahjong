package com.kairos.caerus.taiwan_mahjong.service;

import com.kairos.caerus.taiwan_mahjong.dto.SessionSummaryResponse;
import com.kairos.caerus.taiwan_mahjong.entity.*;
import com.kairos.caerus.taiwan_mahjong.exception.BusinessException;
import com.kairos.caerus.taiwan_mahjong.exception.ErrorCode;
import com.kairos.caerus.taiwan_mahjong.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 核心計台與結算引擎：負責規則互斥驗證、總台數計算、零和金額結算、
 * 莊家/連莊/風圈推進，以及復原（Undo）最後一把紀錄。
 */
@Service
@RequiredArgsConstructor
public class ScoringService {

    private final MatchSessionRepository matchSessionRepository;
    private final TaiRuleRepository taiRuleRepository;
    private final HandRecordRepository handRecordRepository;
    private final HandSettlementRepository handSettlementRepository;
    private final MatchSeatRepository matchSeatRepository;
    private final PlayerRepository playerRepository;


    /**
     * 驗證所選規則是否合法（包含：規則是否存在且啟用、同一 {@code mutex_group} 不可重複勾選）。
     *
     * @param ruleCodes 玩家勾選的規則代碼清單
     * @return 通過驗證的 {@link TaiRule} 清單（若未勾選任何規則則回傳空清單）
     * @throws BusinessException 若有未知規則、已停用規則或違反互斥群組限制
     */
    public List<TaiRule> validateAndLoadRules(List<String> ruleCodes) {
        // 1. 過濾空集合情況（屁胡 or 流局，未勾選任何牌型規則時直接回傳不可變空清單）
        if (CollectionUtils.isEmpty(ruleCodes)) {
            return Collections.emptyList();
        }

        // 2-1. 先對傳入的代碼去重，避免前端重複傳入相同代碼導致後續 size 比對誤判
        Set<String> uniqueCodes = new HashSet<>(ruleCodes);

        // 2-2. 查出資料庫中對應的 TaiRule
        List<TaiRule> rules = taiRuleRepository.findAllById(uniqueCodes);

        // 2-3. 檢查是否每一個代碼都有查到；若有缺失，將找不到的代碼帶入錯誤訊息方便除錯
        if (rules.size() != uniqueCodes.size()) {
            Set<String> missingCodes = new HashSet<>(uniqueCodes);
            for (TaiRule rule : rules) {
                missingCodes.remove(rule.getCode());
            }
            throw new BusinessException(
                    ErrorCode.RULE_NOT_FOUND,
                    "查無對應的規則代碼：" + missingCodes
            );
        }

        // 3 & 4. 單次遍歷檢查：規則是否啟用，以及非空白的 mutexGroup 是否有重複
        Map<String, String> seenMutexGroups = new HashMap<>(); // Key: mutexGroup, Value: 首次出現的 ruleCode
        for (TaiRule rule : rules) {
            // 3. 使用 Boolean.TRUE.equals() 避免 enabled 為 null 時自動拆箱拋出 NPE
            if (!Boolean.TRUE.equals(rule.getEnabled())) {
                throw new BusinessException(
                        ErrorCode.RULE_NOT_FOUND,
                        "規則已停用或狀態異常：" + rule.getCode()
                );
            }

            // 4. 沒有設定互斥群組的規則直接跳過
            String mutexGroup = rule.getMutexGroup();
            if (StringUtils.isBlank(mutexGroup)) {
                continue;
            }

            // putIfAbsent 若回傳非 null，代表該互斥群組先前已被另一條規則佔用
            String existingRuleCode = seenMutexGroups.putIfAbsent(mutexGroup, rule.getCode());
            if (existingRuleCode != null) {
                throw new BusinessException(
                        ErrorCode.RULE_MUTEX_VIOLATION,
                        String.format("規則 [%s] 與 [%s] 屬於同一個互斥群組 (%s)，不可同時勾選",
                                existingRuleCode, rule.getCode(), mutexGroup)
                );
            }
        }

        return rules;
    }

    /**
     * 計算莊家與連莊相關的自動台數（採「連 N 拉 N」主流算法：連 0=+1, 連 1=+3, 連 2=+5...）。
     * <p>若該筆輸贏的對象兩者皆非莊家，則回傳 0。</p>
     *
     * @param dealerSeatIndex 當把莊家座位（0~3）
     * @param streakCount     當把連莊數（0 起算）
     * @param seatA           參與結算的座位 A（如贏家）
     * @param seatB           參與結算的座位 B（如輸家）
     * @return 應加計的莊家／連莊台數
     */
    public int calculateDealerBonusTai(int dealerSeatIndex, int streakCount, int seatA, int seatB) {
        // 1. 若 seatA != dealerSeatIndex && seatB != dealerSeatIndex，回傳 0
        // 2. 莊家 1 台 + 連 N 拉 N (streakCount * 2) => 1 + (streakCount * 2)
        if (seatA != dealerSeatIndex && seatB != dealerSeatIndex) {
            return 0;
        }
        return 1 + (Math.max(0, streakCount) * 2);
    }

    /**
     * 計算單一對家之間的應付金額。
     * <p>公式：{@code (baseScore + totalTai * taiScore) * scoreMultiplier}</p>
     *
     * @param baseScore       底
     * @param taiScore        台
     * @param totalTai        該對家之間的總台數（牌型台數 + 莊家/連莊加成）
     * @param scoreMultiplier 本把倍率（預設 1；如豹子可為 2）
     * @return 單人應付金額（正整數）
     * @throws BusinessException 若有底 / 台 / 東 金額小於 0、骰規倍數設定錯誤
     */
    public int calculatePairAmount(int baseScore, int taiScore, int totalTai, int scoreMultiplier) {
        // 依公式計算並回傳（記得防呆 scoreMultiplier 至少為 1）
        if (baseScore < 0 || taiScore < 0) {
            throw new BusinessException(ErrorCode.INVALID_SCORE_AMOUNT);
        }
        if (scoreMultiplier < 1) {
            throw new BusinessException(ErrorCode.MULTIPLIER_VIOLATION);
        }

        int safeTai = Math.max(0, totalTai);
        return (baseScore + taiScore * safeTai) * scoreMultiplier;
    }

    /**
     * 記錄並結算一把牌局（支援胡牌 WIN、自摸 SELF_DRAW、流局 DRAW），並寫入 {@code hand_record} 與 {@code hand_settlement}。
     * <p>寫入前必須驗證該把 4 筆 {@code amount_delta} 加總必須為 0（零和防呆）。</p>
     *
     * @param sessionId       牌局 ID
     * @param resultType      結果類型：{@code WIN}、{@code SELF_DRAW}、{@code DRAW}
     * @param winnerSeatIndex 胡牌/自摸者座位（流局為 null）
     * @param loserSeatIndex  放槍者座位（自摸或流局為 null）
     * @param ruleCodes       勾選的規則代碼清單（不含自動莊家/連莊台）
     * @param diceTotal       當把開門骰點（可為 null）
     * @param scoreMultiplier 當把倍率（預設 1，如豹子為 2）
     * @param advanceGame     是否推進牌局狀態（一般情況為 true；若為「七搶一收錢後繼續打」則傳入 false）
     * @return 建立完成的 {@link HandRecord}
     * @throws BusinessException 查無牌局 / 牌局已結束 / 參數錯誤
     */
    @Transactional
    public HandRecord recordAndSettleHand(Long sessionId,
                                          String resultType,
                                          Integer winnerSeatIndex,
                                          Integer loserSeatIndex,
                                          List<String> ruleCodes,
                                          Integer diceTotal,
                                          int scoreMultiplier,
                                          boolean advanceGame) {
        // 1. 取得 MatchSession 並確認狀態為 IN_PROGRESS
        MatchSession currentSession = matchSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATCH_NOT_FOUND));

        if (!"IN_PROGRESS".equals(currentSession.getStatus())) {
            throw new BusinessException(ErrorCode.MATCH_ALREADY_FINISHED);
        }

        // 確保倍率至少為 1（預設 1，如豹子為 2）
        int effectiveMultiplier = Math.max(1, scoreMultiplier);

        // 2. 驗證 ruleCodes 並加總手動勾選的基礎台數 (baseRuleTai)
        List<TaiRule> rules = validateAndLoadRules(ruleCodes);
        int baseRuleTai = 0;
        for (TaiRule rule : rules) {
            baseRuleTai += rule.getTaiValue();
        }

        // 3. 取得下一把的 handNumber（查上一筆紀錄 + 1，沒有則為 1）
        int nextHandNumber = handRecordRepository
                .findFirstBySessionIdOrderByHandNumberDescIdDesc(sessionId)
                .map(lastHand -> lastHand.getHandNumber() + 1)
                .orElse(1);

        int dealerSeat = currentSession.getDealerSeatIndex();
        int streakCount = currentSession.getStreakCount();
        int baseScore = currentSession.getBaseScore();
        int taiScore = currentSession.getTaiScore();

        // 4. 依 resultType 計算 4 個座位的 amountDelta（索引 0~3 對應座位）
        int[] amountDeltas = new int[4];
        int totalTaiForRecord = baseRuleTai;
        int eastFeeCharged = 0; // 本把實際抽收的東錢快照（僅自摸時依開局設定帶入）

        switch (resultType) {
            case "DRAW" ->
                // 流局：無人贏錢，4 家變動皆為 0，不抽東錢
                    totalTaiForRecord = 0;
            case "WIN" -> {
                // 放槍（胡牌）：檢查贏家、輸家座位合法且不能同一人
                if (winnerSeatIndex == null || loserSeatIndex == null
                        || winnerSeatIndex < 0 || winnerSeatIndex > 3
                        || loserSeatIndex < 0 || loserSeatIndex > 3
                        || winnerSeatIndex.equals(loserSeatIndex)) {
                    throw new BusinessException(ErrorCode.INVALID_ARGUMENT, "胡牌時贏家與放槍者座位不合法");
                }

                int dealerBonusTai = calculateDealerBonusTai(dealerSeat, streakCount, winnerSeatIndex, loserSeatIndex);
                totalTaiForRecord = baseRuleTai + dealerBonusTai;

                int amount = calculatePairAmount(baseScore, taiScore, totalTaiForRecord, effectiveMultiplier);
                amountDeltas[winnerSeatIndex] += amount;
                amountDeltas[loserSeatIndex] -= amount;
            }
            case "SELF_DRAW" -> {
                // 自摸：檢查贏家座位合法
                if (winnerSeatIndex == null || winnerSeatIndex < 0 || winnerSeatIndex > 3) {
                    throw new BusinessException(ErrorCode.INVALID_ARGUMENT, "自摸時贏家座位不合法");
                }

                int maxDealerBonus = 0;
                for (int loser = 0; loser < 4; loser++) {
                    if (loser == winnerSeatIndex) {
                        continue;
                    }
                    int dealerBonusTai = calculateDealerBonusTai(dealerSeat, streakCount, winnerSeatIndex, loser);
                    maxDealerBonus = Math.max(maxDealerBonus, dealerBonusTai);

                    int pairTotalTai = baseRuleTai + dealerBonusTai;
                    int amount = calculatePairAmount(baseScore, taiScore, pairTotalTai, effectiveMultiplier);
                    amountDeltas[winnerSeatIndex] += amount;
                    amountDeltas[loser] -= amount;
                }
                // 紀錄上以該把最高台數（含莊家/連莊加成）留存
                totalTaiForRecord = baseRuleTai + maxDealerBonus;

                // 自摸時依開局設定帶入實際抽收的東錢（單獨記錄於 HandRecord，不影響下方 4 家輸贏零和驗證）
                eastFeeCharged = Math.max(0, currentSession.getEastFeeAmount());
            }
            case null, default ->
                    throw new BusinessException(ErrorCode.INVALID_ARGUMENT, "不支援的結果類型：" + resultType);
        }

        // 5. 零和防呆：4 家牌局輸贏金額變動加總必須為 0
        int sum = 0;
        for (int delta : amountDeltas) {
            sum += delta;
        }
        if (sum != 0) {
            throw new BusinessException(ErrorCode.INVALID_ARGUMENT, "結算金額加總不為零：" + sum);
        }

        // 6. 儲存 HandRecord（快照當下的風圈、莊家、連莊數、骰點、當把倍率、總台數、規則代碼與實際抽收東錢）
        String selectedRulesStr = rules.stream()
                .map(TaiRule::getCode)
                .collect(java.util.stream.Collectors.joining(","));

        HandRecord record = new HandRecord();
        record.setSessionId(sessionId);
        record.setHandNumber(nextHandNumber);
        record.setRoundWind(currentSession.getRoundWind());
        record.setDealerSeatIndex(dealerSeat);
        record.setStreakCount(streakCount);
        record.setDiceTotal(diceTotal);
        record.setScoreMultiplier(effectiveMultiplier); // 寫入當把倍率（如豹子為 2）
        record.setResultType(resultType);
        record.setWinnerSeatIndex(winnerSeatIndex);
        record.setLoserSeatIndex(loserSeatIndex);
        record.setTotalTai(totalTaiForRecord);
        record.setSelectedRules(selectedRulesStr);
        record.setEastFeeCharged(eastFeeCharged);

        HandRecord savedRecord = handRecordRepository.save(record);

        // 7. 儲存 4 筆 HandSettlement（記錄各座位的淨輸贏金額）
        List<HandSettlement> settlements = new ArrayList<>(4);
        for (int seat = 0; seat < 4; seat++) {
            HandSettlement settlement = new HandSettlement();
            settlement.setHandId(savedRecord.getId());
            settlement.setSeatIndex(seat);
            settlement.setAmountDelta(amountDeltas[seat]);
            settlements.add(settlement);
        }
        handSettlementRepository.saveAll(settlements);

        // 8. 若 advanceGame == true，推進牌局狀態（莊家/連莊/風圈）並儲存 MatchSession
        if (advanceGame) {
            advanceSessionState(currentSession, resultType, winnerSeatIndex);
            matchSessionRepository.save(currentSession);
        }

        return savedRecord;
    }

    /**
     * 依本把結果推進牌局狀態（莊家、連莊數、風圈）。
     * <ul>
     *   <li>流局（DRAW）：連莊數 +1，不換莊。</li>
     *   <li>莊家胡牌／自摸：連莊數 +1，不換莊。</li>
     *   <li>閒家胡牌／自摸：連莊數歸 0，莊家順移至下一位 {@code (dealer + 1) % 4}；
     *       若莊家回到 0（一圈結束），則 {@code roundWind = (roundWind + 1) % 4}。</li>
     * </ul>
     *
     * @param session         牌局主檔物件（直接更新欄位）
     * @param resultType      結果類型：{@code WIN}、{@code SELF_DRAW}、{@code DRAW}
     * @param winnerSeatIndex 贏家座位（流局為 null）
     */
    public void advanceSessionState(MatchSession session, String resultType, Integer winnerSeatIndex) {
        int dealer = session.getDealerSeatIndex();

        // 1. 流局（DRAW）或莊家胡牌／自摸：連莊數 +1，莊家與風圈皆不變
        if ("DRAW".equals(resultType) || Objects.equals(winnerSeatIndex, dealer)) {
            session.setStreakCount(session.getStreakCount() + 1);
            return;
        }

        // 2. 閒家胡牌／自摸：連莊數歸 0，莊家順移至下一位
        session.setStreakCount(0);
        int nextDealer = (dealer + 1) % 4;
        session.setDealerSeatIndex(nextDealer);

        // 若莊家回到 0（一圈結束），風圈推進（東0 -> 南1 -> 西2 -> 北3 -> 東0）
        if (nextDealer == 0) {
            session.setRoundWind((session.getRoundWind() + 1) % 4);
        }
    }

    /**
     * 復原（Undo）指定牌局的最後一把紀錄，並將 {@code match_session} 還原為該把之前的快照狀態。
     *
     * @param sessionId 牌局 ID
     * @return 被刪除的最後一把 {@link HandRecord}
     * @throws BusinessException     若查無對應牌局 / 若該牌局目前沒有任何紀錄可復原
     */
    @Transactional
    public HandRecord undoLastHand(Long sessionId) {

        // 1. 取得該牌局最後一筆 HandRecord（與 recordAndSettleHand 使用同一條排序查詢，找不到則拋 IllegalStateException）
        HandRecord lastHand = handRecordRepository
                .findFirstBySessionIdOrderByHandNumberDescIdDesc(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NO_HAND_TO_UNDO, "，sessionId=" + sessionId));

        // 2. 取得 MatchSession 並將狀態還原回這筆 HandRecord 結算前的快照值
        MatchSession currentSession = matchSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATCH_NOT_FOUND));

        currentSession.setRoundWind(lastHand.getRoundWind());
        currentSession.setDealerSeatIndex(lastHand.getDealerSeatIndex());
        currentSession.setStreakCount(lastHand.getStreakCount());
        currentSession.setDiceTotal(lastHand.getDiceTotal());
        matchSessionRepository.save(currentSession);

        // 3. 先刪除該把關聯的 4 筆結算明細（避免觸發外鍵約束錯誤）
        handSettlementRepository.deleteByHandId(lastHand.getId());

        // 4. 再刪除該把主紀錄
        handRecordRepository.delete(lastHand);

        return lastHand;
    }

    /**
     * 查詢指定牌局的 4 家累計總輸贏、總東錢與完整歷史紀錄。
     *
     * @param sessionId 牌局 ID
     * @return {@link SessionSummaryResponse}
     */
    @Transactional(readOnly = true)
    public SessionSummaryResponse getSessionSummary(Long sessionId) {
        // 1. 取得牌局主檔
        MatchSession session = matchSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATCH_NOT_FOUND));

        // 2. 初始化 4 家累計總輸贏（確保即使 0 把紀錄也都會有 0~3 這 4 個座位）
        Map<Integer, Integer> totalScores = new LinkedHashMap<>();
        for (int seat = 0; seat < 4; seat++) {
            totalScores.put(seat, 0);
        }

        // 3. 取得座位名稱（提前到這裡，確保 0 把紀錄時也能回傳玩家名字）
        Map<Integer, String> seatNames = new HashMap<>();
        List<MatchSeat> seats = matchSeatRepository.findBySessionId(sessionId);
        if (!seats.isEmpty()) {
            Map<Long, String> playerMap = playerRepository.findAllById(
                    seats.stream().map(MatchSeat::getPlayerId).toList()
            ).stream().collect(Collectors.toMap(Player::getId, Player::getName));

            for (MatchSeat seat : seats) {
                seatNames.put(
                        seat.getSeatIndex(),
                        playerMap.getOrDefault(seat.getPlayerId(), "座位" + seat.getSeatIndex())
                );
            }
        }

        // 4. 撈出該局所有 HandRecord（由舊到新）
        List<HandRecord> records = handRecordRepository
                .findBySessionIdOrderByHandNumberAscIdAsc(sessionId);

        if (records.isEmpty()) {
            return SessionSummaryResponse.builder()
                    .sessionId(session.getId())
                    .status(session.getStatus())
                    .roundWind(session.getRoundWind())
                    .dealerSeatIndex(session.getDealerSeatIndex())
                    .streakCount(session.getStreakCount())
                    .totalScores(totalScores)
                    .totalEastFee(0)
                    .hands(Collections.emptyList())
                    .seatNames(seatNames)
                    .build();
        }

        // 5. 一次撈出所有相關的 HandSettlement，避免迴圈內逐筆查 DB (N+1)
        List<Long> handIds = records.stream().map(HandRecord::getId).toList();
        List<HandSettlement> allSettlements = handSettlementRepository.findByHandIdIn(handIds);

        // 依 handId 分組
        Map<Long, List<HandSettlement>> settlementsByHandId = new HashMap<>();
        for (HandSettlement s : allSettlements) {
            settlementsByHandId
                    .computeIfAbsent(s.getHandId(), k -> new ArrayList<>())
                    .add(s);
        }

        // 6. 彙整每一把紀錄與 4 家總輸贏、總東錢
        int totalEastFee = 0;
        List<SessionSummaryResponse.HandHistoryItem> historyItems = new ArrayList<>(records.size());

        for (HandRecord record : records) {
            totalEastFee += record.getEastFeeCharged() == null ? 0 : record.getEastFeeCharged();

            Map<Integer, Integer> seatDeltas = new LinkedHashMap<>();
            for (int seat = 0; seat < 4; seat++) {
                seatDeltas.put(seat, 0);
            }

            List<HandSettlement> handSettlements = settlementsByHandId.getOrDefault(record.getId(), Collections.emptyList());
            for (HandSettlement s : handSettlements) {
                seatDeltas.put(s.getSeatIndex(), s.getAmountDelta());
                totalScores.put(s.getSeatIndex(), totalScores.get(s.getSeatIndex()) + s.getAmountDelta());
            }

            historyItems.add(SessionSummaryResponse.HandHistoryItem.builder()
                    .handId(record.getId())
                    .handNumber(record.getHandNumber())
                    .roundWind(record.getRoundWind())
                    .dealerSeatIndex(record.getDealerSeatIndex())
                    .streakCount(record.getStreakCount())
                    .diceTotal(record.getDiceTotal())
                    .scoreMultiplier(record.getScoreMultiplier() == null ? 1 : record.getScoreMultiplier()) // 👈 補上這一行
                    .resultType(record.getResultType())
                    .winnerSeatIndex(record.getWinnerSeatIndex())
                    .loserSeatIndex(record.getLoserSeatIndex())
                    .totalTai(record.getTotalTai())
                    .selectedRules(record.getSelectedRules())
                    .eastFeeCharged(record.getEastFeeCharged())
                    .seatDeltas(seatDeltas)
                    .build());
        }

        return SessionSummaryResponse.builder()
                .sessionId(session.getId())
                .status(session.getStatus())
                .roundWind(session.getRoundWind())
                .dealerSeatIndex(session.getDealerSeatIndex())
                .streakCount(session.getStreakCount())
                .totalScores(totalScores)
                .totalEastFee(totalEastFee)
                .hands(historyItems)
                .seatNames(seatNames)
                .build();
    }

    /**
     * 結束指定牌局，將狀態從 {@code IN_PROGRESS} 更新為 {@code FINISHED}。
     * <p>結束後該牌局將不可再新增胡牌／流局紀錄或進行結算變更。</p>
     *
     * @param sessionId 牌局 ID
     * @return 更新狀態後的 {@link MatchSession}
     * @throws BusinessException 若查無牌局或牌局已結束
     */
    @Transactional
    public MatchSession finishSession(Long sessionId) {
        MatchSession session = matchSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MATCH_NOT_FOUND));

        if (!"IN_PROGRESS".equals(session.getStatus())) {
            throw new BusinessException(ErrorCode.MATCH_ALREADY_FINISHED);
        }

        session.setStatus("FINISHED");
        return matchSessionRepository.save(session);
    }
}