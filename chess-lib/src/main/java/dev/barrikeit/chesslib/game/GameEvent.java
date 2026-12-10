package dev.barrikeit.chesslib.game;

/** An event fired by a {@link GameSession} - the transition record already captures what changed. */
public record GameEvent(GameEventType type, GameStateTransition transition) {}
