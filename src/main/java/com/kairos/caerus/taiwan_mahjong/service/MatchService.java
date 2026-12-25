package com.kairos.caerus.taiwan_mahjong.service;

import com.kairos.caerus.taiwan_mahjong.entity.MatchSeat;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import com.kairos.caerus.taiwan_mahjong.entity.Player;
import com.kairos.caerus.taiwan_mahjong.repository.HandSettlementRepository;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSeatRepository;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSessionRepository;
import com.kairos.caerus.taiwan_mahjong.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
        // TODO: 1. 檢查 name 是否為 null 或 isBlank()
        // TODO: 2. 去掉前後空白 (trim)，用 playerRepository.findByName(...) 查詢
        // TODO: 3. 查無資料則建立新 Player 並 save
        throw new UnsupportedOperationException("TODO: implement getOrCreatePlayer");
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
        // TODO: 1. 檢核 playerNames 長度必須為 4 且不重複；baseScore / taiScore / eastFeeAmount >= 0
        // TODO: 2. 建立 MatchSession（初始 roundWind=0, dealerSeatIndex=0, streakCount=0, status="IN_PROGRESS"）並存檔
        // TODO: 3. 依序對 4 位玩家呼叫 getOrCreatePlayer(...)，建立 4 筆 MatchSeat (seatIndex = 0~3) 並 saveAll
        throw new UnsupportedOperationException("TODO: implement startNewMatch");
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
        // TODO: 用 matchSessionRepository.findById(sessionId) 查詢，找不到則拋出例外
        throw new UnsupportedOperationException("TODO: implement getSession");
    }

    /**
     * 查詢指定牌局的 4 個座位（依 seatIndex 0~3 排序）。
     *
     * @param sessionId 牌局 ID
     * @return 4 筆座位清單
     */
    @Transactional(readOnly = true)
    public List<MatchSeat> getSeats(Long sessionId) {
        // TODO: 呼叫 matchSeatRepository.findBySessionIdOrderBySeatIndexAsc(sessionId)
        throw new UnsupportedOperationException("TODO: implement getSeats");
    }

    /**
     * 查詢指定牌局各座位的即時淨輸贏（不含東錢）。
     *
     * @param sessionId 牌局 ID
     * @return 每列依序為 {@code [seatIndex, playerName, netAmount]}
     */
    @Transactional(readOnly = true)
    public List<Object[]> getSeatBalances(Long sessionId) {
        // TODO: 呼叫 handSettlementRepository.findSeatBalancesBySessionId(sessionId)
        throw new UnsupportedOperationException("TODO: implement getSeatBalances");
    }

    /**
     * 結束指定牌局，將狀態更新為 {@code FINISHED}。
     *
     * @param sessionId 牌局 ID
     * @return 更新後的 {@link MatchSession}
     */
    @Transactional
    public MatchSession finishMatch(Long sessionId) {
        // TODO: 查詢牌局 -> 檢查是否已結束 -> 設 status = "FINISHED" -> save
        throw new UnsupportedOperationException("TODO: implement finishMatch");
    }
}