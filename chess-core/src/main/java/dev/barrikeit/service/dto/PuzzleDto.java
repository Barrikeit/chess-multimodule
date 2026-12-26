package dev.barrikeit.service.dto;

import dev.barrikeit.model.domain.Puzzle;

/** What the app needs to show a puzzle. The solution is never sent: moves are checked on the server. */
public record PuzzleDto(
    Long id,
    String description,
    String fen,
    String setupMove,
    int rating,
    String themes,
    int playerMoves,
    boolean solved,
    int attempts) {

  public static PuzzleDto from(Puzzle p, boolean solved, int attempts) {
    int plies = p.getSolution().trim().split("\\s+").length;
    return new PuzzleDto(
        p.getId(),
        p.getDescription(),
        p.getFen(),
        p.getSetupMove(),
        p.getRating(),
        p.getThemes(),
        (plies + 1) / 2,
        solved,
        attempts);
  }
}
