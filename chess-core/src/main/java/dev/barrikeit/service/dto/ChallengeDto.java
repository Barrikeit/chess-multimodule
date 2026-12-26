package dev.barrikeit.service.dto;

import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.model.domain.Challenge;
import dev.barrikeit.util.enums.ChallengeStatus;
import dev.barrikeit.util.enums.ColorPreference;
import dev.barrikeit.util.enums.RatingCategory;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ChallengeDto(
    UUID id,
    String creator,
    String opponent,
    String timeControl,
    RatingCategory category,
    VariationType variant,
    ColorPreference color,
    boolean rated,
    Integer minRating,
    Integer maxRating,
    ChallengeStatus status,
    UUID gameId,
    UUID rematchOf,
    OffsetDateTime createdAt,
    OffsetDateTime expiresAt) {

  public static ChallengeDto from(Challenge c) {
    return new ChallengeDto(
        c.getId(),
        c.getCreator().getUsername(),
        c.getOpponent() == null ? null : c.getOpponent().getUsername(),
        c.getTimeControl(),
        c.getCategory(),
        c.getVariant(),
        c.getColor(),
        c.isRated(),
        c.getMinRating(),
        c.getMaxRating(),
        c.getStatus(),
        c.getGameId(),
        c.getRematchOf(),
        c.getCreatedAt(),
        c.getExpiresAt());
  }
}
