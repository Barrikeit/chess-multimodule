package dev.barrikeit.security.auth;

import jakarta.validation.constraints.NotBlank;

public record ResendCodeRequest(@NotBlank(message = "Enter your username.") String username) {}
