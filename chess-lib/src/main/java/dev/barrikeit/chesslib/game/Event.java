package dev.barrikeit.chesslib.game;

/**
 * A tournament/event name plus (optionally) its format. PGN's {@code Event} tag only carries the
 * name - there's no standard tag for the format, so {@code type} is {@code null} unless a caller
 * sets it from out-of-band knowledge.
 */
public record Event(String name, EventType type) {

  public Event(String name) {
    this(name, null);
  }
}
