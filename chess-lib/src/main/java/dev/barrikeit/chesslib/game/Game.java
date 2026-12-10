package dev.barrikeit.chesslib.game;

import java.util.List;

/**
 * A chess game: its metadata plus the full sequence of positions, {@code states.get(0)} being the
 * starting position and {@code states.get(i)}'s {@code getLastMove()} being the ply that produced
 * it. PGN is just one on-disk notation for this - see {@link dev.barrikeit.chesslib.pgn.Pgn} for
 * import/export.
 */
public record Game(GameMetaData metaData, List<GameSnapshotState> states) {}
