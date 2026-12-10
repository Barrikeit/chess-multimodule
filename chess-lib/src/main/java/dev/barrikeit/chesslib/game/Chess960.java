package dev.barrikeit.chesslib.game;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.pieces.Bishop;
import dev.barrikeit.chesslib.pieces.King;
import dev.barrikeit.chesslib.pieces.Knight;
import dev.barrikeit.chesslib.pieces.Pawn;
import dev.barrikeit.chesslib.pieces.Piece;
import dev.barrikeit.chesslib.pieces.Queen;
import dev.barrikeit.chesslib.pieces.Rook;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Generates random Chess960 (Fischer Random) starting positions. */
public final class Chess960 {

  private Chess960() {}

  /**
   * A generated starting position: the full piece placement, plus where each side's king/rooks
   * ended up (needed to build {@link CastlingRules#chess960}).
   */
  public record Position(
      Map<Square, Piece> pieces,
      Square whiteKing, Square whiteRookOO, Square whiteRookOOO,
      Square blackKing, Square blackRookOO, Square blackRookOOO) {}

  /**
   * Builds a random legal back rank (bishops on opposite-colored squares, king strictly between
   * the two rooks) using the standard construction: place the bishops (one per color), then the
   * queen, then the knights, on random remaining files - whichever 3 files are left, taken in
   * ascending order, get Rook/King/Rook, which satisfies the king-between-rooks requirement by
   * construction with no further checks needed.
   */
  public static Position randomStartingPosition(Random random) {
    char[] arrangement = generateBackRank(random);

    Map<Square, Piece> pieces = new LinkedHashMap<>();
    Square whiteKing = null;
    Square blackKing = null;
    List<Square> whiteRooks = new ArrayList<>();
    List<Square> blackRooks = new ArrayList<>();

    for (int file = 0; file < 8; file++) {
      Square whiteSquare = Square.from(file, 0);
      Square blackSquare = Square.from(file, 7);
      pieces.put(whiteSquare, pieceFor(arrangement[file], Side.WHITE));
      pieces.put(blackSquare, pieceFor(arrangement[file], Side.BLACK));
      if (arrangement[file] == 'K') {
        whiteKing = whiteSquare;
        blackKing = blackSquare;
      }
      if (arrangement[file] == 'R') {
        whiteRooks.add(whiteSquare);
        blackRooks.add(blackSquare);
      }
    }

    for (int file = 0; file < 8; file++) {
      pieces.put(Square.from(file, 1), new Pawn(Side.WHITE));
      pieces.put(Square.from(file, 6), new Pawn(Side.BLACK));
    }

    // Rooks were collected in ascending file order: index 0 is the queen-side rook, index 1 the king-side one.
    return new Position(pieces,
        whiteKing, whiteRooks.get(1), whiteRooks.get(0),
        blackKing, blackRooks.get(1), blackRooks.get(0));
  }

  private static char[] generateBackRank(Random random) {
    char[] arrangement = new char[8];
    List<Integer> emptyFiles = new ArrayList<>();
    for (int file = 0; file < 8; file++) emptyFiles.add(file);

    arrangement[pickAndRemove(emptyFiles, darkFiles(emptyFiles), random)] = 'B';
    arrangement[pickAndRemove(emptyFiles, lightFiles(emptyFiles), random)] = 'B';
    arrangement[pickAndRemove(emptyFiles, emptyFiles, random)] = 'Q';
    arrangement[pickAndRemove(emptyFiles, emptyFiles, random)] = 'N';
    arrangement[pickAndRemove(emptyFiles, emptyFiles, random)] = 'N';

    List<Integer> remaining = new ArrayList<>(emptyFiles);
    remaining.sort(Integer::compareTo);
    arrangement[remaining.get(0)] = 'R';
    arrangement[remaining.get(1)] = 'K';
    arrangement[remaining.get(2)] = 'R';

    return arrangement;
  }

  private static int pickAndRemove(List<Integer> emptyFiles, List<Integer> candidates, Random random) {
    int choice = candidates.get(random.nextInt(candidates.size()));
    emptyFiles.remove(Integer.valueOf(choice));
    return choice;
  }

  /** Dark squares on the back rank (rank 0): even files (a, c, e, g). */
  private static List<Integer> darkFiles(List<Integer> emptyFiles) {
    return emptyFiles.stream().filter(file -> file % 2 == 0).toList();
  }

  /** Light squares on the back rank (rank 0): odd files (b, d, f, h). */
  private static List<Integer> lightFiles(List<Integer> emptyFiles) {
    return emptyFiles.stream().filter(file -> file % 2 == 1).toList();
  }

  private static Piece pieceFor(char kind, Side side) {
    return switch (kind) {
      case 'R' -> new Rook(side);
      case 'N' -> new Knight(side);
      case 'B' -> new Bishop(side);
      case 'Q' -> new Queen(side);
      case 'K' -> new King(side);
      default -> throw new IllegalStateException("Unfilled back-rank file: " + kind);
    };
  }
}
