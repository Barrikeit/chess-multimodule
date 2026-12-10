package dev.barrikeit.chesslib.game;

/** One phase of a compound time control, e.g. {@code "40/9000"} - 40 moves in 9000 seconds. */
public record MovePerTime(int moves, long milliseconds) {

  public String toPgnString() {
    return moves + "/" + (milliseconds / 1000);
  }
}
