package com.kairos.caerus.taiwan_mahjong.repository;

import com.kairos.caerus.taiwan_mahjong.entity.TaiRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 台數規則設定表存取介面。
 */
public interface TaiRuleRepository extends JpaRepository<TaiRule, String> {

    /**
     * 查詢所有啟用中的台數規則。
     *
     * @return 啟用中的規則清單
     */
    List<TaiRule> findByEnabledTrue();
}