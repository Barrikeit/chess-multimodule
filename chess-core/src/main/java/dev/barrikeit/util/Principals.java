package dev.barrikeit.util;

import java.security.Principal;
import java.util.UUID;

/** The JWT filters name the principal after the user's id (not the username). */
public final class Principals {

  private Principals() {}

  public static UUID userId(Principal principal) {
    return UUID.fromString(principal.getName());
  }
}
