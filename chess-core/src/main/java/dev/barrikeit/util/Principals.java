package dev.barrikeit.util;

import java.security.Principal;
import java.util.UUID;
import org.springframework.security.core.Authentication;

/** The JWT filters name the principal after the user's id (not the username). */
public final class Principals {

  private static final String ADMIN = "ADM"; // role code of the administrators

  private Principals() {}

  public static UUID userId(Principal principal) {
    return UUID.fromString(principal.getName());
  }

  public static boolean isAdmin(Authentication authentication) {
    return authentication.getAuthorities().stream().anyMatch(a -> ADMIN.equals(a.getAuthority()));
  }
}
