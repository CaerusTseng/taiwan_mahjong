package com.kairos.caerus.taiwan_mahjong.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 開新牌局請求參數。
 */
@Data
public class CreateSessionRequest {

    @Min(value = 0, message = "底分不可為負數")
    private int baseScore = 100;

    @Min(value = 0, message = "台分不可為負數")
    private int taiScore = 20;

    @Pattern(regexp = "NONE|SELF_DRAW|FIXED", message = "eastFeeType 僅支援 NONE、SELF_DRAW、FIXED")
    private String eastFeeType = "NONE";

    @Min(value = 0, message = "東錢金額不可為負數")
    private int eastFeeAmount = 0;

    private boolean diceRuleEnabled = false;

    /**
     * 4 位玩家 ID 清單，索引 0~3 依序對應 東、南、西、北。
     */
    @NotNull(message = "必須指定 4 位玩家")
    @Size(min = 4, max = 4, message = "一將必須剛好 4 位玩家")
    private List<Long> seatPlayerIds;
}