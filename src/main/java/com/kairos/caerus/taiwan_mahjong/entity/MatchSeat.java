package com.kairos.caerus.taiwan_mahjong.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * 牌局座位表（一將 4 位玩家），對應資料表 {@code match_seat}。
 */
@Entity
@Table(name = "match_seat")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchSeat {

    /**
     * 流水號（主鍵，自動遞增）。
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
     * 玩家 ID（關聯 {@code player.id}）。
     */
    @Column(name = "player_id", nullable = false)
    private Long playerId;

    /**
     * 固定入座順序（{@code 0~3}，逆時針）。
     */
    @Column(name = "seat_index", nullable = false)
    private Integer seatIndex;
}