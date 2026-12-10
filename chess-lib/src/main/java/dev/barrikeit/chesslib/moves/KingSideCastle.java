package dev.barrikeit.chesslib.moves;

import dev.barrikeit.chesslib.Board;
import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.pieces.Piece;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Moves both the king and the rook atomically. This can't be split into a king move plus a
 * separate rook "consequence" applied afterward (as it was before Chess960 support): in Chess960
 * the king's target square can coincide with the rook's *starting* square (e.g. the king-side rook
 * already sitting on g1), and applying the two moves sequentially would have the rook's "remove
 * from source" step delete the king that was just placed there.
 */
public record KingSideCastle(Piece piece, Square from, Square to, Piece rook, Square rookFrom, Square rookTo)
    implements SimpleMove {

  @Override
  public Board applyOn(Board board) {
    Map<Square, Piece> pieces = new LinkedHashMap<>(board.getPieces());
    pieces.remove(from);
    pieces.remove(rookFrom);
    pieces.put(to, piece);
    pieces.put(rookTo, rook);
    return board.withPieces(pieces);
  }
}
