package dev.barrikeit.service.engine;

import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.game.Fen;
import dev.barrikeit.chesslib.game.Game;
import dev.barrikeit.chesslib.game.GameMetaData;
import dev.barrikeit.chesslib.game.GameSession;
import dev.barrikeit.chesslib.game.GameSnapshotState;
import dev.barrikeit.chesslib.game.GameStateTransition;
import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.chesslib.moves.AppliedMove;
import dev.barrikeit.chesslib.moves.BoardMove;
import dev.barrikeit.chesslib.moves.MoveEffect;
import dev.barrikeit.chesslib.moves.Promotion;
import dev.barrikeit.chesslib.pgn.Pgn;
import dev.barrikeit.chesslib.pieces.Piece;
import dev.barrikeit.exception.BadRequestException;
import dev.barrikeit.util.constants.ExceptionConstants;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Service;

/**
 * The single place that talks to {@code chess-lib}. Everything else in the backend (live games,
 * puzzles, PGN export) goes through here, so the engine can be swapped or wrapped without touching
 * services or controllers. Moves come in as plain strings ({@code "e2"}, {@code "e4"}, {@code "q"})
 * and are validated against the engine's legal moves - the server never trusts a client's board.
 */
@Service
public class ChessEngineService {

  private final Random random = new Random();

  // ---------------------------------------------------------------- sessions

  public GameSession newSession(VariationType variant) {
    return variant == VariationType.CHESS960
        ? new GameSession(GameSnapshotState.newChess960Game(random))
        : GameSession.newGame();
  }

  public GameSession sessionFromFen(String fen) {
    try {
      return new GameSession(Fen.decode(fen));
    } catch (RuntimeException e) {
      throw new BadRequestException(ExceptionConstants.ERROR_PUZZLE_INVALID, "bad FEN: " + fen);
    }
  }

  public String fen(GameSnapshotState state) {
    return Fen.encode(state);
  }

  // ------------------------------------------------------------------- moves

  /**
   * Finds the legal move {@code from -> to} for the side to move. {@code promotion} ({@code q},
   * {@code r}, {@code b}, {@code n}) is only needed when the move promotes a pawn.
   */
  public BoardMove resolveMove(GameSnapshotState state, String from, String to, String promotion) {
    Square fromSquare = square(from);
    Square toSquare = square(to);
    Piece piece = state.getBoard().getPiece(fromSquare);
    if (piece == null || piece.getSide() != state.getTurn()) {
      throw illegal(from, to);
    }
    List<BoardMove> candidates =
        state.legalMovesFrom(fromSquare).stream().filter(m -> m.getTo() == toSquare).toList();
    if (candidates.isEmpty()) {
      throw illegal(from, to);
    }
    if (candidates.size() == 1) {
      return candidates.get(0);
    }
    // More than one legal move to the same square can only be a promotion (queen/rook/bishop/knight).
    if (promotion == null || promotion.isBlank()) {
      throw new BadRequestException(ExceptionConstants.ERROR_PROMOTION_REQUIRED, from + to);
    }
    String wanted = promotion.trim().substring(0, 1);
    return candidates.stream()
        .filter(
            m ->
                m.getConsequence() instanceof Promotion p
                    && p.piece().getFenSymbol().equalsIgnoreCase(wanted))
        .findFirst()
        .orElseThrow(() -> illegal(from, to));
  }

  /** Validates and applies a move to a live session. */
  public GameStateTransition play(GameSession session, String from, String to, String promotion) {
    if (session.getCurrentState().getGameStatus() != GameStatus.IN_PROGRESS) {
      throw new BadRequestException(ExceptionConstants.ERROR_GAME_OVER);
    }
    BoardMove move = resolveMove(session.getCurrentState(), from, to, promotion);
    return session.applyMove(move);
  }

  /** Same as {@link #play} for UCI text such as {@code e2e4} or {@code e7e8q}. */
  public GameStateTransition playUci(GameSession session, String uci) {
    if (uci == null || (uci.length() != 4 && uci.length() != 5)) {
      throw new BadRequestException(ExceptionConstants.ERROR_ILLEGAL_MOVE, uci);
    }
    return play(session, uci.substring(0, 2), uci.substring(2, 4), uci.length() == 5 ? uci.substring(4) : null);
  }

  /** UCI text of an applied move, e.g. {@code e2e4} or {@code e7e8q}. */
  public String uci(AppliedMove move) {
    String promotion =
        move.boardMove().getConsequence() instanceof Promotion p
            ? p.piece().getFenSymbol().toLowerCase()
            : "";
    return move.from().name().toLowerCase() + move.to().name().toLowerCase() + promotion;
  }

  /** Standard algebraic notation with {@code +}/{@code #}, e.g. {@code Nf3}, {@code exd5}, {@code Qh4#}. */
  public String san(AppliedMove move) {
    String text = move.toString(false, false);
    return move.effect() == MoveEffect.CHECKMATE ? text + "#" : text;
  }

  // --------------------------------------------------------------------- pgn

  public String toPgn(GameMetaData metaData, List<GameSnapshotState> states) {
    return Pgn.encode(new Game(metaData, states));
  }

  // ----------------------------------------------------------------- helpers

  private static Square square(String value) {
    try {
      Square square = Square.fromValue(value.trim().toUpperCase());
      if (square != Square.NONE) {
        return square;
      }
    } catch (RuntimeException ignored) {
      // falls through to the error below
    }
    throw new BadRequestException(ExceptionConstants.ERROR_INVALID_SQUARE, value);
  }

  private static BadRequestException illegal(String from, String to) {
    return new BadRequestException(ExceptionConstants.ERROR_ILLEGAL_MOVE, from + to);
  }
}
