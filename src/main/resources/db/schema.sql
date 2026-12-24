-- 1. 玩家主檔
CREATE TABLE IF NOT EXISTS player (
                                      id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
                                      name               VARCHAR(50) NOT NULL UNIQUE,
                                      created_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. 台數規則設定表
CREATE TABLE IF NOT EXISTS tai_rule (
                                        code               VARCHAR(50) PRIMARY KEY,
                                        name               VARCHAR(50) NOT NULL,
                                        tai_value          INT         NOT NULL,
                                        category           VARCHAR(30) NOT NULL,
                                        mutex_group        VARCHAR(30),
                                        is_auto            BOOLEAN     NOT NULL DEFAULT FALSE,
                                        enabled            BOOLEAN     NOT NULL DEFAULT TRUE
);

-- 3. 牌局（一將）主檔
CREATE TABLE IF NOT EXISTS match_session (
                                             id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
                                             base_score         INT         NOT NULL DEFAULT 100,
                                             tai_score          INT         NOT NULL DEFAULT 20,
                                             round_wind         INT         NOT NULL DEFAULT 0,
                                             dealer_seat_index  INT         NOT NULL DEFAULT 0,
                                             streak_count       INT         NOT NULL DEFAULT 0,
                                             dice_total         INT,
                                             east_fee_type      VARCHAR(20) NOT NULL DEFAULT 'NONE',
                                             east_fee_amount    INT         NOT NULL DEFAULT 0,
                                             status             VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
                                             created_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. 牌局座位表（一將 4 個人）
CREATE TABLE IF NOT EXISTS match_seat (
                                          id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
                                          session_id         BIGINT NOT NULL,
                                          player_id          BIGINT NOT NULL,
                                          seat_index         INT    NOT NULL,
                                          CONSTRAINT uk_session_seat   UNIQUE (session_id, seat_index),
                                          CONSTRAINT uk_session_player UNIQUE (session_id, player_id),
                                          CONSTRAINT fk_seat_session   FOREIGN KEY (session_id) REFERENCES match_session(id),
                                          CONSTRAINT fk_seat_player    FOREIGN KEY (player_id)  REFERENCES player(id)
);

-- 5. 每一把的胡牌／流局主紀錄
CREATE TABLE IF NOT EXISTS hand_record (
                                           id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
                                           session_id         BIGINT      NOT NULL,
                                           hand_number        INT         NOT NULL,
                                           round_wind         INT         NOT NULL,
                                           dealer_seat_index  INT         NOT NULL,
                                           streak_count       INT         NOT NULL,
                                           dice_total         INT,
                                           result_type        VARCHAR(20) NOT NULL,
                                           winner_seat_index  INT,
                                           loser_seat_index   INT,
                                           total_tai          INT         NOT NULL DEFAULT 0,
                                           selected_rules     VARCHAR(500),
                                           east_fee_charged   INT         NOT NULL DEFAULT 0,
                                           created_at         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                           CONSTRAINT fk_hand_session FOREIGN KEY (session_id) REFERENCES match_session(id)
);

-- 6. 每一把的每人金額異動明細（零和：每把加總必定為 0）
CREATE TABLE IF NOT EXISTS hand_settlement (
                                               id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
                                               hand_id            BIGINT NOT NULL,
                                               seat_index         INT    NOT NULL,
                                               amount_delta       INT    NOT NULL,
                                               CONSTRAINT fk_settlement_hand FOREIGN KEY (hand_id) REFERENCES hand_record(id)
);

-- ==========================================
-- 資料表與欄位中文註解 (H2 COMMENT ON)
-- ==========================================
-- @formatter:off

-- 1. player
COMMENT ON TABLE  player            IS '玩家主檔';
COMMENT ON COLUMN player.id         IS '玩家唯一識別碼（主鍵，自動遞增）';
COMMENT ON COLUMN player.name       IS '玩家名稱／綽號（唯一不可重複）';
COMMENT ON COLUMN player.created_at IS '建立時間';

-- 2. tai_rule
COMMENT ON TABLE  tai_rule             IS '台數規則設定表';
COMMENT ON COLUMN tai_rule.code        IS '規則唯一代碼（主鍵）';
COMMENT ON COLUMN tai_rule.name        IS '規則顯示名稱（如：門清一摸三、平胡）';
COMMENT ON COLUMN tai_rule.tai_value   IS '台數';
COMMENT ON COLUMN tai_rule.category    IS '分類：BASIC, FLOWER, SPECIAL 等';
COMMENT ON COLUMN tai_rule.mutex_group IS '互斥群組（同群組不能並算，如 PING_HU）';
COMMENT ON COLUMN tai_rule.is_auto     IS '是否由系統自動計算（TRUE=莊家/連莊等）';
COMMENT ON COLUMN tai_rule.enabled     IS '規則啟用開關（TRUE=啟用, FALSE=停用）';

-- 3. match_session
COMMENT ON TABLE  match_session                   IS '牌局（一將）主檔';
COMMENT ON COLUMN match_session.id                IS '牌局唯一識別碼（主鍵，自動遞增）';
COMMENT ON COLUMN match_session.base_score        IS '底（例如 100）';
COMMENT ON COLUMN match_session.tai_score         IS '台（例如 20）';
COMMENT ON COLUMN match_session.round_wind        IS '目前風圈：0=東, 1=南, 2=西, 3=北';
COMMENT ON COLUMN match_session.dealer_seat_index IS '目前莊家座位索引（0~3）';
COMMENT ON COLUMN match_session.streak_count      IS '連莊數（0=初莊, 1=連1拉1...）';
COMMENT ON COLUMN match_session.dice_total        IS '本把開門骰點數（3~18，決定正花與門風起點）';
COMMENT ON COLUMN match_session.east_fee_type     IS '東錢類型：NONE（不收）, SELF_DRAW（自摸抽東）, FIXED（每將固定）';
COMMENT ON COLUMN match_session.east_fee_amount   IS '東錢金額（例如 100）';
COMMENT ON COLUMN match_session.status            IS '牌局狀態：IN_PROGRESS（進行中）, FINISHED（已結束）';
COMMENT ON COLUMN match_session.created_at        IS '開局時間';

-- 4. match_seat
COMMENT ON TABLE  match_seat            IS '牌局座位表（一將 4 個人）';
COMMENT ON COLUMN match_seat.id         IS '流水號（主鍵，自動遞增）';
COMMENT ON COLUMN match_seat.session_id IS '所屬牌局 ID（關聯 match_session.id）';
COMMENT ON COLUMN match_seat.player_id  IS '玩家 ID（關聯 player.id）';
COMMENT ON COLUMN match_seat.seat_index IS '固定入座順序（0~3，逆時針）';

-- 5. hand_record
COMMENT ON TABLE  hand_record                   IS '每一把的胡牌／流局主紀錄';
COMMENT ON COLUMN hand_record.id                IS '紀錄唯一識別碼（主鍵，自動遞增）';
COMMENT ON COLUMN hand_record.session_id        IS '所屬牌局 ID（關聯 match_session.id）';
COMMENT ON COLUMN hand_record.hand_number       IS '本將第幾把（1, 2, 3...）';
COMMENT ON COLUMN hand_record.round_wind        IS '當把風圈快照（0=東, 1=南, 2=西, 3=北）';
COMMENT ON COLUMN hand_record.dealer_seat_index IS '當把莊家座位快照（0~3）';
COMMENT ON COLUMN hand_record.streak_count      IS '當把連莊數快照';
COMMENT ON COLUMN hand_record.dice_total        IS '當把開門骰點快照（3~18）';
COMMENT ON COLUMN hand_record.result_type       IS '結果類型：WIN（胡牌）, SELF_DRAW（自摸）, DRAW（流局）';
COMMENT ON COLUMN hand_record.winner_seat_index IS '胡牌／自摸者座位（流局為 NULL）';
COMMENT ON COLUMN hand_record.loser_seat_index  IS '放槍者座位（自摸或流局為 NULL）';
COMMENT ON COLUMN hand_record.total_tai         IS '本把總台數';
COMMENT ON COLUMN hand_record.selected_rules    IS '勾選的規則代碼快照（逗號分隔，如 PING_HU,FLOWER）';
COMMENT ON COLUMN hand_record.east_fee_charged  IS '本把實際抽收的東錢金額';
COMMENT ON COLUMN hand_record.created_at        IS '紀錄建立時間';

-- 6. hand_settlement
COMMENT ON TABLE  hand_settlement              IS '每一把的每人金額異動明細（零和：每把加總必定為 0）';
COMMENT ON COLUMN hand_settlement.id           IS '流水號（主鍵，自動遞增）';
COMMENT ON COLUMN hand_settlement.hand_id      IS '所屬紀錄 ID（關聯 hand_record.id）';
COMMENT ON COLUMN hand_settlement.seat_index   IS '座位索引（0~3）';
COMMENT ON COLUMN hand_settlement.amount_delta IS '金額異動：贏家為正數（+），輸家為負數（-）';

-- @formatter:on