package dev.barrikeit.game;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.game.GameSession;
import java.util.UUID;

/**
 * A game being played: the engine session plus the clocks and the pending draw offer. Held in
 * memory only; the database sees it when it starts and when it ends. Not thread-safe by itself:
 * {@link LiveGameService} synchronizes on the instance.
 */
public final class LiveGame {

  private final UUID id;
  private final UUID whiteId;
  private final UUID blackId;
  private final String white;
  private final String black;
  private final String timeControl;
  private final GameSession session;
  private final long incrementMillis;
  private long whiteMillis;
  private long blackMillis;
  private long turnStartedNanos;
  private Side drawOfferedBy;
  private Long whiteGoneSince;
  private Long blackGoneSince;

  public LiveGame(
      UUID id, UUID whiteId, String white, UUID blackId, String black, String timeControl, GameSession session) {
    this.id = id;
    this.whiteId = whiteId;
    this.blackId = blackId;
    this.white = white;
    this.black = black;
    this.timeControl = timeControl;
    this.session = session;
    String[] parts = timeControl.split("\\+");
    this.whiteMillis = this.blackMillis = Long.parseLong(parts[0]) * 1000;
    this.incrementMillis = Long.parseLong(parts[1]) * 1000;
    this.turnStartedNanos = System.nanoTime();
  }

  public UUID id() {
    return id;
  }

  public String white() {
    return white;
  }

  public String black() {
    return black;
  }

  public String timeControl() {
    return timeControl;
  }

  public GameSession session() {
    return session;
  }

  public UUID whiteId() {
    return whiteId;
  }

  public UUID blackId() {
    return blackId;
  }

  public UUID playerIdOf(Side side) {
    return side == Side.WHITE ? whiteId : blackId;
  }

  /** Username of the player, which is what websocket destinations are addressed to. */
  public String playerOf(Side side) {
    return side == Side.WHITE ? white : black;
  }

  /** The side the user plays, or null if they are not in this game. */
  public Side sideOf(UUID userId) {
    if (whiteId.equals(userId)) return Side.WHITE;
    if (blackId.equals(userId)) return Side.BLACK;
    return null;
  }

  public Side turn() {
    return session.getCurrentState().getTurn();
  }

  /** Time left for {@code side}, counting the running clock of the side to move. */
  public long remainingMillis(Side side) {
    long stored = side == Side.WHITE ? whiteMillis : blackMillis;
    return side == turn() ? stored - elapsedMillis() : stored;
  }

  /**
   * Hands the clock to the opponent after a move. {@code remainingBeforeMove} must be read with
   * {@link #remainingMillis} <em>before</em> the move is applied, because applying it changes whose
   * turn it is; the increment is added here.
   */
  public void switchClock(Side mover, long remainingBeforeMove) {
    long left = remainingBeforeMove + incrementMillis;
    if (mover == Side.WHITE) whiteMillis = left;
    else blackMillis = left;
    turnStartedNanos = System.nanoTime();
  }

  public Side drawOfferedBy() {
    return drawOfferedBy;
  }

  public void drawOfferedBy(Side side) {
    this.drawOfferedBy = side;
  }

  /** Records whether a player is connected; returns for how long (ms) they have been gone, 0 if present. */
  public long goneForMillis(Side side, boolean online, long nowMillis) {
    Long since = side == Side.WHITE ? whiteGoneSince : blackGoneSince;
    Long updated = online ? null : (since == null ? nowMillis : since);
    if (side == Side.WHITE) whiteGoneSince = updated;
    else blackGoneSince = updated;
    return updated == null ? 0 : nowMillis - updated;
  }

  private long elapsedMillis() {
    return (System.nanoTime() - turnStartedNanos) / 1_000_000;
  }
}
