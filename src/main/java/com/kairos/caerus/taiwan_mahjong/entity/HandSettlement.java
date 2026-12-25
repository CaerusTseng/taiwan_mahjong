package com.kairos.caerus.taiwan_mahjong.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * 每一把的每人金額異動明細（零和帳務，每把加總為 0），對應資料表 {@code hand_settlement}。
 */
@Entity
@Table(name = "hand_settlement")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HandSettlement {

    /**
     * 流水號（主鍵，自動遞增）。
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 所屬紀錄 ID（關聯 {@code hand_record.id}）。
     */
    @Column(name = "hand_id", nullable = false)
    private Long handId;

    /**
     * 座位索引（{@code 0~3}）。
     */
    @Column(name = "seat_index", nullable = false)
    private Integer seatIndex;

    /**
     * 金額異動：贏家為正數（{@code +}），輸家為負數（{@code -}）。
     */
    @Column(name = "amount_delta", nullable = false)
    private Integer amountDelta;
}