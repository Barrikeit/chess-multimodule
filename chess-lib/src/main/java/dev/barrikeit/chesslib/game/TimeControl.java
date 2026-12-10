package dev.barrikeit.chesslib.game;

import java.util.ArrayList;
import java.util.List;

/**
 * A chess time control, parsed from (and rendered back to) the PGN {@code TimeControl} tag
 * grammar, e.g. {@code "300+3"} (5 minutes + 3s increment), {@code "40/9000"} (40 moves in 9000s),
 * {@code "40/9000:3600"} (40 moves in 9000s, then sudden death in 3600s), {@code "?"} (unknown).
 */
public record TimeControl(
    TimeControlType type, int halfMoves, long milliseconds, long increment,
    int depth, long nodes, List<MovePerTime> movePerTime) {

  public static TimeControl parseFromString(String input) {
    String s = input.replace("|", "+");
    if (s.equals("?") || s.equals("-")) {
      return new TimeControl(TimeControlType.UNKNOWN, 0, 0, 0, 0, 0, List.of());
    }

    MutableState state = new MutableState();
    if (s.contains(":")) {
      for (String field : s.split(":")) parseField(field, state);
    } else {
      parseField(s, state);
    }
    return state.toTimeControl();
  }

  public String toPgnString() {
    if (type == TimeControlType.UNKNOWN) return "?";
    StringBuilder sb = new StringBuilder();
    if (halfMoves > 0) {
      sb.append(halfMoves).append('/').append(milliseconds / 1000);
    } else if (milliseconds >= 0) {
      sb.append(milliseconds / 1000);
    }
    if (increment > 0) {
      sb.append('+').append(increment / 1000);
    }
    for (MovePerTime movePerTime : movePerTime) {
      sb.append(':').append(movePerTime.toPgnString());
    }
    return sb.toString();
  }

  private static void parseField(String s, MutableState state) {
    if (s.contains("/")) {
      state.type = TimeControlType.MOVES_PER_TIME;
      parseMovesPerTime(s, state);
    } else if (s.contains("+")) {
      state.type = TimeControlType.TIME_BONUS;
      parseTimeBonus(s, state);
    } else {
      state.type = TimeControlType.TIME_BONUS;
      state.milliseconds = Long.parseLong(s) * 1000;
    }
  }

  private static void parseTimeBonus(String s, MutableState state) {
    String[] parts = s.split("\\+");
    state.increment = Long.parseLong(parts[1]) * 1000;
    if (parts[0].contains("/")) {
      parseMovesPerTime(parts[0], state);
    } else {
      state.milliseconds = Long.parseLong(parts[0]) * 1000;
    }
  }

  private static void parseMovesPerTime(String s, MutableState state) {
    String[] parts = s.split("/");
    int moves = Integer.parseInt(parts[0]);
    long millis = Long.parseLong(parts[1]) * 1000;
    if (state.halfMoves == 0) {
      state.halfMoves = moves;
      if (parts[1].contains("+")) {
        parseTimeBonus(parts[1], state);
      } else {
        state.milliseconds = millis;
      }
    } else {
      state.movePerTime.add(new MovePerTime(moves, millis));
    }
  }

  /** Parsing accumulator - the PGN grammar is inherently stateful/recursive to build up. */
  private static final class MutableState {
    TimeControlType type = TimeControlType.UNKNOWN;
    int halfMoves = 0;
    long milliseconds = 0;
    long increment = 0;
    final List<MovePerTime> movePerTime = new ArrayList<>();

    TimeControl toTimeControl() {
      return new TimeControl(type, halfMoves, milliseconds, increment, 0, 0, List.copyOf(movePerTime));
    }
  }
}
