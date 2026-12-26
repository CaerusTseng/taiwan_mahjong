package com.kairos.caerus.taiwan_mahjong.repository;

import com.kairos.caerus.taiwan_mahjong.entity.MatchSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 牌局座位表存取介面。
 */
public interface MatchSeatRepository extends JpaRepository<MatchSeat, Long> {

    /**
     * 依牌局 ID 查詢 4 個座位資料（依座位索引遞增排序）。
     *
     * @param sessionId 牌局 ID
     * @return 座位清單（seatIndex 0~3）
     */
    List<MatchSeat> findBySessionIdOrderBySeatIndexAsc(Long sessionId);

    List<MatchSeat> findBySessionId(Long sessionId);
}