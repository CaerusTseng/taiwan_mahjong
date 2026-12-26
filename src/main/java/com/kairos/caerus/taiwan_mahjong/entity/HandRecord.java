package com.kairos.caerus.taiwan_mahjong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 每一把胡牌／流局主紀錄（快照），對應資料表 {@code hand_record}。
 */
@Entity
@Table(name = "hand_record")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HandRecord {

    /**
     * 紀錄唯一識別碼（主鍵，自動遞增）。
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 所屬牌局 ID（關聯 {@code match_session.id}）。
     */
    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    /**
     * 本將第幾把（{@code 1, 2, 3...}）。
     */
    @Column(name = "hand_number", nullable = false)
    private Integer handNumber;

    /**
     * 當把風圈快照：{@code 0}=東、{@code 1}=南、{@code 2}=西、{@code 3}=北。
     */
    @Column(name = "round_wind", nullable = false)
    private Integer roundWind;

    /**
     * 當把莊家座位快照（{@code 0~3}）。
     */
    @Column(name = "dealer_seat_index", nullable = false)
    private Integer dealerSeatIndex;

    /**
     * 當把連莊數快照。
     */
    @Column(name = "streak_count", nullable = false)
    private Integer streakCount;

    /**
     * 當把開門骰點快照（{@code 3~18}）。
     */
    @Column(name = "dice_total")
    private Integer diceTotal;

    /**
     * 當把骰規（{@code 1~3}）。
     */
    @Builder.Default
    @Column(name = "score_multiplier", nullable = false)
    private Integer scoreMultiplier = 1;

    /**
     * 結果類型：{@code WIN}（胡牌）、{@code SELF_DRAW}（自摸）、{@code DRAW}（流局）。
     */
    @Column(name = "result_type", nullable = false, length = 20)
    private String resultType;

    /**
     * 胡牌／自摸者座位索引（流局為 {@code null}）。
     */
    @Column(name = "winner_seat_index")
    private Integer winnerSeatIndex;

    /**
     * 放槍者座位索引（自摸或流局為 {@code null}）。
     */
    @Column(name = "loser_seat_index")
    private Integer loserSeatIndex;

    /**
     * 本把總台數。
     */
    @Column(name = "total_tai", nullable = false)
    private Integer totalTai;

    /**
     * 勾選的規則代碼快照（逗號分隔，如 {@code PING_HU,FLOWER}）。
     */
    @Column(name = "selected_rules", length = 500)
    private String selectedRules;

    /**
     * 本把實際抽收的東錢金額。
     */
    @Column(name = "east_fee_charged", nullable = false)
    private Integer eastFeeCharged;

    /**
     * 紀錄建立時間。
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}