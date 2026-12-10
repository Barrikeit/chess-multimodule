package dev.barrikeit.chesslib.game;

/**
 * What kind of thing happened in a {@link GameSession}. Scoped to what the engine itself can
 * actually produce right now - resign/draw-offer etc. belong at the session/WS layer once those
 * actions exist, not here.
 */
public enum GameEventType {
  MOVE, GAME_OVER
}
