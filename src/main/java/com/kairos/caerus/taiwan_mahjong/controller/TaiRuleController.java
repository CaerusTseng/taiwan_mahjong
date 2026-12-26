package com.kairos.caerus.taiwan_mahjong.controller;

import com.kairos.caerus.taiwan_mahjong.entity.TaiRule;
import com.kairos.caerus.taiwan_mahjong.repository.TaiRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 台數規則查詢 API。
 */
@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
public class TaiRuleController {

    private final TaiRuleRepository taiRuleRepository;

    /**
     * 取得所有已啟用且非自動計算（供前端手動勾選）的台數規則。
     */
    @GetMapping
    public ResponseEntity<List<TaiRule>> getManualRules() {
        List<TaiRule> rules = taiRuleRepository.findAll().stream()
                .filter(r -> Boolean.TRUE.equals(r.getEnabled()) && !Boolean.TRUE.equals(r.getIsAuto()))
                .toList();
        return ResponseEntity.ok(rules);
    }
}