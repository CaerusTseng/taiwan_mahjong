package com.kairos.caerus.taiwan_mahjong.repository;

import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 牌局主檔存取介面。
 */
public interface MatchSessionRepository extends JpaRepository<MatchSession, Long> {

    /**
     * 依狀態查詢牌局並依開局時間倒序排列。
     *
     * @param status 牌局狀態（如 {@code IN_PROGRESS}、{@code FINISHED}）
     * @return 符合狀態的牌局清單
     */
    List<MatchSession> findByStatusOrderByCreatedAtDesc(String status);
}