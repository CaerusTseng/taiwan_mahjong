package com.kairos.caerus.taiwan_mahjong.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

/**
 * 記錄並結算一把牌局的請求參數。
 */
@Data
public class RecordHandRequest {

    /**
     * 結果類型：{@code WIN}（胡牌）、{@code SELF_DRAW}（自摸）、{@code DRAW}（流局）。
     */
    @NotBlank(message = "resultType 不可為空")
    @Pattern(regexp = "WIN|SELF_DRAW|DRAW", message = "resultType 僅支援 WIN、SELF_DRAW、DRAW")
    private String resultType;

    /**
     * 胡牌／自摸者座位索引（0~3；流局時為 null）。
     */
    @Min(value = 0, message = "winnerSeatIndex 必須介於 0~3")
    @Max(value = 3, message = "winnerSeatIndex 必須介於 0~3")
    private Integer winnerSeatIndex;

    /**
     * 放槍者座位索引（0~3；自摸或流局時為 null）。
     */
    @Min(value = 0, message = "loserSeatIndex 必須介於 0~3")
    @Max(value = 3, message = "loserSeatIndex 必須介於 0~3")
    private Integer loserSeatIndex;

    /**
     * 手動勾選的規則代碼清單（不含自動莊家/連莊台；屁胡或流局可為空）。
     */
    private List<String> ruleCodes;

    /**
     * 當把開門骰點（3~18；可為 null）。
     */
    @Min(value = 3, message = "diceTotal 必須介於 3~18")
    @Max(value = 18, message = "diceTotal 必須介於 3~18")
    private Integer diceTotal;

    /**
     * 當把倍率（預設 1；如豹子可為 2）。
     */
    @Min(value = 1, message = "scoreMultiplier 至少為 1")
    private int scoreMultiplier = 1;

    /**
     * 是否推進牌局狀態（預設 true；如七搶一收錢後繼續打則傳入 false）。
     */
    private boolean advanceGame = true;
}