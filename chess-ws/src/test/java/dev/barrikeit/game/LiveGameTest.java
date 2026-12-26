package dev.barrikeit.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.game.GameSession;
import dev.barrikeit.service.engine.ChessEngineService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveGameTest {

  private final UUID whiteId = UUID.randomUUID();
  private final UUID blackId = UUID.randomUUID();

  private LiveGame game() {
    return new LiveGame(UUID.randomUUID(), whiteId, "alice", blackId, "bob", "300+3", GameSession.newGame());
  }

  @Test
  void onlyTheSideToMoveHasARunningClock() throws InterruptedException {
    LiveGame g = game();
    Thread.sleep(60);
    assertTrue(g.remainingMillis(Side.WHITE) < 300_000, "white's clock runs");
    assertEquals(300_000, g.remainingMillis(Side.BLACK), "black's clock is frozen");
  }

  @Test
  void switchingChargesTheMoverAddsTheIncrementAndStartsTheOpponent() throws InterruptedException {
    LiveGame g = game();
    Thread.sleep(60);
    long before = g.remainingMillis(Side.WHITE); // read before the move changes the turn
    new ChessEngineService().play(g.session(), "e2", "e4", null);
    g.switchClock(Side.WHITE, before);
    assertEquals(Side.BLACK, g.turn());
    assertEquals(before + 3_000, g.remainingMillis(Side.WHITE), "white keeps what was left plus the 3s increment, frozen");
    Thread.sleep(60);
    assertEquals(before + 3_000, g.remainingMillis(Side.WHITE));
    assertTrue(g.remainingMillis(Side.BLACK) < 300_000, "black's clock is running now");
  }

  @Test
  void identifiesPlayersByIdAndNamesThemForMessaging() {
    LiveGame g = game();
    assertEquals(Side.WHITE, g.sideOf(whiteId));
    assertEquals(Side.BLACK, g.sideOf(blackId));
    assertNull(g.sideOf(UUID.randomUUID()));
    assertEquals("bob", g.playerOf(Side.BLACK));
  }

  @Test
  void goneTimerCountsUpWhileOfflineAndResetsOnReturn() {
    LiveGame g = game();
    assertEquals(0, g.goneForMillis(Side.WHITE, true, 1_000));
    assertEquals(0, g.goneForMillis(Side.WHITE, false, 2_000)); // just left
    assertEquals(5_000, g.goneForMillis(Side.WHITE, false, 7_000));
    assertEquals(0, g.goneForMillis(Side.WHITE, true, 8_000)); // came back
    assertEquals(0, g.goneForMillis(Side.WHITE, false, 9_000)); // timer restarts
  }
}
