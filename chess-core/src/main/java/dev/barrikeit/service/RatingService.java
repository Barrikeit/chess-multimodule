package dev.barrikeit.service;

import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.model.domain.User;
import dev.barrikeit.model.domain.UserRating;
import dev.barrikeit.model.repository.UserRatingRepository;
import dev.barrikeit.service.dto.RatingDto;
import dev.barrikeit.util.constants.ExceptionConstants;
import dev.barrikeit.util.enums.RatingCategory;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Elo ratings, one per player and time-control category. */
@Service
@RequiredArgsConstructor
public class RatingService {

  public static final int START_RATING = 1500;
  private static final int PROVISIONAL_GAMES = 30;
  private static final Pattern TIME_CONTROL = Pattern.compile("^(\\d{1,5})\\+(\\d{1,3})$");

  private final UserRatingRepository repository;

  /** Validates a {@code base+increment} time control in seconds (e.g. {@code 300+3}). */
  public static void requireValid(String timeControl) {
    Matcher m = timeControl == null ? null : TIME_CONTROL.matcher(timeControl);
    if (m == null || !m.matches()) {
      throw new BadRequestException(ExceptionConstants.ERROR_INVALID_TIME_CONTROL, timeControl);
    }
    int base = Integer.parseInt(m.group(1));
    int increment = Integer.parseInt(m.group(2));
    if (base < 15 || base > 10_800 || increment > 180) {
      throw new BadRequestException(ExceptionConstants.ERROR_INVALID_TIME_CONTROL, timeControl);
    }
  }

  /** Base seconds + 40 moves of increment: under 3 min bullet, 8 min blitz, 25 min rapid, else classical. */
  public static RatingCategory categoryFor(String timeControl) {
    requireValid(timeControl);
    Matcher m = TIME_CONTROL.matcher(timeControl);
    m.matches();
    int estimated = Integer.parseInt(m.group(1)) + 40 * Integer.parseInt(m.group(2));
    if (estimated < 180) return RatingCategory.BULLET;
    if (estimated < 480) return RatingCategory.BLITZ;
    if (estimated < 1500) return RatingCategory.RAPID;
    return RatingCategory.CLASSICAL;
  }

  /** New rating after a game: {@code score} is 1 (win), 0.5 (draw) or 0 (loss). K is 40 until 30 games, then 20. */
  public static int newRating(int rating, int opponentRating, double score, int gamesPlayed) {
    double expected = 1.0 / (1.0 + Math.pow(10, (opponentRating - rating) / 400.0));
    int k = gamesPlayed < PROVISIONAL_GAMES ? 40 : 20;
    return (int) Math.round(rating + k * (score - expected));
  }

  @Transactional(readOnly = true)
  public int ratingOf(User user, RatingCategory category) {
    return repository
        .findByUser_IdAndCategory(user.getId(), category)
        .map(UserRating::getRating)
        .orElse(START_RATING);
  }

  @Transactional(readOnly = true)
  public List<RatingDto> ratingsOf(UUID userId) {
    return toDtos(repository.findByUser_Id(userId));
  }

  @Transactional(readOnly = true)
  public List<RatingDto> ratingsOf(String username) {
    return toDtos(repository.findByUser_UsernameIgnoreCase(username));
  }

  private static List<RatingDto> toDtos(List<UserRating> found) {
    return found.stream()
        .sorted(Comparator.comparing(UserRating::getCategory))
        .map(RatingDto::from)
        .toList();
  }

  /**
   * Applies a finished rated game to both players. Returns
   * {@code [whiteBefore, whiteAfter, blackBefore, blackAfter]}.
   */
  @Transactional
  public int[] apply(User white, User black, RatingCategory category, double whiteScore) {
    UserRating w = getOrCreate(white, category);
    UserRating b = getOrCreate(black, category);
    int wBefore = w.getRating();
    int bBefore = b.getRating();
    w.setRating(newRating(wBefore, bBefore, whiteScore, w.getGamesPlayed()));
    b.setRating(newRating(bBefore, wBefore, 1 - whiteScore, b.getGamesPlayed()));
    w.setGamesPlayed(w.getGamesPlayed() + 1);
    b.setGamesPlayed(b.getGamesPlayed() + 1);
    OffsetDateTime now = OffsetDateTime.now();
    w.setUpdatedAt(now);
    b.setUpdatedAt(now);
    repository.saveAll(List.of(w, b));
    return new int[] {wBefore, w.getRating(), bBefore, b.getRating()};
  }

  private UserRating getOrCreate(User user, RatingCategory category) {
    return repository
        .findByUser_IdAndCategory(user.getId(), category)
        .orElseGet(
            () ->
                UserRating.builder()
                    .user(user)
                    .category(category)
                    .rating(START_RATING)
                    .gamesPlayed(0)
                    .build());
  }
}
