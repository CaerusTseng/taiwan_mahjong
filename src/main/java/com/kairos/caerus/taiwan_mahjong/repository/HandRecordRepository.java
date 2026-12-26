package com.kairos.caerus.taiwan_mahjong.repository;

import com.kairos.caerus.taiwan_mahjong.entity.HandRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/**
 * 每把胡牌／流局主紀錄存取介面。
 */
public interface HandRecordRepository extends JpaRepository<HandRecord, Long> {

    /**
     * 查詢指定牌局的所有紀錄（依把數與 ID 倒序排列）。
     *
     * @param sessionId 牌局 ID
     * @return 歷史紀錄清單
     */
    List<HandRecord> findBySessionIdOrderByHandNumberDescIdDesc(Long sessionId);

    /**
     * 查詢指定牌局的所有紀錄（依把數與 ID 正序排列）。
     *
     * @param sessionId 牌局 ID
     * @return 歷史紀錄清單
     */
    List<HandRecord> findBySessionIdOrderByHandNumberAscIdAsc(Long sessionId);

    /**
     * 取得指定牌局最新一筆紀錄（常用於復原 Undo 或判斷下一把編號）。
     *
     * @param sessionId 牌局 ID
     * @return 最新一筆紀錄（若尚未開打則為 empty）
     */
    Optional<HandRecord> findFirstBySessionIdOrderByHandNumberDescIdDesc(Long sessionId);
}