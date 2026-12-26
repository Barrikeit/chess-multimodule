package dev.barrikeit.security.auth;

import dev.barrikeit.validation.Alphanumeric;
import dev.barrikeit.validation.Password;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The app shows each message alone, so every one names its field. */
public record RegisterRequest(
    @NotBlank(message = "Enter a username.")
        @Alphanumeric(message = "Username can only have letters and numbers.")
        @Size(max = 50, message = "Username can have 50 characters at most.")
        String username,
    @NotBlank(message = "Enter your email.")
        @Email(message = "Email is not a valid address.")
        @Size(max = 100, message = "Email can have 100 characters at most.")
        String email,
    @NotBlank(message = "Enter a password.")
        @Password(
            message =
                "Password must have at least 8 characters, with upper and lower case letters, a"
                    + " number, one of @#$%^&+= and no spaces.")
        String password) {

  @Override
  public String toString() {
    return "RegisterRequest"; // the generated one contains the password and the email
  }
}
