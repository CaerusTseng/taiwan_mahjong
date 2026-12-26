package com.kairos.caerus.taiwan_mahjong.service;

import com.kairos.caerus.taiwan_mahjong.dto.CreateSessionRequest;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSeat;
import com.kairos.caerus.taiwan_mahjong.entity.MatchSession;
import com.kairos.caerus.taiwan_mahjong.entity.Player;
import com.kairos.caerus.taiwan_mahjong.exception.BusinessException;
import com.kairos.caerus.taiwan_mahjong.exception.ErrorCode;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSeatRepository;
import com.kairos.caerus.taiwan_mahjong.repository.MatchSessionRepository;
import com.kairos.caerus.taiwan_mahjong.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 牌局建立與座位分配服務。
 */
@Service
@RequiredArgsConstructor
public class MatchSessionService {

    private final MatchSessionRepository matchSessionRepository;
    private final MatchSeatRepository matchSeatRepository;
    private final PlayerRepository playerRepository;

    /**
     * 建立新牌局並寫入東南西北 4 個座位的玩家對應。
     *
     * @param req 開局設定（底、台、東錢、骰規與 4 位玩家 ID）
     * @return 建立完成的 {@link MatchSession}
     */
    @Transactional
    public MatchSession createSession(CreateSessionRequest req) {
        List<Long> seatPlayerIds = req.getSeatPlayerIds();

        // 1. 檢查 4 個座位必須為 4 位不重複且非空的玩家
        Set<Long> uniquePlayerIds = new HashSet<>(seatPlayerIds);
        if (uniquePlayerIds.size() != 4 || uniquePlayerIds.contains(null)) {
            throw new BusinessException(ErrorCode.INVALID_ARGUMENT, "4 個座位必須選擇 4 位不重複的玩家");
        }

        // 2. 確認玩家皆存在於資料庫
        List<Player> players = playerRepository.findAllById(uniquePlayerIds);
        if (players.size() != 4) {
            throw new BusinessException(ErrorCode.INVALID_ARGUMENT, "包含不存在的玩家 ID");
        }

        // 3. 建立空牌局（東風圈、座位 0 當莊、連 0）
        MatchSession session = MatchSession.builder()
                .baseScore(req.getBaseScore())
                .taiScore(req.getTaiScore())
                .roundWind(0)
                .dealerSeatIndex(0)
                .streakCount(0)
                .eastFeeType(req.getEastFeeType())
                .eastFeeAmount("NONE".equals(req.getEastFeeType()) ? 0 : req.getEastFeeAmount())
                .diceRuleEnabled(req.isDiceRuleEnabled())
                .status("IN_PROGRESS")
                .build();

        MatchSession savedSession = matchSessionRepository.save(session);

        // 4. 寫入 4 筆 match_seat（索引 0~3 依序對應 東、南、西、北）
        List<MatchSeat> seats = new ArrayList<>(4);
        for (int seatIndex = 0; seatIndex < 4; seatIndex++) {
            MatchSeat seat = new MatchSeat();
            seat.setSessionId(savedSession.getId());
            seat.setPlayerId(seatPlayerIds.get(seatIndex));
            seat.setSeatIndex(seatIndex);
            seats.add(seat);
        }
        matchSeatRepository.saveAll(seats);

        return savedSession;
    }
}