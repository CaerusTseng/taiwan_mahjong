package com.kairos.caerus.taiwan_mahjong.service;

import com.kairos.caerus.taiwan_mahjong.entity.MatchSeat;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import com.kairos.caerus.taiwan_mahjong.entity.Player;
import com.kairos.caerus.taiwan_mahjong.repository.HandSettlementRepository;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSeatRepository;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSessionRepository;
import com.kairos.caerus.taiwan_mahjong.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 牌局管理服務：負責開新局、玩家建檔/查詢、查詢牌局狀態與各座位即時餘額。
 */
@Service
@RequiredArgsConstructor
public class MatchService {

    private final PlayerRepository playerRepository;
    private final MatchSessionRepository matchSessionRepository;
    private final MatchSeatRepository matchSeatRepository;
    private final HandSettlementRepository handSettlementRepository;

    /**
     * 取得或建立玩家。
     * <p>若名稱已存在則直接回傳該玩家，否則新增一筆玩家紀錄。</p>
     *
     * @param name 玩家名稱／綽號（不可為空白）
     * @return 對應的 {@link Player}
     * @throws IllegalArgumentException 若名稱為 null 或空白
     */
    @Transactional
    public Player getOrCreatePlayer(String name) {

        if (StringUtils.isBlank(name)) {
            throw new IllegalArgumentException("玩家名稱不可為空白");
        }

        String trimmedName = StringUtils.trim(name);

        return playerRepository.findByName(trimmedName)
                .orElseGet(() -> playerRepository.save(
                        Player.builder()
                                .name(trimmedName)
                                .build()
                ));
    }

    /**
     * 開新局（建立 {@code match_session} 與 4 個 {@code match_seat}）。
     *
     * @param baseScore     底（例如 100，必須 >= 0）
     * @param taiScore      台（例如 20，必須 >= 0）
     * @param playerNames   4 位玩家名稱清單（順序即為 seatIndex 0~3，逆時針入座）
     * @param eastFeeType   東錢類型：{@code NONE}、{@code SELF_DRAW}、{@code FIXED}
     * @param eastFeeAmount 東錢金額（必須 >= 0）
     * @return 建立完成的 {@link MatchSession}
     * @throws IllegalArgumentException 若玩家數量不是 4 人、有重複玩家或金額為負數
     */
    @Transactional
    public MatchSession startNewMatch(int baseScore,
                                      int taiScore,
                                      List<String> playerNames,
                                      String eastFeeType,
                                      int eastFeeAmount) {

        // 1-1. 檢核金額與人數
        if (baseScore < 0 || taiScore < 0 || eastFeeAmount < 0) {
            throw new IllegalArgumentException("底 / 台 / 東 金額不可小於 0");
        }
        if (playerNames == null || playerNames.size() != 4) {
            throw new IllegalArgumentException("玩家數量應為四人");
        }

        // 1-2. 先取得/建立 4 位玩家（內部已做 isBlank 檢核與 trim），並用 Set 檢查是否重複
        List<Player> players = playerNames.stream()
                .map(this::getOrCreatePlayer)
                .toList();

        long uniqueCount = players.stream().map(Player::getId).distinct().count();
        if (uniqueCount != 4) {
            throw new IllegalArgumentException("四位玩家不可重複");
        }

        // 2. 建立 MatchSession（初始 index 0 為東家起莊）
        MatchSession matchSession = MatchSession.builder()
                .baseScore(baseScore)
                .taiScore(taiScore)
                .roundWind(0)
                .dealerSeatIndex(0)
                .streakCount(0)
                .eastFeeType(eastFeeType)
                .eastFeeAmount(eastFeeAmount)
                .status("IN_PROGRESS")
                .build();
        MatchSession savedSession = matchSessionRepository.save(matchSession);

        // 3. 建立 4 筆 MatchSeat (seatIndex = 0~3，順序即逆時針座位)
        List<MatchSeat> seats = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            seats.add(MatchSeat.builder()
                    .sessionId(savedSession.getId())
                    .playerId(players.get(i).getId())
                    .seatIndex(i)
                    .build());
        }
        matchSeatRepository.saveAll(seats);

        return savedSession;
    }

    /**
     * 查詢指定牌局資訊。
     *
     * @param sessionId 牌局 ID
     * @return {@link MatchSession}
     * @throws IllegalArgumentException 若牌局不存在
     */
    @Transactional(readOnly = true)
    public MatchSession getSession(Long sessionId) {

        return matchSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("查無此牌局資料"));
    }

    /**
     * 查詢指定牌局的 4 個座位（依 seatIndex 0~3 排序）。
     *
     * @param sessionId 牌局 ID
     * @return 4 筆座位清單
     */
    @Transactional(readOnly = true)
    public List<MatchSeat> getSeats(Long sessionId) {

        if (sessionId == null) {
            throw new IllegalArgumentException("牌局 ID 不可為 null");
        }
        List<MatchSeat> seats = matchSeatRepository.findBySessionIdOrderBySeatIndexAsc(sessionId);
        if (seats.isEmpty()) {
            throw new IllegalArgumentException("查無此牌局的座位資料");
        }
        return seats;
    }

    /**
     * 查詢指定牌局各座位的即時淨輸贏（不含東錢）。
     *
     * @param sessionId 牌局 ID
     * @return 每列依序為 {@code [seatIndex, playerName, netAmount]}
     */
    @Transactional(readOnly = true)
    public List<Object[]> getSeatBalances(Long sessionId) {

        if (sessionId == null) {
            throw new IllegalArgumentException("牌局 ID 不可為 null");
        }
        List<Object[]> objects = handSettlementRepository.findSeatBalancesBySessionId(sessionId);
        if (objects.isEmpty()) {
            throw new IllegalArgumentException("查無此牌局的結算資料");
        }
        return objects;
    }

    /**
     * 結束指定牌局，將狀態更新為 {@code FINISHED}。
     *
     * @param sessionId 牌局 ID
     * @return 更新後的 {@link MatchSession}
     */
    @Transactional
    public MatchSession finishMatch(Long sessionId) {

        if (sessionId == null) {
            throw new IllegalArgumentException("牌局 ID 不可為 null");
        }

        MatchSession matchSession = getSession(sessionId);

        if ("IN_PROGRESS".equals(matchSession.getStatus())) {
            matchSession.setStatus("FINISHED");
            matchSessionRepository.save(matchSession);
            return matchSession;
        } else {
            throw new IllegalArgumentException("牌局已結束");
        }
    }
}