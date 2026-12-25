package com.kairos.caerus.taiwan_mahjong.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * 台數規則設定表，對應資料表 {@code tai_rule}。
 */
@Entity
@Table(name = "tai_rule")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaiRule {

    /**
     * 規則唯一代碼（主鍵，如 {@code PING_HU}、{@code BIG_THREE_DRAGONS}）。
     */
    @Id
    @Column(length = 50)
    private String code;

    /**
     * 規則顯示名稱（如：門清一摸三、平胡）。
     */
    @Column(nullable = false, length = 50)
    private String name;

    /**
     * 規則對應台數。
     */
    @Column(name = "tai_value", nullable = false)
    private Integer taiValue;

    /**
     * 分類：{@code BASIC}、{@code FLOWER}、{@code SPECIAL} 等。
     */
    @Column(nullable = false, length = 30)
    private String category;

    /**
     * 互斥群組（同群組不可並算，如 {@code PING_HU}、{@code DRAGON}、{@code WIND}、{@code CONCEALED_PONGS}）。
     */
    @Column(name = "mutex_group", length = 30)
    private String mutexGroup;

    /**
     * 是否由系統自動計算（{@code true} 代表莊家／連莊等自動計台項目）。
     */
    @Column(name = "is_auto", nullable = false)
    private Boolean isAuto;

    /**
     * 規則啟用開關（{@code true}=啟用，{@code false}=停用）。
     */
    @Column(nullable = false)
    private Boolean enabled;
}