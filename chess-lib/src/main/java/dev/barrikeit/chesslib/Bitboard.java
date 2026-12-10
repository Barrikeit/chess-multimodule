package dev.barrikeit.chesslib;

/**
 * Bitboard masks and bit-twiddling helpers used by {@link Board} for O(1) occupancy checks, and by
 * {@link dev.barrikeit.chesslib.moves.Moves} for O(1) sliding-piece (rook/bishop/queen) attacks via
 * the Hyperbola Quintessence technique.
 */
public final class Bitboard {

  private Bitboard() {}

  public static final long[] FILE_BB = new long[8];
  public static final long[] RANK_BB = new long[8];
  /** Per-square mask of the full A1-H8-direction diagonal that square sits on. */
  public static final long[] DIAG_A1H8_BB = new long[64];
  /** Per-square mask of the full H1-A8-direction diagonal that square sits on. */
  public static final long[] DIAG_H1A8_BB = new long[64];
  public static final long LIGHT_SQUARES;
  public static final long DARK_SQUARES;

  static {
    long light = 0L;
    for (Square square : Square.allSquares) {
      if (square == Square.NONE) continue;
      long bit = square.getBitboard();
      FILE_BB[square.file()] |= bit;
      RANK_BB[square.rank()] |= bit;
      if (square.isLightSquare()) light |= bit;
    }
    LIGHT_SQUARES = light;
    DARK_SQUARES = ~light;

    for (Square square : Square.allSquares) {
      if (square == Square.NONE) continue;
      long diagA1H8 = 0L;
      long diagH1A8 = 0L;
      for (Square other : Square.allSquares) {
        if (other == Square.NONE) continue;
        if (other.file() - other.rank() == square.file() - square.rank()) diagA1H8 |= other.getBitboard();
        if (other.file() + other.rank() == square.file() + square.rank()) diagH1A8 |= other.getBitboard();
      }
      DIAG_A1H8_BB[square.ordinal()] = diagA1H8;
      DIAG_H1A8_BB[square.ordinal()] = diagH1A8;
    }
  }

  /**
   * Hyperbola Quintessence: reachable squares along {@code lineMask} from the square whose single
   * bit is {@code squareBit}, given the blocking pieces in {@code occupancy} - includes the first
   * blocker in each direction (the caller masks out own-side blockers afterwards).
   */
  private static long hyperbolaQuintessence(long occupancy, long lineMask, long squareBit) {
    long o = occupancy & lineMask;
    long forward = o - 2 * squareBit;
    long reversedO = Long.reverse(o);
    long reversedSquareBit = Long.reverse(squareBit);
    long backward = Long.reverse(reversedO - 2 * reversedSquareBit);
    return (forward ^ backward) & lineMask;
  }

  public static long fileAttacks(Square square, long occupancy) {
    return hyperbolaQuintessence(occupancy, FILE_BB[square.file()], square.getBitboard());
  }

  public static long rankAttacks(Square square, long occupancy) {
    return hyperbolaQuintessence(occupancy, RANK_BB[square.rank()], square.getBitboard());
  }

  public static long diagA1H8Attacks(Square square, long occupancy) {
    return hyperbolaQuintessence(occupancy, DIAG_A1H8_BB[square.ordinal()], square.getBitboard());
  }

  public static long diagH1A8Attacks(Square square, long occupancy) {
    return hyperbolaQuintessence(occupancy, DIAG_H1A8_BB[square.ordinal()], square.getBitboard());
  }

  /** Index of the least significant set bit, or 64 if {@code bb} is 0. */
  public static int bitScanForward(long bb) {
    return Long.numberOfTrailingZeros(bb);
  }

  /** Index of the most significant set bit, or -1 if {@code bb} is 0. */
  public static int bitScanReverse(long bb) {
    return 63 - Long.numberOfLeadingZeros(bb);
  }

  /** Clears the least significant set bit. */
  public static long extractLsb(long bb) {
    return bb & (bb - 1);
  }

  public static int popCount(long bb) {
    return Long.bitCount(bb);
  }
}
