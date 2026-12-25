package com.kairos.caerus.taiwan_mahjong.service;

import com.kairos.caerus.taiwan_mahjong.entity.HandRecord;
import com.kairos.caerus.taiwan_mahjong.entity.HandSettlement;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import com.kairos.caerus.taiwan_mahjong.entity.TaiRule;
import com.kairos.caerus.taiwan_mahjong.repository.HandRecordRepository;
import com.kairos.caerus.taiwan_mahjong.repository.HandSettlementRepository;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSessionRepository;
import com.kairos.caerus.taiwan_mahjong.repository.TaiRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

    /**
     * 驗證所選規則是否合法（包含：規則是否存在且啟用、同一 {@code mutex_group} 不可重複勾選）。
     *
     * @param ruleCodes 玩家勾選的規則代碼清單
     * @return 通過驗證的 {@link TaiRule} 清單
     * @throws IllegalArgumentException 若有未知規則、已停用規則或違反互斥群組
     */
    public List<TaiRule> validateAndLoadRules(List<String> ruleCodes) {
        // TODO: 1. 過濾空集合情況
        // TODO: 2. 查出資料庫中對應的 TaiRule（可先用 taiRuleRepository.findAllById(ruleCodes)）
        // TODO: 3. 檢查每一筆是否都存在且 enabled == true
        // TODO: 4. 用 Set<String> 或 Map<String, String> 檢查非 null 的 mutexGroup 是否有重複
        throw new UnsupportedOperationException("TODO: implement validateAndLoadRules");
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
        // TODO: 1. 若 seatA != dealerSeatIndex && seatB != dealerSeatIndex，回傳 0
        // TODO: 2. 莊家 1 台 + 連 N 拉 N (streakCount * 2) => 1 + (streakCount * 2)
        throw new UnsupportedOperationException("TODO: implement calculateDealerBonusTai");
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
     */
    public int calculatePairAmount(int baseScore, int taiScore, int totalTai, int scoreMultiplier) {
        // TODO: 依公式計算並回傳（記得防呆 scoreMultiplier 至少為 1）
        throw new UnsupportedOperationException("TODO: implement calculatePairAmount");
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
        // TODO: 1. 取得 MatchSession 並確認狀態為 IN_PROGRESS
        // TODO: 2. 驗證 ruleCodes 並加總手動勾選的基礎台數 (baseRuleTai)
        // TODO: 3. 取得下一把的 handNumber（查上一筆紀錄 + 1，沒有則為 1）
        // TODO: 4. 依 resultType 計算 4 個座位的 amountDelta（WIN / SELF_DRAW / DRAW）
        // TODO: 5. 零和防呆：assert sum(amountDelta) == 0
        // TODO: 6. 儲存 HandRecord（快照當下的 roundWind, dealerSeatIndex, streakCount, diceTotal, totalTai, selectedRules）
        // TODO: 7. 儲存 4 筆 HandSettlement
        // TODO: 8. 若 advanceGame == true，呼叫 advanceSessionState(...) 並儲存 MatchSession
        throw new UnsupportedOperationException("TODO: implement recordAndSettleHand");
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
        // TODO: 依 Javadoc 三種情況更新 session 的 streakCount, dealerSeatIndex, roundWind
        throw new UnsupportedOperationException("TODO: implement advanceSessionState");
    }

    /**
     * 復原（Undo）指定牌局的最後一把紀錄，並將 {@code match_session} 還原為該把之前的快照狀態。
     *
     * @param sessionId 牌局 ID
     * @return 被刪除的最後一把 {@link HandRecord}
     * @throws IllegalStateException 若該牌局目前沒有任何紀錄可復原
     */
    @Transactional
    public HandRecord undoLastHand(Long sessionId) {
        // TODO: 1. 取得該牌局最後一筆 HandRecord（找不到則拋 IllegalStateException）
        // TODO: 2. 把 MatchSession 的 roundWind, dealerSeatIndex, streakCount, diceTotal 還原回這筆 HandRecord 的快照值並 save
        // TODO: 3. 呼叫 handSettlementRepository.deleteByHandId(lastHand.getId())
        // TODO: 4. 呼叫 handRecordRepository.delete(lastHand)
        throw new UnsupportedOperationException("TODO: implement undoLastHand");
    }
}