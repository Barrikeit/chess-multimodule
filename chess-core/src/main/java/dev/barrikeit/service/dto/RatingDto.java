package dev.barrikeit.service.dto;

import dev.barrikeit.model.domain.UserRating;
import dev.barrikeit.util.enums.RatingCategory;

public record RatingDto(RatingCategory category, int rating, int gamesPlayed) {

  public static RatingDto from(UserRating r) {
    return new RatingDto(r.getCategory(), r.getRating(), r.getGamesPlayed());
  }
}
