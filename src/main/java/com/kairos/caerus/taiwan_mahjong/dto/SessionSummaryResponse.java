package com.kairos.caerus.taiwan_mahjong.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 牌局總結與歷史紀錄回應 DTO。
 */
@Data
@Builder
public class SessionSummaryResponse {

    private Long sessionId;
    private String status;
    private Integer roundWind;
    private Integer dealerSeatIndex;
    private Integer streakCount;

    /**
     * 座位索引 (0~3) 對應的玩家名稱，例如 {0: "AA", 1: "BB", 2: "CC", 3: "DD"}。
     */
    private Map<Integer, String> seatNames;

    /**
     * 4 家累計總輸贏（Key: seatIndex 0~3, Value: 累計淨輸贏金額）。
     */
    private Map<Integer, Integer> totalScores;

    /**
     * 本局累計抽收的總東錢金額。
     */
    private Integer totalEastFee;

    /**
     * 每一把的歷史紀錄（依 handNumber 由小到大排序）。
     */
    private List<HandHistoryItem> hands;

    @Data
    @Builder
    public static class HandHistoryItem {
        private Long handId;
        private Integer handNumber;
        private Integer roundWind;
        private Integer dealerSeatIndex;
        private Integer streakCount;
        private Integer diceTotal;
        private Integer scoreMultiplier;
        private String resultType;
        private Integer winnerSeatIndex;
        private Integer loserSeatIndex;
        private Integer totalTai;
        private String selectedRules;
        private Integer eastFeeCharged;

        /**
         * 該把 4 家各自的金額變動（Key: seatIndex 0~3, Value: amountDelta）。
         */
        private Map<Integer, Integer> seatDeltas;
    }
}