package dev.barrikeit.game;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** The games being played right now. Single instance: a second server would not see these. */
@Component
public class GameRegistry {

  private final ConcurrentHashMap<UUID, LiveGame> games = new ConcurrentHashMap<>();

  public void add(LiveGame game) {
    games.put(game.id(), game);
  }

  public LiveGame get(UUID id) {
    return games.get(id);
  }

  public void remove(UUID id) {
    games.remove(id);
  }

  public Collection<LiveGame> all() {
    return games.values();
  }

}
