package dev.barrikeit.service.filter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.barrikeit.exception.ForbiddenException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** A search by email would tell a user whose email it is, even if the answer hides it. */
class UserFilterBuilderTest {

  private static final Pageable PAGE = PageRequest.of(0, 20);
  private static final Pageable BY_EMAIL = PageRequest.of(0, 20, Sort.by("email"));

  @AfterEach
  void logOut() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void aUserCanOnlySearchAndSortByUsername() {
    logIn("USR");
    assertDoesNotThrow(() -> new UserFilterBuilder(PAGE, "username:ali"));
    assertDoesNotThrow(
        () -> new UserFilterBuilder(PageRequest.of(0, 20, Sort.by("username")), ""));
    for (String search : List.of("email:ali", "name:ali", "roles:ADM", "username:a;email:b")) {
      assertThrows(ForbiddenException.class, () -> new UserFilterBuilder(PAGE, search));
    }
    assertThrows(ForbiddenException.class, () -> new UserFilterBuilder(BY_EMAIL, ""));
  }

  @Test
  void anAdministratorCanUseEveryFilter() {
    logIn("ADM");
    assertDoesNotThrow(() -> new UserFilterBuilder(BY_EMAIL, "email:ali;name:ali"));
  }

  private static void logIn(String role) {
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(
                "id", null, List.of(new SimpleGrantedAuthority(role))));
  }
}
