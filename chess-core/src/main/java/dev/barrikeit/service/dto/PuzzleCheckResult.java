package dev.barrikeit.service.dto;

/**
 * {@code outcome} is CORRECT (keep going, {@code reply} is the opponent's answer), WRONG, or SOLVED
 * (also when the player found a different checkmate than the stored line).
 */
public record PuzzleCheckResult(String outcome, String reply) {}
