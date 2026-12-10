package dev.barrikeit.chesslib.game;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.Square;
import java.util.ArrayList;
import java.util.List;

/**
 * Castling geometry for a game - which squares the king/rook start on and end on, which squares
 * must be empty, and which squares the king passes through (and so must not be attacked). Standard
 * chess has one fixed geometry; Chess960 varies it per game based on the randomized starting
 * position, hence this being a value threaded through {@link GameSnapshotState} rather than a set
 * of constants.
 */
public record CastlingRules(
    CastlePath whiteKingSide, CastlePath whiteQueenSide,
    CastlePath blackKingSide, CastlePath blackQueenSide) {

  public record CastlePath(
      Square king, Square rookFrom, Square kingTarget, Square rookTarget,
      long emptyMask, List<Square> attackCheckSquares) {}

  public static CastlingRules standard() {
    return new CastlingRules(
        buildPath(Square.E1, Square.H1, Square.G1, Square.F1),
        buildPath(Square.E1, Square.A1, Square.C1, Square.D1),
        buildPath(Square.E8, Square.H8, Square.G8, Square.F8),
        buildPath(Square.E8, Square.A8, Square.C8, Square.D8));
  }

  /** Builds Chess960 castling geometry from wherever the king/rooks actually start. */
  public static CastlingRules chess960(
      Square whiteKing, Square whiteRookOO, Square whiteRookOOO,
      Square blackKing, Square blackRookOO, Square blackRookOOO) {
    return new CastlingRules(
        buildPath(whiteKing, whiteRookOO, Square.G1, Square.F1),
        buildPath(whiteKing, whiteRookOOO, Square.C1, Square.D1),
        buildPath(blackKing, blackRookOO, Square.G8, Square.F8),
        buildPath(blackKing, blackRookOOO, Square.C8, Square.D8));
  }

  public CastlePath get(Side side, boolean kingSide) {
    if (side == Side.WHITE) return kingSide ? whiteKingSide : whiteQueenSide;
    return kingSide ? blackKingSide : blackQueenSide;
  }

  private static CastlePath buildPath(Square king, Square rookFrom, Square kingTarget, Square rookTarget) {
    List<Square> kingPassSquares = squaresBetweenInclusive(king, kingTarget);

    long emptyMask = 0L;
    for (Square square : kingPassSquares) emptyMask |= square.getBitboard();
    for (Square square : squaresBetweenInclusive(rookFrom, rookTarget)) emptyMask |= square.getBitboard();
    emptyMask &= ~king.getBitboard();
    emptyMask &= ~rookFrom.getBitboard();

    return new CastlePath(king, rookFrom, kingTarget, rookTarget, emptyMask, kingPassSquares);
  }

  /** Squares from just after {@code from} up to and including {@code to}, along the same rank. */
  private static List<Square> squaresBetweenInclusive(Square from, Square to) {
    List<Square> squares = new ArrayList<>();
    int fromFile = from.file();
    int toFile = to.file();
    int rank = from.rank();
    if (fromFile == toFile) {
      squares.add(to);
      return squares;
    }
    int step = fromFile < toFile ? 1 : -1;
    for (int file = fromFile + step; ; file += step) {
      squares.add(Square.from(file, rank));
      if (file == toFile) break;
    }
    return squares;
  }
}
