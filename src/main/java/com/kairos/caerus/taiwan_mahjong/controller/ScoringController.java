package com.kairos.caerus.taiwan_mahjong.controller;

import com.kairos.caerus.taiwan_mahjong.dto.RecordHandRequest;
import com.kairos.caerus.taiwan_mahjong.dto.SessionSummaryResponse;
import com.kairos.caerus.taiwan_mahjong.entity.HandRecord;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import com.kairos.caerus.taiwan_mahjong.service.ScoringService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 牌局計台、結算與復原 API。
 */
@RestController
@RequestMapping("/api/sessions/{sessionId}")
@RequiredArgsConstructor
public class ScoringController {

    private final ScoringService scoringService;

    /**
     * 記錄並結算一把牌局（放槍 / 自摸 / 流局）。
     */
    @PostMapping("/hands")
    public ResponseEntity<HandRecord> recordHand(
            @PathVariable Long sessionId,
            @Valid @RequestBody RecordHandRequest request) {

        HandRecord savedRecord = scoringService.recordAndSettleHand(
                sessionId,
                request.getResultType(),
                request.getWinnerSeatIndex(),
                request.getLoserSeatIndex(),
                request.getRuleCodes(),
                request.getDiceTotal(),
                request.getScoreMultiplier(),
                request.isAdvanceGame()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(savedRecord);
    }

    /**
     * 復原（Undo）指定牌局的最後一把紀錄。
     */
    @PostMapping("/hands/undo")
    public ResponseEntity<HandRecord> undoLastHand(@PathVariable Long sessionId) {
        HandRecord deletedRecord = scoringService.undoLastHand(sessionId);
        return ResponseEntity.ok(deletedRecord);
    }

    /**
     * 查詢指定牌局的 4 家累計總輸贏、總東錢與歷史紀錄。
     */
    @GetMapping("/summary")
    public ResponseEntity<SessionSummaryResponse> getSessionSummary(@PathVariable Long sessionId) {
        return ResponseEntity.ok(scoringService.getSessionSummary(sessionId));
    }

    /**
     * 結束指定牌局（狀態改為 FINISHED，之後不可再記帳）。
     */
    @PostMapping("/finish")
    public ResponseEntity<MatchSession> finishSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(scoringService.finishSession(sessionId));
    }
}