package com.kairos.caerus.taiwan_mahjong.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 牌局（一將）主檔，對應資料表 {@code match_session}。
 */
@Entity
@Table(name = "match_session")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchSession {

    /**
     * 牌局唯一識別碼（主鍵，自動遞增）。
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 底（例如 100）。
     */
    @Column(name = "base_score", nullable = false)
    private Integer baseScore;

    /**
     * 台（例如 20）。
     */
    @Column(name = "tai_score", nullable = false)
    private Integer taiScore;

    /**
     * 目前風圈：{@code 0}=東、{@code 1}=南、{@code 2}=西、{@code 3}=北。
     */
    @Column(name = "round_wind", nullable = false)
    private Integer roundWind;

    /**
     * 目前莊家座位索引（{@code 0~3}）。
     */
    @Column(name = "dealer_seat_index", nullable = false)
    private Integer dealerSeatIndex;

    /**
     * 連莊數（{@code 0}=初莊，{@code 1}=連 1 拉 1，依此類推）。
     */
    @Column(name = "streak_count", nullable = false)
    private Integer streakCount;

    /**
     * 本把開門骰點數（{@code 3~18}，用於決定正花與門風起點）。
     */
    @Column(name = "dice_total")
    private Integer diceTotal;

    /**
     * 東錢類型：{@code NONE}（不收）、{@code SELF_DRAW}（自摸抽東）、{@code FIXED}（每將固定）。
     */
    @Column(name = "east_fee_type", nullable = false, length = 20)
    private String eastFeeType;

    /**
     * 東錢金額（例如 100）。
     */
    @Column(name = "east_fee_amount", nullable = false)
    private Integer eastFeeAmount;

    /**
     * 牌局狀態：{@code IN_PROGRESS}（進行中）、{@code FINISHED}（已結束）。
     */
    @Column(nullable = false, length = 20)
    private String status;

    /**
     * 骰規啟用開關。
     */
    @Column(name = "dice_rule_enabled", nullable = false)
    private Boolean diceRuleEnabled;

    /**
     * 開局時間。
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.diceRuleEnabled == null) {
            this.diceRuleEnabled = false;
        }
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}