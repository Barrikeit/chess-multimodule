package dev.barrikeit.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PuzzleCreateRequest(
    @NotBlank @Size(max = 255) String description,
    @NotBlank @Size(max = 100) String fen,
    @Size(max = 5) String setupMove,
    @NotBlank @Size(max = 500) String solution,
    Integer rating,
    @Size(max = 255) String themes) {}
