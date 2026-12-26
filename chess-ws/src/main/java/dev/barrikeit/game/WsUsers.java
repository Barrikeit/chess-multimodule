package dev.barrikeit.game;

import dev.barrikeit.exception.NotFoundException;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.util.constants.ExceptionConstants;
import java.security.Principal;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * On the websocket the principal name is the username (on REST it is the user id), so the live
 * game code resolves it to an id once and remembers it.
 */
@Component
@RequiredArgsConstructor
public class WsUsers {

  private final UserRepository users;
  private final ConcurrentHashMap<String, UUID> ids = new ConcurrentHashMap<>();

  public UUID idOf(Principal principal) {
    String name = principal.getName().toLowerCase();
    UUID id = ids.get(name);
    if (id == null) {
      id =
          users
              .findByUsernameEqualsIgnoreCase(name)
              .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, name))
              .getId();
      ids.put(name, id);
    }
    return id;
  }
}
