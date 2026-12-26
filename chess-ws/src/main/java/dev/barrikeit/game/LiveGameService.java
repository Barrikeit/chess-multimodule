package dev.barrikeit.game;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.game.GameSnapshotState;
import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.exception.ForbiddenException;
import dev.barrikeit.exception.NotFoundException;
import dev.barrikeit.model.domain.Game;
import dev.barrikeit.service.ChallengeService;
import dev.barrikeit.service.GameService;
import dev.barrikeit.service.dto.ChallengeDto;
import dev.barrikeit.service.engine.ChessEngineService;
import dev.barrikeit.util.constants.ExceptionConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Plays the games. Every action takes the game's lock, checks it against the engine, changes the
 * in-memory {@link LiveGame} and tells both players. When a game ends it is written to the
 * database once, by {@link GameService#finish}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiveGameService {

  private static final long ABANDON_AFTER_MILLIS = 60_000;

  private final GameRegistry registry;
  private final GameService gameService;
  private final ChallengeService challengeService;
  private final ChessEngineService engine;
  private final PresenceTracker presence;
  private final SimpMessagingTemplate messaging;

  /** Games a stopped server left open can never finish. */
  @EventListener(ApplicationReadyEvent.class)
  public void closeOrphans() {
    int closed = gameService.abandonOrphans();
    if (closed > 0) log.warn("Closed {} game(s) left in progress by a previous run", closed);
  }

  // ---------------------------------------------------------------- actions

  /** Accepts a challenge: creates the game and tells both players. */
  public GameEvent accept(UUID challengeId, UUID userId) {
    GameService.StartedGame started = gameService.startFromChallenge(challengeId, userId);
    Game game = started.game();
    LiveGame live =
        new LiveGame(
            game.getId(),
            game.getWhite().getId(),
            game.getWhite().getUsername(),
            game.getBlack().getId(),
            game.getBlack().getUsername(),
            game.getTimeControl(),
            started.session());
    registry.add(live);
    GameEvent event = synchronizedSnapshot("GAME_STARTED", live);
    messaging.convertAndSendToUser(live.white(), "/queue/games", event); // addressed by username (the principal name)
    messaging.convertAndSendToUser(live.black(), "/queue/games", event);
    return event;
  }

  public void move(UUID id, UUID userId, String from, String to, String promotion) {
    LiveGame live = require(id);
    synchronized (live) {
      Side side = requirePlayer(live, userId);
      if (live.turn() != side) throw new BadRequestException(ExceptionConstants.ERROR_NOT_YOUR_TURN);
      long remaining = live.remainingMillis(side);
      if (remaining <= 0) {
        end(live, GameStatus.TIME_FORFEIT, side);
        return;
      }
      engine.play(live.session(), from, to, promotion); // throws on an illegal move; nothing changed yet
      live.switchClock(side, remaining);
      live.drawOfferedBy(null);

      GameSnapshotState state = live.session().getCurrentState();
      broadcast(
          id,
          GameEvent.of("MOVE", id)
              .move(engine.san(state.getLastMove()), engine.uci(state.getLastMove()))
              .position(engine.fen(state), state.getTurn().name(), plyOf(live))
              .clocks(live.remainingMillis(Side.WHITE), live.remainingMillis(Side.BLACK))
              .status(state.getGameStatus().name())
              .build());
      if (state.getGameStatus() != GameStatus.IN_PROGRESS) {
        end(live, state.getGameStatus(), null);
      }
    }
  }

  public void resign(UUID id, UUID userId) {
    LiveGame live = require(id);
    synchronized (live) {
      end(live, GameStatus.RESIGNATION, requirePlayer(live, userId));
    }
  }

  public void offerDraw(UUID id, UUID userId) {
    LiveGame live = require(id);
    synchronized (live) {
      Side side = requirePlayer(live, userId);
      if (live.drawOfferedBy() == side.flip()) { // they already offered: offering back is accepting
        end(live, GameStatus.DRAW_AGREED, null);
      } else if (live.drawOfferedBy() == null) {
        live.drawOfferedBy(side);
        broadcast(id, GameEvent.of("DRAW_OFFERED", id).drawOfferedBy(side.name()).build());
      }
    }
  }

  public void acceptDraw(UUID id, UUID userId) {
    LiveGame live = require(id);
    synchronized (live) {
      requireOfferFromOpponent(live, requirePlayer(live, userId));
      end(live, GameStatus.DRAW_AGREED, null);
    }
  }

  public void declineDraw(UUID id, UUID userId) {
    LiveGame live = require(id);
    synchronized (live) {
      requireOfferFromOpponent(live, requirePlayer(live, userId));
      live.drawOfferedBy(null);
      broadcast(id, GameEvent.of("DRAW_DECLINED", id).build());
    }
  }

  /** Full position, moves and clocks of a game, for a client that just (re)connected. */
  public GameEvent state(UUID id, UUID userId) {
    LiveGame live = require(id);
    synchronized (live) {
      requirePlayer(live, userId);
      return snapshot("STATE", live);
    }
  }

  /** Offers a finished game's opponent a rematch with colours swapped. */
  public ChallengeDto rematch(UUID gameId, UUID userId) {
    if (registry.get(gameId) != null) {
      throw new BadRequestException(ExceptionConstants.ERROR_REMATCH_NOT_ALLOWED, gameId);
    }
    ChallengeDto challenge = challengeService.createRematch(gameId, userId);
    messaging.convertAndSendToUser(
        challenge.opponent(), "/queue/challenges", GameEvent.of("CHALLENGE", gameId).challenge(challenge).build());
    return challenge;
  }

  // ------------------------------------------------------------------ clock

  /** Called every second: flags players out of time and abandons games whose player left. */
  public void tick(boolean sendClocks) {
    long now = System.currentTimeMillis();
    for (LiveGame live : List.copyOf(registry.all())) {
      try {
        synchronized (live) {
          if (registry.get(live.id()) == null) continue; // ended meanwhile
          Side toMove = live.turn();
          if (live.remainingMillis(toMove) <= 0) {
            end(live, GameStatus.TIME_FORFEIT, toMove);
            continue;
          }
          for (Side side : Side.values()) {
            boolean online = presence.isOnline(live.playerOf(side));
            if (live.goneForMillis(side, online, now) > ABANDON_AFTER_MILLIS) {
              end(live, GameStatus.ABANDONED, side);
              break;
            }
          }
          if (sendClocks && registry.get(live.id()) != null) {
            broadcast(
                live.id(),
                GameEvent.of("CLOCK", live.id())
                    .clocks(live.remainingMillis(Side.WHITE), live.remainingMillis(Side.BLACK))
                    .build());
          }
        }
      } catch (RuntimeException e) {
        log.error("Clock check failed for game {}", live.id(), e);
      }
    }
  }

  // ---------------------------------------------------------------- helpers

  /** Writes the game to the database, forgets it, and announces the result. Caller holds the lock. */
  private void end(LiveGame live, GameStatus status, Side loser) {
    Game game = gameService.finish(live.id(), live.session(), status, loser);
    registry.remove(live.id());
    broadcast(
        live.id(),
        GameEvent.of("GAME_OVER", live.id())
            .status(game.getStatus().name())
            .outcome(game.getResult(), game.getTermination())
            .ratings(
                game.getWhiteRatingBefore(),
                game.getWhiteRatingAfter(),
                game.getBlackRatingBefore(),
                game.getBlackRatingAfter())
            .build());
  }

  private GameEvent synchronizedSnapshot(String type, LiveGame live) {
    synchronized (live) {
      return snapshot(type, live);
    }
  }

  private GameEvent snapshot(String type, LiveGame live) {
    GameSnapshotState state = live.session().getCurrentState();
    List<String> moves = new ArrayList<>();
    List<GameSnapshotState> states = live.session().getStates();
    for (int i = 1; i < states.size(); i++) moves.add(engine.san(states.get(i).getLastMove()));
    return GameEvent.of(type, live.id())
        .players(live.white(), live.black(), live.timeControl())
        .position(engine.fen(state), state.getTurn().name(), plyOf(live))
        .moves(moves)
        .clocks(live.remainingMillis(Side.WHITE), live.remainingMillis(Side.BLACK))
        .status(state.getGameStatus().name())
        .drawOfferedBy(live.drawOfferedBy() == null ? null : live.drawOfferedBy().name())
        .build();
  }

  private void broadcast(UUID id, GameEvent event) {
    messaging.convertAndSend("/topic/games/" + id, event);
  }

  private static int plyOf(LiveGame live) {
    return live.session().getStates().size() - 1;
  }

  private LiveGame require(UUID id) {
    LiveGame live = registry.get(id);
    if (live == null) throw new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, id);
    return live;
  }

  private static Side requirePlayer(LiveGame live, UUID userId) {
    Side side = live.sideOf(userId);
    if (side == null) throw new ForbiddenException(ExceptionConstants.ERROR_NOT_A_PLAYER, live.id());
    return side;
  }

  private static void requireOfferFromOpponent(LiveGame live, Side side) {
    if (live.drawOfferedBy() != side.flip()) {
      throw new BadRequestException(ExceptionConstants.ERROR_ILLEGAL_MOVE, "no draw offer to answer");
    }
  }
}
