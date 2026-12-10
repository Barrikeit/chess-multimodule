package dev.barrikeit.chesslib.pgn;

/** Thrown when PGN text can't be parsed or a SAN move token can't be resolved against the board. */
public class PgnException extends RuntimeException {

  public PgnException(String message) {
    super(message);
  }
}
