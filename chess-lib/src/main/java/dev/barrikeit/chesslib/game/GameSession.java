package dev.barrikeit.chesslib.game;

import dev.barrikeit.chesslib.moves.BoardMove;
import java.util.ArrayList;
import java.util.List;

/**
 * A live, in-memory game: the current {@link GameSnapshotState}, the full history needed for
 * threefold-repetition detection, and a set of listeners notified whenever a move is applied.
 * {@code GameSnapshotState}/{@code Board} themselves stay immutable - this is the thin, genuinely
 * mutable layer on top (current-state reassignment + history append) that a WS session can hold
 * one of per active game and subscribe to.
 */
public final class GameSession {

  private GameSnapshotState currentState;
  private final List<GameSnapshotState> statesSoFar;
  private final List<GameEventListener> listeners = new ArrayList<>();

  public GameSession(GameSnapshotState initialState) {
    this.currentState = initialState;
    this.statesSoFar = new ArrayList<>(List.of(initialState));
  }

  public static GameSession newGame() {
    return new GameSession(GameSnapshotState.newGame());
  }

  public void addListener(GameEventListener listener) {
    listeners.add(listener);
  }

  public void removeListener(GameEventListener listener) {
    listeners.remove(listener);
  }

  public GameSnapshotState getCurrentState() {
    return currentState;
  }

  public List<GameSnapshotState> getStates() {
    return List.copyOf(statesSoFar);
  }

  public GameStateTransition applyMove(BoardMove move) {
    GameStateTransition transition = currentState.calculateAppliedMove(move, statesSoFar);
    currentState = transition.toGameState();
    statesSoFar.add(currentState);

    notifyListeners(new GameEvent(GameEventType.MOVE, transition));
    if (currentState.getGameStatus() != GameStatus.IN_PROGRESS) {
      notifyListeners(new GameEvent(GameEventType.GAME_OVER, transition));
    }
    return transition;
  }

  private void notifyListeners(GameEvent event) {
    for (GameEventListener listener : listeners) {
      listener.onGameEvent(event);
    }
  }
}
