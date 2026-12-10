package dev.barrikeit.chesslib.moves;

import dev.barrikeit.chesslib.Board;
import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.pieces.Piece;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Moves both the king and the rook atomically - see {@link KingSideCastle} for why this can't be
 * split into a king move plus a separate rook "consequence".
 */
public record QueenSideCastle(Piece piece, Square from, Square to, Piece rook, Square rookFrom, Square rookTo)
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
