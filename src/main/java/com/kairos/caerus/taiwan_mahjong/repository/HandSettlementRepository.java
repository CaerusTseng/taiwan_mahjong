package com.kairos.caerus.taiwan_mahjong.repository;

import com.kairos.caerus.taiwan_mahjong.entity.HandSettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/**
 * 每把金額異動明細存取介面。
 */
public interface HandSettlementRepository extends JpaRepository<HandSettlement, Long> {

    /**
     * 查詢指定紀錄 ID 的所有座位異動明細。
     *
     * @param handId 紀錄 ID（{@code hand_record.id}）
     * @return 異動明細清單
     */
    List<HandSettlement> findByHandId(Long handId);

    /**
     * 刪除指定紀錄 ID 的所有座位異動明細（用於復原 Undo）。
     *
     * @param handId 紀錄 ID（{@code hand_record.id}）
     */
    void deleteByHandId(Long handId);

    /**
     * 查詢指定牌局各座位的即時淨輸贏（純牌局輸贏，不含東錢）。
     *
     * @param sessionId 牌局 ID
     * @return 每列依序包含 {@code [seatIndex, playerName, netAmount]}
     */
    @Query(value = """
        SELECT ms.seat_index AS seatIndex,
               p.name AS playerName,
               COALESCE(SUM(hs.amount_delta), 0) AS netAmount
        FROM match_seat ms
        JOIN player p ON p.id = ms.player_id
        LEFT JOIN hand_record hr ON hr.session_id = ms.session_id
        LEFT JOIN hand_settlement hs ON hs.hand_id = hr.id AND hs.seat_index = ms.seat_index
        WHERE ms.session_id = :sessionId
        GROUP BY ms.seat_index, p.name
        ORDER BY ms.seat_index
        """, nativeQuery = true)
    List<Object[]> findSeatBalancesBySessionId(@Param("sessionId") Long sessionId);

    /**
     * 依據多筆牌局紀錄 ID 批次查詢對應的結算明細。
     * <p>用於彙整戰績與歷史紀錄時一次撈取資料，避免逐筆查詢產生 N+1 問題。</p>
     *
     * @param handIds 牌局紀錄 ID 清單（{@code hand_record.id}）
     * @return 符合條件的 {@link HandSettlement} 結算明細清單；若無對應資料則回傳空清單
     */
    List<HandSettlement> findByHandIdIn(List<Long> handIds);
}