package com.kairos.caerus.taiwan_mahjong.repository;

import com.kairos.caerus.taiwan_mahjong.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * 玩家主檔存取介面。
 */
public interface PlayerRepository extends JpaRepository<Player, Long> {

    /**
     * 依玩家名稱查詢玩家資料。
     *
     * @param name 玩家名稱／綽號
     * @return 符合條件的玩家（若無則為 empty）
     */
    Optional<Player> findByName(String name);
}