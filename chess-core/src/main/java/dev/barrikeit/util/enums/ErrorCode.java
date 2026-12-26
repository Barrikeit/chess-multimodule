package dev.barrikeit.util.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Errors the app reacts to by {@code code}. The title is the text the user reads. */
@Getter
@AllArgsConstructor
public enum ErrorCode {
  VALIDATION(HttpStatus.BAD_REQUEST, "Some fields are not valid."),
  USERNAME_TAKEN(HttpStatus.CONFLICT, "That username is already taken."),
  EMAIL_TAKEN(HttpStatus.CONFLICT, "That email is already registered."),
  INVALID_CODE(HttpStatus.BAD_REQUEST, "That code is wrong or has expired."),
  BAD_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Wrong username or password."),
  ACCOUNT_NOT_VERIFIED(HttpStatus.FORBIDDEN, "Verify your email before logging in."),
  ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "This account is locked."),
  SESSION_EXPIRED(HttpStatus.UNAUTHORIZED, "Your session has expired. Please log in again."),
  FORBIDDEN(HttpStatus.FORBIDDEN, "You are not allowed to do this.");

  private final HttpStatus status;
  private final String title;
}
