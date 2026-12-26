package com.kairos.caerus.taiwan_mahjong.controller;

import com.kairos.caerus.taiwan_mahjong.dto.CreateSessionRequest;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import com.kairos.caerus.taiwan_mahjong.service.MatchSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 牌局建立 API。
 */
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class MatchSessionController {

    private final MatchSessionService matchSessionService;

    /**
     * 開新牌局（同時寫入 match_session 與 4 筆 match_seat）。
     */
    @PostMapping
    public ResponseEntity<MatchSession> createSession(
            @Valid @RequestBody CreateSessionRequest request) {
        MatchSession created = matchSessionService.createSession(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}