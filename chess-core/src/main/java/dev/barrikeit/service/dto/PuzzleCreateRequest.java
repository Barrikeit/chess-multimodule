package dev.barrikeit.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PuzzleCreateRequest(
    @NotBlank(message = "Description is required.")
        @Size(max = 255, message = "Description can have 255 characters at most.")
        String description,
    @NotBlank(message = "FEN is required.")
        @Size(max = 100, message = "FEN can have 100 characters at most.")
        String fen,
    @Size(max = 5, message = "Setup move can have 5 characters at most.") String setupMove,
    @NotBlank(message = "Solution is required.")
        @Size(max = 500, message = "Solution can have 500 characters at most.")
        String solution,
    Integer rating,
    @Size(max = 255, message = "Themes can have 255 characters at most.") String themes) {}
