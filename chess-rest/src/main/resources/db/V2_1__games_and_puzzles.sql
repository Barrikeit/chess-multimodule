-- Games are played in server memory and written ONCE, when they end (pgn holds the whole game).
-- Statuses / categories / colours are stored as the enum names used by chess-lib and chess-core.

CREATE TABLE user_ratings
(
    id           UUID                     NOT NULL DEFAULT gen_random_uuid(), -- unique rating identifier
    id_user      UUID                     NOT NULL,                           -- fk -> users.id
    category     VARCHAR(20)              NOT NULL,                           -- BULLET, BLITZ, RAPID or CLASSICAL
    rating       INTEGER                  NOT NULL DEFAULT 1500,              -- current elo for the category
    games_played INTEGER                  NOT NULL DEFAULT 0,                 -- rated games counted in this category
    updated_at   TIMESTAMP WITH TIME ZONE NULL                                -- last time the rating changed
);

CREATE TABLE games
(
    id                  UUID                     NOT NULL DEFAULT gen_random_uuid(), -- unique game identifier
    id_white            UUID                     NOT NULL,                           -- fk -> users.id (plays white)
    id_black            UUID                     NOT NULL,                           -- fk -> users.id (plays black)
    time_control        VARCHAR(30)              NOT NULL,                           -- PGN TimeControl tag, e.g. '300+3'
    category            VARCHAR(20)              NOT NULL,                           -- BULLET, BLITZ, RAPID or CLASSICAL
    variant             VARCHAR(10)              NOT NULL DEFAULT 'NORMAL',          -- NORMAL or CHESS960
    rated               BOOLEAN                  NOT NULL DEFAULT true,              -- whether the result changes ratings
    initial_fen         VARCHAR(100)             NULL,                               -- start position, null = standard
    status              VARCHAR(30)              NOT NULL DEFAULT 'IN_PROGRESS',     -- chess-lib GameStatus
    result              VARCHAR(7)               NULL,                               -- '1-0', '0-1', '1/2-1/2' or '*'
    termination         VARCHAR(255)             NULL,                               -- human readable end reason
    started_at          TIMESTAMP WITH TIME ZONE NOT NULL,                           -- when the game started
    ended_at            TIMESTAMP WITH TIME ZONE NULL,                               -- when the game ended
    pgn                 TEXT                     NULL,                               -- full game, null until it ends
    ply_count           INTEGER                  NULL,                               -- half-moves played
    white_rating_before INTEGER                  NULL,                               -- rated games only
    white_rating_after  INTEGER                  NULL,
    black_rating_before INTEGER                  NULL,
    black_rating_after  INTEGER                  NULL,
    id_rematch_of       UUID                     NULL                                -- fk -> games.id (game this rematches)
);

CREATE TABLE challenges
(
    id              UUID                     NOT NULL DEFAULT gen_random_uuid(), -- unique challenge identifier
    id_creator      UUID                     NOT NULL,                           -- fk -> users.id (who posted it)
    id_opponent     UUID                     NULL,                               -- fk -> users.id, null = open to anyone
    time_control    VARCHAR(30)              NOT NULL,                           -- PGN TimeControl tag, e.g. '300+3'
    category        VARCHAR(20)              NOT NULL,                           -- BULLET, BLITZ, RAPID or CLASSICAL
    variant         VARCHAR(10)              NOT NULL DEFAULT 'NORMAL',          -- NORMAL or CHESS960
    color           VARCHAR(10)              NOT NULL DEFAULT 'RANDOM',          -- creator colour: WHITE, BLACK or RANDOM
    rated           BOOLEAN                  NOT NULL DEFAULT true,              -- whether the result changes ratings
    min_rating      INTEGER                  NULL,                               -- acceptable opponent rating range
    max_rating      INTEGER                  NULL,
    status          VARCHAR(20)              NOT NULL DEFAULT 'OPEN',            -- OPEN, ACCEPTED, DECLINED, CANCELLED, EXPIRED
    id_game         UUID                     NULL,                               -- fk -> games.id, set when accepted
    id_rematch_of   UUID                     NULL,                               -- fk -> games.id, set for rematch offers
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,                           -- when the challenge was posted
    expires_at      TIMESTAMP WITH TIME ZONE NOT NULL                            -- after this it can no longer be accepted
);

CREATE TABLE puzzles
(
    id          BIGINT                   NOT NULL,              -- unique puzzle identifier (puzzles_seq)
    description VARCHAR(255)             NOT NULL,              -- shown to the player, e.g. 'White to move. Mate in one.'
    fen         VARCHAR(100)             NOT NULL,              -- position BEFORE the setup move
    setup_move  VARCHAR(5)               NULL,                  -- opponent's intro move in UCI, e.g. 'h8g8'
    solution    VARCHAR(500)             NOT NULL,              -- UCI plies after the setup, player first, space separated
    rating      INTEGER                  NOT NULL DEFAULT 1500, -- difficulty
    themes      VARCHAR(255)             NULL,                  -- comma separated tags, e.g. 'mateIn1,backRank'
    enabled     BOOLEAN                  NOT NULL DEFAULT true, -- hidden from players when false
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP WITH TIME ZONE NULL
);

CREATE TABLE user_puzzles
(
    id              UUID                     NOT NULL DEFAULT gen_random_uuid(), -- unique progress identifier
    id_user         UUID                     NOT NULL,                           -- fk -> users.id
    id_puzzle       BIGINT                   NOT NULL,                           -- fk -> puzzles.id
    solved          BOOLEAN                  NOT NULL DEFAULT false,             -- solved at least once
    attempts        INTEGER                  NOT NULL DEFAULT 0,                 -- how many times it was tried
    first_solved_at TIMESTAMP WITH TIME ZONE NULL,                               -- when it was first solved
    last_attempt_at TIMESTAMP WITH TIME ZONE NULL                                -- most recent attempt
);

ALTER TABLE user_ratings
    ADD CONSTRAINT pk_user_ratings PRIMARY KEY (id),
    ADD CONSTRAINT uq_user_ratings UNIQUE (id_user, category),
    ADD CONSTRAINT fk_ratings_user FOREIGN KEY (id_user) REFERENCES users (id) ON DELETE CASCADE;

ALTER TABLE games
    ADD CONSTRAINT pk_games PRIMARY KEY (id),
    ADD CONSTRAINT ck_games_players CHECK (id_white <> id_black),
    ADD CONSTRAINT fk_games_white FOREIGN KEY (id_white) REFERENCES users (id),
    ADD CONSTRAINT fk_games_black FOREIGN KEY (id_black) REFERENCES users (id),
    ADD CONSTRAINT fk_games_rematch FOREIGN KEY (id_rematch_of) REFERENCES games (id);

ALTER TABLE challenges
    ADD CONSTRAINT pk_challenges PRIMARY KEY (id),
    ADD CONSTRAINT fk_challenges_creator FOREIGN KEY (id_creator) REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_challenges_opponent FOREIGN KEY (id_opponent) REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_challenges_game FOREIGN KEY (id_game) REFERENCES games (id),
    ADD CONSTRAINT fk_challenges_rematch FOREIGN KEY (id_rematch_of) REFERENCES games (id);

ALTER TABLE puzzles
    ADD CONSTRAINT pk_puzzles PRIMARY KEY (id);

ALTER TABLE user_puzzles
    ADD CONSTRAINT pk_user_puzzles PRIMARY KEY (id),
    ADD CONSTRAINT uq_user_puzzles UNIQUE (id_user, id_puzzle),
    ADD CONSTRAINT fk_userpuz_user FOREIGN KEY (id_user) REFERENCES users (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_userpuz_puzzle FOREIGN KEY (id_puzzle) REFERENCES puzzles (id) ON DELETE CASCADE;

-- "One live game per player" spans two columns (white OR black), which a unique index cannot express,
-- so GameService enforces it (under a lock on both users). These speed up that lookup and the history.
CREATE INDEX idx_games_white ON games (id_white);
CREATE INDEX idx_games_black ON games (id_black);
CREATE INDEX idx_games_ended_at ON games (ended_at);
CREATE INDEX idx_challenges_status ON challenges (status, expires_at);
CREATE INDEX idx_challenges_creator ON challenges (id_creator);
CREATE INDEX idx_user_puzzles_user ON user_puzzles (id_user);

CREATE SEQUENCE IF NOT EXISTS puzzles_seq START WITH 1 INCREMENT BY 1;
