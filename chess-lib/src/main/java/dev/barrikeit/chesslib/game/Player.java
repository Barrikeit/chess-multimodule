package dev.barrikeit.chesslib.game;

/** A player's identity for PGN purposes - name, type, and (if known) rating. Not account/auth identity - that's chess-core's job. */
public record Player(String name, PlayerType type, Integer elo) {

  public Player(String name, PlayerType type) {
    this(name, type, null);
  }
}
