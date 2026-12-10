package dev.barrikeit.chesslib.pieces;

import dev.barrikeit.chesslib.Board;
import dev.barrikeit.chesslib.Side;
import dev.barrikeit.chesslib.Square;
import dev.barrikeit.chesslib.game.CastlingRules;
import dev.barrikeit.chesslib.game.GameSnapshotState;
import dev.barrikeit.chesslib.moves.BoardMove;
import dev.barrikeit.chesslib.moves.KingSideCastle;
import dev.barrikeit.chesslib.moves.Moves;
import dev.barrikeit.chesslib.moves.QueenSideCastle;
import dev.barrikeit.chesslib.moves.SimpleMove;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class King implements Piece {

  public static final List<Offset> TARGET_LOCATIONS =
      Stream.concat(Bishop.OFFSETS.stream(), Rook.OFFSETS.stream()).toList();

  private final Side side;
  private final String fanSymbol;
  private final String fenSymbol;

  public King(Side side) {
    this.side = side;
    this.fanSymbol = side == Side.WHITE ? "♔" : "♚";
    this.fenSymbol = side == Side.WHITE ? "K" : "k";
  }

  @Override
  public Side getSide() {
    return side;
  }

  @Override
  public int getValue() {
    return Integer.MAX_VALUE;
  }

  @Override
  public String getFanSymbol() {
    return fanSymbol;
  }

  @Override
  public String getFenSymbol() {
    return fenSymbol;
  }

  @Override
  public List<BoardMove> pseudoLegalMoves(GameSnapshotState gameSnapshotState, boolean check) {
    List<BoardMove> moves = new ArrayList<>();
    for (Offset offset : TARGET_LOCATIONS) {
      BoardMove move = Moves.singleMove(this, gameSnapshotState, offset.getFileOffset(), offset.getRankOffset());
      if (move != null) moves.add(move);
    }

    if (!check) {
      BoardMove kingSide = castleKingSide(gameSnapshotState);
      if (kingSide != null) moves.add(kingSide);
      BoardMove queenSide = castleQueenSide(gameSnapshotState);
      if (queenSide != null) moves.add(queenSide);
    }

    return moves;
  }

  private BoardMove castleKingSide(GameSnapshotState gameSnapshotState) {
    if (gameSnapshotState.hasCheck()) return null;
    if (!gameSnapshotState.getCastlingState().get(side).canCastleKingSide()) return null;
    return castle(gameSnapshotState, gameSnapshotState.getCastlingRules().get(side, true), true);
  }

  private BoardMove castleQueenSide(GameSnapshotState gameSnapshotState) {
    if (gameSnapshotState.hasCheck()) return null;
    if (!gameSnapshotState.getCastlingState().get(side).canCastleQueenSide()) return null;
    return castle(gameSnapshotState, gameSnapshotState.getCastlingRules().get(side, false), false);
  }

  private BoardMove castle(GameSnapshotState gameSnapshotState, CastlingRules.CastlePath path, boolean kingSide) {
    Board board = gameSnapshotState.getBoard();
    if ((board.getAllOccupancy() & path.emptyMask()) != 0L) return null;
    for (Square square : path.attackCheckSquares()) {
      if (gameSnapshotState.isSquareAttackedBy(square, side.flip())) return null;
    }
    Piece rook = board.getPiece(path.rookFrom());
    if (!(rook instanceof Rook)) return null;

    SimpleMove kingMove = kingSide
        ? new KingSideCastle(this, path.king(), path.kingTarget(), rook, path.rookFrom(), path.rookTarget())
        : new QueenSideCastle(this, path.king(), path.kingTarget(), rook, path.rookFrom(), path.rookTarget());
    return new BoardMove(kingMove);
  }
}
