package dev.barrikeit.chesslib.game;

import dev.barrikeit.chesslib.Side;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A game's metadata: the Seven Tag Roster (event/site/date/round/white/black/result) plus any
 * extra key/value tags. This is general game bookkeeping, not a PGN concept - PGN just happens to
 * be the standard on-disk notation for it (its {@code [Key "Value"]} tag-pair syntax is where the
 * key names below come from). See {@link dev.barrikeit.chesslib.pgn.Pgn} for reading/writing it.
 */
public record GameMetaData(Map<String, String> tags) {

  public static final String KEY_EVENT = "Event";
  public static final String KEY_SITE = "Site";
  public static final String KEY_DATE = "Date";
  public static final String KEY_ROUND = "Round";
  public static final String KEY_WHITE = "White";
  public static final String KEY_BLACK = "Black";
  public static final String KEY_RESULT = "Result";
  public static final String KEY_TERMINATION = "Termination";
  public static final String KEY_FEN = "FEN";
  public static final String KEY_TIME_CONTROL = "TimeControl";
  public static final String KEY_WHITE_ELO = "WhiteElo";
  public static final String KEY_BLACK_ELO = "BlackElo";

  public static final String RESULT_WHITE_WINS = "1-0";
  public static final String RESULT_BLACK_WINS = "0-1";
  public static final String RESULT_DRAW = "1/2-1/2";
  public static final String RESULT_UNKNOWN = "*";

  public String get(String key) {
    return tags.get(key);
  }

  public String getEvent() {
    return get(KEY_EVENT);
  }

  public String getSite() {
    return get(KEY_SITE);
  }

  public String getDate() {
    return get(KEY_DATE);
  }

  public String getRound() {
    return get(KEY_ROUND);
  }

  public String getWhite() {
    return get(KEY_WHITE);
  }

  public String getBlack() {
    return get(KEY_BLACK);
  }

  public String getResult() {
    return get(KEY_RESULT);
  }

  public String getTermination() {
    return get(KEY_TERMINATION);
  }

  public String getFen() {
    return get(KEY_FEN);
  }

  /** Parses the raw {@code TimeControl} tag value, if present - not stored separately, just a typed reader over it. */
  public TimeControl getTimeControl() {
    String raw = get(KEY_TIME_CONTROL);
    return raw == null ? null : TimeControl.parseFromString(raw);
  }

  /** Typed reader over the {@code Round} tag ({@code "N"} or {@code "N.M"} sub-round format). */
  public Round getRoundParsed() {
    return Round.parse(getRound());
  }

  /** Typed reader over the {@code Event} tag name. No standard PGN tag carries the event format. */
  public Event getEventInfo() {
    return new Event(getEvent());
  }

  public Player getWhitePlayer() {
    return new Player(getWhite(), PlayerType.HUMAN, parseEloOrNull(get(KEY_WHITE_ELO)));
  }

  public Player getBlackPlayer() {
    return new Player(getBlack(), PlayerType.HUMAN, parseEloOrNull(get(KEY_BLACK_ELO)));
  }

  private static Integer parseEloOrNull(String value) {
    if (value == null) return null;
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      return null;
    }
  }

  public GameMetaData with(String key, String value) {
    Map<String, String> updated = new LinkedHashMap<>(tags);
    updated.put(key, value);
    return new GameMetaData(updated);
  }

  public static GameMetaData createWithDefaults() {
    Map<String, String> tags = new LinkedHashMap<>();
    tags.put(KEY_EVENT, "Chess game");
    tags.put(KEY_SITE, "?");
    tags.put(KEY_DATE, LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd")));
    tags.put(KEY_ROUND, "?");
    tags.put(KEY_WHITE, "Player 1");
    tags.put(KEY_BLACK, "Player 2");
    tags.put(KEY_RESULT, RESULT_UNKNOWN);
    return new GameMetaData(tags);
  }

  /**
   * Fills in the {@code Result} (and {@code Termination}) tags once a game has ended.
   *
   * <p>{@code lastMoveBy} means "the side whose action ended the game" - for {@code CHECKMATE}
   * that's the winner (the side that just moved); for {@code RESIGNATION}/{@code TIME_FORFEIT}/
   * {@code ABANDONED} that's the *losing* side (the one who resigned / ran out of time /
   * disconnected). Ignored for the drawn cases.
   */
  public GameMetaData withResult(GameStatus gameStatus, Side lastMoveBy) {
    return switch (gameStatus) {
      case IN_PROGRESS -> this;
      case CHECKMATE -> {
        String result = lastMoveBy == Side.WHITE ? RESULT_WHITE_WINS : RESULT_BLACK_WINS;
        String winner = lastMoveBy == Side.WHITE ? getWhite() : getBlack();
        yield with(KEY_RESULT, result).with(KEY_TERMINATION, winner + " won by checkmate");
      }
      case RESIGNATION -> {
        String result = lastMoveBy == Side.WHITE ? RESULT_BLACK_WINS : RESULT_WHITE_WINS;
        String winner = lastMoveBy == Side.WHITE ? getBlack() : getWhite();
        yield with(KEY_RESULT, result).with(KEY_TERMINATION, winner + " won by resignation");
      }
      case TIME_FORFEIT -> {
        String result = lastMoveBy == Side.WHITE ? RESULT_BLACK_WINS : RESULT_WHITE_WINS;
        String winner = lastMoveBy == Side.WHITE ? getBlack() : getWhite();
        yield with(KEY_RESULT, result).with(KEY_TERMINATION, winner + " won on time");
      }
      case ABANDONED -> {
        String result = lastMoveBy == Side.WHITE ? RESULT_BLACK_WINS : RESULT_WHITE_WINS;
        String winner = lastMoveBy == Side.WHITE ? getBlack() : getWhite();
        yield with(KEY_RESULT, result).with(KEY_TERMINATION, winner + " won - opponent abandoned the game");
      }
      case STALEMATE -> with(KEY_RESULT, RESULT_DRAW).with(KEY_TERMINATION, "Stalemate");
      case DRAW -> with(KEY_RESULT, RESULT_DRAW).with(KEY_TERMINATION, "Draw");
      case DRAW_BY_REPETITION -> with(KEY_RESULT, RESULT_DRAW).with(KEY_TERMINATION, "Draw by repetition");
      case INSUFFICIENT_MATERIAL ->
          with(KEY_RESULT, RESULT_DRAW).with(KEY_TERMINATION, "Draw by insufficient material");
      case DRAW_AGREED -> with(KEY_RESULT, RESULT_DRAW).with(KEY_TERMINATION, "Draw by agreement");
    };
  }
}
