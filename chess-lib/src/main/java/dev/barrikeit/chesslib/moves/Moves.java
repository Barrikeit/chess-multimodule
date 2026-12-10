package dev.barrikeit.chesslib.moves;

import dev.barrikeit.chesslib.Bitboard;
import dev.barrikeit.chesslib.Board;
import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.game.GameSnapshotState;
import dev.barrikeit.chesslib.pieces.Offset;
import dev.barrikeit.chesslib.pieces.Piece;
import java.util.ArrayList;
import java.util.List;

public final class Moves {

  private Moves() {}

  public static List<Square> targetPositions(List<BoardMove> moves) {
    return moves.stream().map(BoardMove::getTo).toList();
  }

  /** Simple, single-step move of a piece. */
  public static BoardMove singleMove(Piece piece, GameSnapshotState gameSnapshotState, int fileOffset, int rankOffset) {
    Board board = gameSnapshotState.getBoard();
    Square square = board.find(piece);
    if (square == null) return null;

    Square target = board.getSquare(square.file() + fileOffset, square.rank() + rankOffset);
    if (target == null || board.hasPiece(target, piece.getSide())) return null;

    Piece targetPiece = board.getPiece(target);
    PreMove preMove = targetPiece != null ? new Capture(targetPiece, target) : null;
    return new BoardMove(new Move(piece, square, target), preMove, null);
  }

  /**
   * All the moves in every given direction for a sliding piece (rook/bishop/queen), stopping at
   * the first blocking piece. Computed in O(1) per line via Hyperbola Quintessence ({@link
   * Bitboard#fileAttacks}/{@code rankAttacks}/{@code diagA1H8Attacks}/{@code diagH1A8Attacks})
   * rather than stepping - {@code directions} is only used to decide which pair of lines (the
   * orthogonal file+rank pair, the diagonal pair, or both) applies; every caller (Rook/Bishop/
   * Queen) always passes a complete pair, never a partial subset.
   */
  public static List<BoardMove> lineMoves(Piece piece, GameSnapshotState gameSnapshotState, List<Offset> directions) {
    Board board = gameSnapshotState.getBoard();
    Square square = board.find(piece);
    if (square == null) return List.of();

    boolean wantsOrthogonal = directions.stream().anyMatch(o -> o.getFileOffset() == 0 || o.getRankOffset() == 0);
    boolean wantsDiagonal = directions.stream().anyMatch(o -> o.getFileOffset() != 0 && o.getRankOffset() != 0);

    long occupancy = board.getAllOccupancy();
    long attacks = 0L;
    if (wantsOrthogonal) {
      attacks |= Bitboard.fileAttacks(square, occupancy) | Bitboard.rankAttacks(square, occupancy);
    }
    if (wantsDiagonal) {
      attacks |= Bitboard.diagA1H8Attacks(square, occupancy) | Bitboard.diagH1A8Attacks(square, occupancy);
    }
    attacks &= ~board.getOccupancy(piece.getSide());

    return toBoardMoves(board, piece, square, attacks);
  }

  private static List<BoardMove> toBoardMoves(Board board, Piece piece, Square from, long targetSquares) {
    List<BoardMove> moves = new ArrayList<>();
    long remaining = targetSquares;
    while (remaining != 0L) {
      int index = Bitboard.bitScanForward(remaining);
      Square target = Square.allSquares[index];
      Move move = new Move(piece, from, target);
      Piece targetPiece = board.getPiece(target);
      moves.add(targetPiece == null ? new BoardMove(move) : new BoardMove(move, new Capture(targetPiece, target), null));
      remaining = Bitboard.extractLsb(remaining);
    }
    return moves;
  }
}
