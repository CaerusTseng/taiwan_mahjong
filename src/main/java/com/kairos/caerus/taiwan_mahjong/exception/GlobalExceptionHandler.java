package com.kairos.caerus.taiwan_mahjong.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

//    @ExceptionHandler(BusinessException.class)
//    public ResponseEntity> handleBusinessException(BusinessException ex) {
//        ErrorCode ec = ex.getErrorCode();
//        Map<String, Object> body = Map.of(
//                "timestamp", Instant.now().toString(),
//                "code", ec.getCode(),
//                "message", ex.getMessage()
//        );
//        return ResponseEntity.status(ec.getStatus()).body(body);
//    }
}