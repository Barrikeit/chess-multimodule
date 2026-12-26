package dev.barrikeit.game;

import java.security.Principal;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/** Which users (by username) have an open STOMP session. Used to abandon games whose player stays away. */
@Component
public class PresenceTracker {

  private final ConcurrentHashMap<String, String> userBySession = new ConcurrentHashMap<>();

  @EventListener
  public void onConnected(SessionConnectedEvent event) {
    Principal user = event.getUser();
    if (user != null) {
      userBySession.put(StompHeaderAccessor.wrap(event.getMessage()).getSessionId(), user.getName().toLowerCase());
    }
  }

  @EventListener
  public void onDisconnect(SessionDisconnectEvent event) {
    userBySession.remove(event.getSessionId());
  }

  public boolean isOnline(String username) {
    return userBySession.containsValue(username.toLowerCase());
  }
}
