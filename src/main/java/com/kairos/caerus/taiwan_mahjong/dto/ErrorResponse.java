package com.kairos.caerus.taiwan_mahjong.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 全域 API 統一錯誤回應格式。
 */
@Data
@Builder
public class ErrorResponse {

    private String code;
    private String message;
    private LocalDateTime timestamp;
}