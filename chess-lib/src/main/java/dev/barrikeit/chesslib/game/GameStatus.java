package dev.barrikeit.chesslib.game;

/**
 * Rules-based outcomes ({@code CHECKMATE}..{@code INSUFFICIENT_MATERIAL}) are computed by {@link
 * GameSnapshotState#calculateAppliedMove}. The procedural ones ({@code RESIGNATION}, {@code
 * TIME_FORFEIT}, {@code ABANDONED}, {@code DRAW_AGREED}) aren't board-rules outcomes, so nothing in
 * the engine sets them - they're set by whatever session/WS layer handles a clock running out, a
 * disconnect, a resignation action, or an agreed draw.
 */
public enum GameStatus {
  IN_PROGRESS, CHECKMATE, STALEMATE, DRAW, RESIGNATION, DRAW_BY_REPETITION, INSUFFICIENT_MATERIAL,
  TIME_FORFEIT, ABANDONED, DRAW_AGREED
}
