package com.kairos.caerus.taiwan_mahjong.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 系統業務錯誤碼集中管理。
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // ===== 通用／參數類 =====

    /** 400 BAD_REQUEST：參數錯誤（例如必要欄位為 null 或格式不符） */
    INVALID_ARGUMENT(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", "參數錯誤"),





    // ===== 玩家與牌局類 =====

    /** 400 BAD_REQUEST：玩家名稱不可為空白 */
    PLAYER_NAME_BLANK(HttpStatus.BAD_REQUEST, "PLAYER_NAME_BLANK", "玩家名稱不可為空白"),

    /** 400 BAD_REQUEST：玩家數量應為四人 */
    INVALID_PLAYER_COUNT(HttpStatus.BAD_REQUEST, "INVALID_PLAYER_COUNT", "玩家數量應為四人"),

    /** 400 BAD_REQUEST：四位玩家不可重複 */
    DUPLICATE_PLAYER(HttpStatus.BAD_REQUEST, "DUPLICATE_PLAYER", "四位玩家不可重複"),

    /** 400 BAD_REQUEST：底 / 台 / 東 金額不可小於 0 */
    INVALID_SCORE_AMOUNT(HttpStatus.BAD_REQUEST, "INVALID_SCORE_AMOUNT", "底 / 台 / 東 金額不可小於 0"),

    /** 404 NOT_FOUND：查無此牌局 */
    MATCH_NOT_FOUND(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "查無此牌局"),

    /** 409 CONFLICT：牌局已結束 */
    MATCH_ALREADY_FINISHED(HttpStatus.CONFLICT, "MATCH_ALREADY_FINISHED", "牌局已結束"),





    // ===== 結算與規則類 =====

    /** 400 BAD_REQUEST：包含未知或已停用的規則 */
    RULE_NOT_FOUND(HttpStatus.BAD_REQUEST, "RULE_NOT_FOUND", "包含未知或已停用的規則"),

    /** 400 BAD_REQUEST：違反規則互斥限制 */
    RULE_MUTEX_VIOLATION(HttpStatus.BAD_REQUEST, "RULE_MUTEX_VIOLATION", "違反規則互斥限制"),

    /** 400 BAD_REQUEST：骰規倍數設定錯誤 */
    MULTIPLIER_VIOLATION(HttpStatus.BAD_REQUEST, "MULTIPLIER_VIOLATION", "骰規倍數設定錯誤"),

    /** 409 CONFLICT：目前沒有任何紀錄可復原 */
    NO_HAND_TO_UNDO(HttpStatus.CONFLICT, "NO_HAND_TO_UNDO", "目前沒有任何紀錄可復原");

    private final HttpStatus status;
    private final String code;
    private final String defaultMessage;
}