package dev.barrikeit.service.dto;

import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.model.domain.Game;
import dev.barrikeit.util.enums.RatingCategory;
import java.time.OffsetDateTime;
import java.util.UUID;

/** A game without its PGN (use {@code GET /games/{id}/pgn} for the moves). */
public record GameDto(
    UUID id,
    String white,
    String black,
    String timeControl,
    RatingCategory category,
    VariationType variant,
    boolean rated,
    GameStatus status,
    String result,
    String termination,
    OffsetDateTime startedAt,
    OffsetDateTime endedAt,
    Integer plyCount,
    Integer whiteRatingBefore,
    Integer whiteRatingAfter,
    Integer blackRatingBefore,
    Integer blackRatingAfter,
    UUID rematchOf) {

  public static GameDto from(Game g) {
    return new GameDto(
        g.getId(),
        g.getWhite().getUsername(),
        g.getBlack().getUsername(),
        g.getTimeControl(),
        g.getCategory(),
        g.getVariant(),
        g.isRated(),
        g.getStatus(),
        g.getResult(),
        g.getTermination(),
        g.getStartedAt(),
        g.getEndedAt(),
        g.getPlyCount(),
        g.getWhiteRatingBefore(),
        g.getWhiteRatingAfter(),
        g.getBlackRatingBefore(),
        g.getBlackRatingAfter(),
        g.getRematchOf());
  }
}
