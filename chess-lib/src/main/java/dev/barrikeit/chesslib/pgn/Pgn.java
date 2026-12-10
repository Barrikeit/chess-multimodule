package dev.barrikeit.chesslib.pgn;

import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.game.Fen;
import dev.barrikeit.chesslib.game.Game;
import dev.barrikeit.chesslib.game.GameMetaData;
import dev.barrikeit.chesslib.game.GameSnapshotState;
import dev.barrikeit.chesslib.game.GameStateTransition;
import dev.barrikeit.chesslib.moves.AppliedMove;
import dev.barrikeit.chesslib.moves.BoardMove;
import dev.barrikeit.chesslib.moves.KingSideCastle;
import dev.barrikeit.chesslib.moves.MoveEffect;
import dev.barrikeit.chesslib.moves.Promotion;
import dev.barrikeit.chesslib.moves.QueenSideCastle;
import dev.barrikeit.chesslib.pieces.Bishop;
import dev.barrikeit.chesslib.pieces.King;
import dev.barrikeit.chesslib.pieces.Knight;
import dev.barrikeit.chesslib.pieces.Pawn;
import dev.barrikeit.chesslib.pieces.Piece;
import dev.barrikeit.chesslib.pieces.Queen;
import dev.barrikeit.chesslib.pieces.Rook;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** PGN (Portable Game Notation) encode/decode - tag pairs plus movetext. */
public final class Pgn {

  private Pgn() {}

  private static final List<String> TAG_ORDER = List.of(
      GameMetaData.KEY_EVENT, GameMetaData.KEY_SITE, GameMetaData.KEY_DATE, GameMetaData.KEY_ROUND,
      GameMetaData.KEY_WHITE, GameMetaData.KEY_BLACK, GameMetaData.KEY_RESULT);

  private static final Pattern TAG_LINE = Pattern.compile("^\\[(\\S+)\\s+\"(.*)\"]\\s*$");
  private static final Pattern MOVE_NUMBER = Pattern.compile("\\d+\\.+");
  private static final Pattern NAG = Pattern.compile("\\$\\d+");
  private static final Set<String> RESULT_TOKENS = Set.of(
      GameMetaData.RESULT_WHITE_WINS, GameMetaData.RESULT_BLACK_WINS,
      GameMetaData.RESULT_DRAW, GameMetaData.RESULT_UNKNOWN);

  // ---------------------------------------------------------------------
  // Encode
  // ---------------------------------------------------------------------

  public static String encode(Game game) {
    StringBuilder sb = new StringBuilder();
    appendTags(sb, game.metaData());
    sb.append('\n');
    sb.append(encodeMovetext(game));
    return sb.toString();
  }

  private static void appendTags(StringBuilder sb, GameMetaData tags) {
    Set<String> written = new LinkedHashSet<>();
    for (String key : TAG_ORDER) {
      String value = tags.get(key);
      if (value == null) continue;
      appendTagLine(sb, key, value);
      written.add(key);
    }
    for (Map.Entry<String, String> entry : tags.tags().entrySet()) {
      if (!written.contains(entry.getKey())) appendTagLine(sb, entry.getKey(), entry.getValue());
    }
  }

  private static void appendTagLine(StringBuilder sb, String key, String value) {
    sb.append('[').append(key).append(" \"").append(value).append("\"]\n");
  }

  private static String encodeMovetext(Game game) {
    List<GameSnapshotState> states = game.states();
    StringBuilder sb = new StringBuilder();
    Side startingTurn = states.get(0).getTurn();

    for (int i = 1; i < states.size(); i++) {
      AppliedMove move = states.get(i).getLastMove();
      Side mover = (i % 2 == 1) ? startingTurn : startingTurn.flip();
      int virtualPly = i + (startingTurn == Side.BLACK ? 1 : 0);
      int moveNumber = (virtualPly + 1) / 2;

      if (!sb.isEmpty()) sb.append(' ');
      if (mover == Side.WHITE) {
        sb.append(moveNumber).append(". ");
      } else if (i == 1) {
        sb.append(moveNumber).append("... ");
      }
      sb.append(moveNotation(move));
    }

    String result = game.metaData().getResult();
    if (result != null) {
      if (!sb.isEmpty()) sb.append(' ');
      sb.append(result);
    }
    return sb.toString();
  }

  private static String moveNotation(AppliedMove move) {
    String base = move.toString(false, false);
    return move.effect() == MoveEffect.CHECKMATE ? base + "#" : base;
  }

  // ---------------------------------------------------------------------
  // Decode
  // ---------------------------------------------------------------------

  public static List<Game> decode(String pgn) {
    List<Game> games = new ArrayList<>();
    for (String block : splitGames(pgn)) {
      games.add(decodeGame(block));
    }
    return games;
  }

  private static List<String> splitGames(String pgn) {
    List<String> blocks = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    for (String line : pgn.split("\\R")) {
      String trimmed = line.trim();
      if (trimmed.isEmpty() && current.isEmpty()) continue;
      current.append(line).append('\n');
      if (endsWithResultToken(trimmed)) {
        blocks.add(current.toString());
        current = new StringBuilder();
      }
    }
    if (!current.toString().isBlank()) blocks.add(current.toString());
    return blocks;
  }

  private static boolean endsWithResultToken(String line) {
    for (String token : RESULT_TOKENS) {
      if (line.equals(token) || line.endsWith(" " + token)) return true;
    }
    return false;
  }

  private static Game decodeGame(String block) {
    Map<String, String> tagMap = new LinkedHashMap<>();
    StringBuilder movetext = new StringBuilder();
    for (String line : block.split("\\R")) {
      String trimmed = line.trim();
      if (trimmed.isEmpty()) continue;
      Matcher matcher = TAG_LINE.matcher(trimmed);
      if (matcher.matches()) {
        tagMap.put(matcher.group(1), matcher.group(2));
      } else {
        movetext.append(trimmed).append(' ');
      }
    }
    GameMetaData tags = new GameMetaData(tagMap);

    String cleaned = stripVariations(movetext.toString());
    cleaned = stripComments(cleaned);
    cleaned = cleaned.replaceAll("(\\d+\\.+)(?=\\S)", "$1 "); // "1.e4" -> "1. e4"

    GameSnapshotState initial = tags.getFen() != null ? Fen.decode(tags.getFen()) : GameSnapshotState.newGame();
    List<GameSnapshotState> states = new ArrayList<>();
    states.add(initial);
    GameSnapshotState current = initial;

    for (String token : cleaned.trim().split("\\s+")) {
      if (token.isEmpty()) continue;
      if (MOVE_NUMBER.matcher(token).matches()) continue;
      if (NAG.matcher(token).matches()) continue;
      if (RESULT_TOKENS.contains(token)) continue;

      BoardMove move = resolveSanMove(current, token);
      GameStateTransition transition = current.calculateAppliedMove(move, states);
      states.add(transition.toGameState());
      current = transition.toGameState();
    }

    return new Game(tags, states);
  }

  /** Strips {@code (...)} variations - these can nest, unlike comments. */
  private static String stripVariations(String text) {
    StringBuilder sb = new StringBuilder();
    int depth = 0;
    for (char c : text.toCharArray()) {
      if (c == '(') {
        depth++;
      } else if (c == ')') {
        if (depth > 0) depth--;
      } else if (depth == 0) {
        sb.append(c);
      }
    }
    return sb.toString();
  }

  private static String stripComments(String text) {
    return text.replaceAll("\\{[^}]*}", " ");
  }

  // ---------------------------------------------------------------------
  // SAN resolution - reuses the existing engine's legal-move generation
  // ---------------------------------------------------------------------

  private static BoardMove resolveSanMove(GameSnapshotState state, String rawToken) {
    String san = rawToken.replaceAll("[+#!?]+$", "");
    Side turn = state.getTurn();

    if (san.equals("O-O")) return findCastle(state, turn, true);
    if (san.equals("O-O-O")) return findCastle(state, turn, false);

    Character promotionLetter = null;
    int eq = san.indexOf('=');
    if (eq >= 0) {
      promotionLetter = Character.toUpperCase(san.charAt(eq + 1));
      san = san.substring(0, eq);
    }

    if (san.length() < 2) throw new PgnException("Unrecognized SAN move: " + rawToken);
    String destinationStr = san.substring(san.length() - 2);
    Square destination;
    try {
      destination = Square.fromValue(destinationStr.toUpperCase());
    } catch (IllegalArgumentException e) {
      throw new PgnException("Unrecognized destination square in: " + rawToken);
    }

    String prefix = san.substring(0, san.length() - 2).replace("x", "");

    Class<? extends Piece> pieceType;
    String disambiguation;
    if (!prefix.isEmpty() && "NBRQK".indexOf(prefix.charAt(0)) >= 0) {
      pieceType = pieceClassFor(prefix.charAt(0));
      disambiguation = prefix.substring(1);
    } else {
      pieceType = Pawn.class;
      disambiguation = prefix;
    }

    List<BoardMove> matches = new ArrayList<>();
    for (Square candidate : state.getBoard().find(pieceType, turn)) {
      if (!disambiguation.isEmpty() && !matchesDisambiguation(candidate, disambiguation)) continue;

      for (BoardMove move : state.legalMovesFrom(candidate)) {
        if (move.getTo() != destination) continue;
        boolean isPromotion = move.getConsequence() instanceof Promotion;
        if (promotionLetter != null) {
          if (!isPromotion) continue;
          Promotion promotion = (Promotion) move.getConsequence();
          if (Character.toUpperCase(promotion.piece().getFenSymbol().charAt(0)) != promotionLetter) continue;
        } else if (isPromotion) {
          continue;
        }
        matches.add(move);
      }
    }

    if (matches.size() != 1) {
      throw new PgnException("Could not resolve SAN move '" + rawToken + "' (" + matches.size() + " candidates)");
    }
    return matches.get(0);
  }

  private static boolean matchesDisambiguation(Square square, String disambiguation) {
    if (disambiguation.length() == 2) {
      return square == Square.fromValue(disambiguation.toUpperCase());
    }
    char c = disambiguation.charAt(0);
    if (Character.isDigit(c)) {
      return square.rank() == Character.getNumericValue(c) - 1;
    }
    return square.file() == Character.toLowerCase(c) - 'a';
  }

  private static Class<? extends Piece> pieceClassFor(char letter) {
    return switch (letter) {
      case 'N' -> Knight.class;
      case 'B' -> Bishop.class;
      case 'R' -> Rook.class;
      case 'Q' -> Queen.class;
      case 'K' -> King.class;
      default -> throw new PgnException("Unknown piece letter: " + letter);
    };
  }

  private static BoardMove findCastle(GameSnapshotState state, Side turn, boolean kingSide) {
    List<Square> kingSquares = state.getBoard().find(King.class, turn);
    if (kingSquares.isEmpty()) throw new PgnException("No king found for " + turn);
    Square kingSquare = kingSquares.get(0);
    for (BoardMove move : state.legalMovesFrom(kingSquare)) {
      if (kingSide && move.getMove() instanceof KingSideCastle) return move;
      if (!kingSide && move.getMove() instanceof QueenSideCastle) return move;
    }
    throw new PgnException("Castle not available: " + (kingSide ? "O-O" : "O-O-O"));
  }
}
