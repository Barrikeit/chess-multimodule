package dev.barrikeit.security.auth;

import jakarta.validation.constraints.NotBlank;

public record VerifyRequest(
    @NotBlank(message = "Enter your username.") String username,
    @NotBlank(message = "Enter the verification code.") String code) {

  @Override
  public String toString() {
    return "VerifyRequest"; // the generated one contains the code
  }
}
