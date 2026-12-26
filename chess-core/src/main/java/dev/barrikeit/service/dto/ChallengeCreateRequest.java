package dev.barrikeit.service.dto;

import dev.barrikeit.chesslib.game.VariationType;
import dev.barrikeit.util.enums.ColorPreference;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Everything but {@code timeControl} is optional: defaults are NORMAL, RANDOM and rated. A set
 * {@code opponent} makes it a direct challenge instead of an open seek.
 */
public record ChallengeCreateRequest(
    @NotBlank(message = "Time control is required.")
        @Size(max = 30, message = "Time control can have 30 characters at most.")
        String timeControl,
    VariationType variant,
    ColorPreference color,
    Boolean rated,
    Integer minRating,
    Integer maxRating,
    @Size(max = 100, message = "Opponent can have 100 characters at most.") String opponent) {}
