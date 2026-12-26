package dev.barrikeit.service.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** The moves the player has made so far in UCI ({@code e2e4}, {@code e7e8q}), in order. */
public record PuzzleCheckRequest(
    @NotEmpty(message = "Moves are required.") List<String> moves) {}
