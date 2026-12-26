package dev.barrikeit.security.auth;

import jakarta.validation.constraints.NotBlank;

/** Checks only that there is something: any password that could be registered must be accepted. */
public record LoginRequest(
    @NotBlank(message = "Enter your username.") String username,
    @NotBlank(message = "Enter your password.") String password) {

  @Override
  public String toString() {
    return "LoginRequest"; // the generated one contains the password
  }
}
