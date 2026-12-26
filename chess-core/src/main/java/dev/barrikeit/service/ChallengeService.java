package dev.barrikeit.service;

import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.exception.ForbiddenException;
import dev.barrikeit.exception.NotFoundException;
import dev.barrikeit.model.domain.Challenge;
import dev.barrikeit.model.domain.Game;
import dev.barrikeit.model.domain.User;
import dev.barrikeit.model.repository.ChallengeRepository;
import dev.barrikeit.model.repository.GameRepository;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.service.dto.ChallengeCreateRequest;
import dev.barrikeit.service.dto.ChallengeDto;
import dev.barrikeit.util.constants.ExceptionConstants;
import dev.barrikeit.util.enums.ChallengeStatus;
import dev.barrikeit.util.enums.ColorPreference;
import dev.barrikeit.util.enums.RatingCategory;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Open seeks, direct challenges and rematch offers. Accepting one starts a game: see {@link GameService}. */
@Service
@RequiredArgsConstructor
public class ChallengeService {

  static final Duration SEEK_LIFETIME = Duration.ofMinutes(15);
  static final Duration REMATCH_LIFETIME = Duration.ofMinutes(2);

  private final ChallengeRepository challenges;
  private final GameRepository games;
  private final UserRepository users;

  @Transactional(readOnly = true)
  public List<ChallengeDto> findOpen(RatingCategory category) {
    OffsetDateTime now = OffsetDateTime.now();
    List<Challenge> found =
        category == null
            ? challenges.findOpenSeeks(ChallengeStatus.OPEN, now)
            : challenges.findOpenSeeksByCategory(ChallengeStatus.OPEN, now, category);
    return found.stream().map(ChallengeDto::from).toList();
  }

  /** Challenges the user created, plus direct ones sent to them. */
  @Transactional(readOnly = true)
  public List<ChallengeDto> findMine(UUID userId) {
    User user = userById(userId);
    return challenges.findOpenForUser(ChallengeStatus.OPEN, OffsetDateTime.now(), user.getId()).stream()
        .map(ChallengeDto::from)
        .toList();
  }

  @Transactional
  public ChallengeDto create(UUID userId, ChallengeCreateRequest request) {
    User creator = userById(userId);
    RatingCategory category = RatingService.categoryFor(request.timeControl());
    User opponent =
        request.opponent() == null || request.opponent().isBlank() ? null : userByName(request.opponent());
    if (opponent != null && opponent.getId().equals(creator.getId())) {
      throw new BadRequestException(ExceptionConstants.ERROR_CHALLENGE_OWN);
    }
    if (opponent == null
        && challenges
            .findFirstByCreator_IdAndStatusAndOpponentIsNull(creator.getId(), ChallengeStatus.OPEN)
            .filter(c -> c.getExpiresAt().isAfter(OffsetDateTime.now()))
            .isPresent()) {
      throw new BadRequestException(ExceptionConstants.ERROR_CHALLENGE_ALREADY_OPEN);
    }
    OffsetDateTime now = OffsetDateTime.now();
    Challenge challenge =
        Challenge.builder()
            .creator(creator)
            .opponent(opponent)
            .timeControl(request.timeControl())
            .category(category)
            .variant(request.variant() == null ? VariationType.NORMAL : request.variant())
            .color(request.color() == null ? ColorPreference.RANDOM : request.color())
            .rated(request.rated() == null || request.rated())
            .minRating(request.minRating())
            .maxRating(request.maxRating())
            .status(ChallengeStatus.OPEN)
            .createdAt(now)
            .expiresAt(now.plus(SEEK_LIFETIME))
            .build();
    return ChallengeDto.from(challenges.save(challenge));
  }

  /** Offers the opponent of a finished game to play it again with the colours swapped. */
  @Transactional
  public ChallengeDto createRematch(UUID gameId, UUID userId) {
    Game game =
        games
            .findWithPlayers(gameId)
            .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, gameId));
    boolean white = game.getWhite().getId().equals(userId);
    boolean black = game.getBlack().getId().equals(userId);
    if (!white && !black) {
      throw new ForbiddenException(ExceptionConstants.ERROR_NOT_A_PLAYER, gameId);
    }
    if (game.getStatus() == GameStatus.IN_PROGRESS) {
      throw new BadRequestException(ExceptionConstants.ERROR_REMATCH_NOT_ALLOWED, gameId);
    }
    OffsetDateTime now = OffsetDateTime.now();
    Challenge challenge =
        Challenge.builder()
            .creator(white ? game.getWhite() : game.getBlack())
            .opponent(white ? game.getBlack() : game.getWhite())
            .timeControl(game.getTimeControl())
            .category(game.getCategory())
            .variant(game.getVariant())
            .color(white ? ColorPreference.BLACK : ColorPreference.WHITE)
            .rated(game.isRated())
            .status(ChallengeStatus.OPEN)
            .rematchOf(gameId)
            .createdAt(now)
            .expiresAt(now.plus(REMATCH_LIFETIME))
            .build();
    return ChallengeDto.from(challenges.save(challenge));
  }

  @Transactional
  public void cancel(UUID userId, UUID id) {
    Challenge challenge =
        challenges
            .findForUpdate(id)
            .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, id));
    if (!challenge.getCreator().getId().equals(userId)) {
      throw new ForbiddenException(ExceptionConstants.ERROR_CHALLENGE_NOT_OWNER, id);
    }
    if (challenge.getStatus() != ChallengeStatus.OPEN) {
      throw new BadRequestException(ExceptionConstants.ERROR_CHALLENGE_NOT_OPEN, id);
    }
    challenge.setStatus(ChallengeStatus.CANCELLED);
  }

  private User userById(UUID id) {
    return users
        .findById(id)
        .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, id));
  }

  private User userByName(String username) {
    return users
        .findByUsernameEqualsIgnoreCase(username)
        .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, username));
  }
}
