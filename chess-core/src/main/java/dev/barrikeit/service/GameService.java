package dev.barrikeit.service;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.game.GameMetaData;
import dev.barrikeit.chesslib.game.GameSession;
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
import dev.barrikeit.service.dto.GameDto;
import dev.barrikeit.service.engine.ChessEngineService;
import dev.barrikeit.util.constants.ExceptionConstants;
import dev.barrikeit.util.enums.ChallengeStatus;
import dev.barrikeit.util.enums.ColorPreference;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Game rows. A game is inserted when a challenge is accepted and updated once, in {@link #finish},
 * which is when the whole PGN is written. The moves in between live in the server's memory.
 */
@Service
@RequiredArgsConstructor
public class GameService {

  /** A game just created plus its fresh engine session, so the caller can start playing it. */
  public record StartedGame(Game game, GameSession session) {}

  private static final String SITE = "Ajedrezillo";

  private final GameRepository games;
  private final ChallengeRepository challenges;
  private final UserRepository users;
  private final RatingService ratings;
  private final ChessEngineService engine;
  private final Random random = new Random();

  // ----------------------------------------------------------------- start

  @Transactional
  public StartedGame startFromChallenge(UUID challengeId, UUID acceptorId) {
    Challenge challenge =
        challenges
            .findForUpdate(challengeId)
            .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, challengeId));
    if (challenge.getStatus() != ChallengeStatus.OPEN
        || !challenge.getExpiresAt().isAfter(OffsetDateTime.now())) {
      throw new BadRequestException(ExceptionConstants.ERROR_CHALLENGE_NOT_OPEN, challengeId);
    }
    User acceptor =
        users
            .findById(acceptorId)
            .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, acceptorId));
    User creator = challenge.getCreator();
    if (creator.getId().equals(acceptor.getId())) {
      throw new BadRequestException(ExceptionConstants.ERROR_CHALLENGE_OWN);
    }
    if (challenge.getOpponent() != null && !challenge.getOpponent().getId().equals(acceptor.getId())) {
      throw new ForbiddenException(ExceptionConstants.ERROR_CHALLENGE_NOT_FOR_YOU, challengeId);
    }

    // Lock both players so two simultaneous accepts cannot put either of them in two games.
    users.lockAllById(List.of(creator.getId(), acceptor.getId()));
    for (User player : List.of(creator, acceptor)) {
      if (games.existsLiveByPlayer(player.getId(), GameStatus.IN_PROGRESS)) {
        throw new BadRequestException(ExceptionConstants.ERROR_ALREADY_IN_GAME, player.getUsername());
      }
    }

    int rating = ratings.ratingOf(acceptor, challenge.getCategory());
    if ((challenge.getMinRating() != null && rating < challenge.getMinRating())
        || (challenge.getMaxRating() != null && rating > challenge.getMaxRating())) {
      throw new ForbiddenException(ExceptionConstants.ERROR_CHALLENGE_RATING_RANGE, challengeId);
    }

    boolean creatorIsWhite =
        switch (challenge.getColor()) {
          case WHITE -> true;
          case BLACK -> false;
          case RANDOM -> random.nextBoolean();
        };
    GameSession session = engine.newSession(challenge.getVariant());
    Game game =
        games.save(
            Game.builder()
                .white(creatorIsWhite ? creator : acceptor)
                .black(creatorIsWhite ? acceptor : creator)
                .timeControl(challenge.getTimeControl())
                .category(challenge.getCategory())
                .variant(challenge.getVariant())
                .rated(challenge.isRated())
                .initialFen(
                    challenge.getVariant() == VariationType.CHESS960
                        ? engine.fen(session.getStates().get(0))
                        : null)
                .status(GameStatus.IN_PROGRESS)
                .startedAt(OffsetDateTime.now())
                .rematchOf(challenge.getRematchOf())
                .build());
    challenge.setStatus(ChallengeStatus.ACCEPTED);
    challenge.setGameId(game.getId());
    return new StartedGame(game, session);
  }

  // ---------------------------------------------------------------- finish

  /**
   * Closes a live game: writes the PGN, the result and (for rated games) the rating change, all in
   * one transaction. {@code loser} is only read for RESIGNATION, TIME_FORFEIT and ABANDONED.
   */
  @Transactional
  public Game finish(UUID gameId, GameSession session, GameStatus status, Side loser) {
    Game game =
        games
            .findForUpdate(gameId)
            .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, gameId));
    if (game.getStatus() != GameStatus.IN_PROGRESS) {
      throw new BadRequestException(ExceptionConstants.ERROR_GAME_ALREADY_FINISHED, gameId);
    }
    if (status == GameStatus.IN_PROGRESS) {
      throw new IllegalArgumentException("finish() needs a final status");
    }

    Side actor = status == GameStatus.CHECKMATE ? session.getCurrentState().getTurn().flip() : loser;
    GameMetaData meta = metaDataOf(game).withResult(status, actor);
    String result = meta.getResult();

    game.setStatus(status);
    game.setResult(result);
    game.setTermination(meta.getTermination());
    game.setEndedAt(OffsetDateTime.now());
    game.setPlyCount(session.getStates().size() - 1);
    game.setPgn(engine.toPgn(meta, session.getStates()));

    if (game.isRated() && !GameMetaData.RESULT_UNKNOWN.equals(result)) {
      double whiteScore =
          GameMetaData.RESULT_WHITE_WINS.equals(result)
              ? 1
              : GameMetaData.RESULT_BLACK_WINS.equals(result) ? 0 : 0.5;
      int[] r = ratings.apply(game.getWhite(), game.getBlack(), game.getCategory(), whiteScore);
      game.setWhiteRatingBefore(r[0]);
      game.setWhiteRatingAfter(r[1]);
      game.setBlackRatingBefore(r[2]);
      game.setBlackRatingAfter(r[3]);
    }
    return game;
  }

  /** After a restart, games still marked live can never finish: close them without a PGN. */
  @Transactional
  public int abandonOrphans() {
    return games.abandonLiveGames(
        GameStatus.IN_PROGRESS, GameStatus.ABANDONED, "Server restarted", OffsetDateTime.now());
  }

  // --------------------------------------------------------------- queries

  @Transactional(readOnly = true)
  public Optional<GameDto> findLive(UUID userId) {
    return games.findLiveByPlayer(userId, GameStatus.IN_PROGRESS).map(GameDto::from);
  }

  @Transactional(readOnly = true)
  public Page<GameDto> findFinished(UUID userId, Pageable pageable) {
    return games.findFinishedByPlayer(userId, GameStatus.IN_PROGRESS, pageable).map(GameDto::from);
  }

  @Transactional(readOnly = true)
  public GameDto findById(UUID id) {
    return GameDto.from(load(id));
  }

  @Transactional(readOnly = true)
  public String pgnOf(UUID id) {
    Game game = load(id);
    if (game.getPgn() == null) {
      throw new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, "PGN of game " + id);
    }
    return game.getPgn();
  }

  private Game load(UUID id) {
    return games
        .findWithPlayers(id)
        .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, id));
  }

  private GameMetaData metaDataOf(Game game) {
    GameMetaData meta =
        GameMetaData.createWithDefaults()
            .with(GameMetaData.KEY_EVENT, (game.isRated() ? "Rated " : "Casual ") + game.getCategory().name().toLowerCase() + " game")
            .with(GameMetaData.KEY_SITE, SITE)
            .with(GameMetaData.KEY_WHITE, game.getWhite().getUsername())
            .with(GameMetaData.KEY_BLACK, game.getBlack().getUsername())
            .with(GameMetaData.KEY_TIME_CONTROL, game.getTimeControl());
    if (game.getInitialFen() != null) {
      meta = meta.with(GameMetaData.KEY_FEN, game.getInitialFen()).with("Variant", "Chess960");
    }
    return meta;
  }
}
