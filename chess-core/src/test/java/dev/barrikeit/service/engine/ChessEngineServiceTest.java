package dev.barrikeit.service.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.barrikeit.chesslib.game.Fen;
import dev.barrikeit.chesslib.game.Game;
import dev.barrikeit.chesslib.game.GameMetaData;
import dev.barrikeit.chesslib.game.GameSession;
import dev.barrikeit.chesslib.game.GameStatus;
import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.chesslib.pgn.Pgn;
import dev.barrikeit.exception.BadRequestException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ChessEngineServiceTest {

  private final ChessEngineService engine = new ChessEngineService();

  @Test
  void playsLegalMovesAndRejectsIllegalOnes() {
    GameSession session = engine.newSession(VariationType.NORMAL);
    engine.play(session, "e2", "e4", null);
    assertThrows(BadRequestException.class, () -> engine.play(session, "e2", "e4", null)); // empty square
    assertThrows(BadRequestException.class, () -> engine.play(session, "e7", "e4", null)); // pawn can't jump 3
    assertThrows(BadRequestException.class, () -> engine.play(session, "e1", "e2", null)); // not your piece
    assertThrows(BadRequestException.class, () -> engine.play(session, "zz", "e4", null)); // bad square
    engine.play(session, "e7", "e5", null);
  }

  @Test
  void foolsMateEndsTheGameAndNothingCanBePlayedAfterwards() {
    GameSession session = engine.newSession(VariationType.NORMAL);
    engine.playUci(session, "f2f3");
    engine.playUci(session, "e7e5");
    engine.playUci(session, "g2g4");
    var last = engine.playUci(session, "d8h4");
    assertEquals(GameStatus.CHECKMATE, session.getCurrentState().getGameStatus());
    assertEquals("Qh4#", engine.san(session.getCurrentState().getLastMove()));
    assertThrows(BadRequestException.class, () -> engine.playUci(session, "a2a3"));
    assertTrue(last != null);
  }

  @Test
  void promotionNeedsAPieceAndHonoursIt() {
    GameSession session = engine.sessionFromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1");
    assertThrows(BadRequestException.class, () -> engine.play(session, "a7", "a8", null));
    engine.play(session, "a7", "a8", "n");
    assertEquals("a7a8n", engine.uci(session.getCurrentState().getLastMove()));
  }

  @Test
  void pgnRoundTripsThroughTheLibraryParser() {
    GameSession session = engine.newSession(VariationType.NORMAL);
    for (String uci : List.of("e2e4", "e7e5", "g1f3", "b8c6", "f1b5")) engine.playUci(session, uci);
    String pgn =
        engine.toPgn(
            GameMetaData.createWithDefaults().with("White", "alice").with("Black", "bob").withResult(GameStatus.RESIGNATION, dev.barrikeit.chesslib.Side.BLACK),
            session.getStates());
    Game decoded = Pgn.decode(pgn).get(0);
    assertEquals("alice", decoded.metaData().get("White"));
    assertEquals(6, decoded.states().size()); // start + 5 plies
    assertEquals(Fen.encode(session.getCurrentState()), Fen.encode(decoded.states().get(5)));
  }

  /** Reads the seeded puzzles straight from the Flyway script so the SQL and the engine cannot drift apart. */
  @Test
  void everySeededPuzzleReplaysToItsSolution() throws Exception {
    Path sql = Path.of("..", "chess-rest", "src", "main", "resources", "db", "V2_2__puzzles_inserts.sql");
    String text = Files.readString(sql);
    Matcher m =
        Pattern.compile("nextval\\('puzzles_seq'\\),\\s*'([^']*)',\\s*'([^']*)',\\s*'([^']*)',\\s*'([^']*)'").matcher(text);
    int count = 0;
    while (m.find()) {
      count++;
      String desc = m.group(1);
      GameSession session = engine.sessionFromFen(m.group(2));
      engine.playUci(session, m.group(3));
      for (String uci : m.group(4).split(" ")) engine.playUci(session, uci);
      GameStatus end = session.getCurrentState().getGameStatus();
      assertEquals(GameStatus.CHECKMATE, end, desc + " must end in checkmate");
    }
    assertEquals(3, count);
  }
}
