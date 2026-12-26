package dev.barrikeit.game;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Ticks every second. Has its own thread on purpose: the websocket's TaskScheduler has one thread
 * and runs the broker heartbeats, which a database call here must not delay.
 */
@Component
@RequiredArgsConstructor
public class GameClockScheduler {

  private static final int CLOCK_EVERY_TICKS = 5;

  private final LiveGameService liveGames;
  private final AtomicInteger ticks = new AtomicInteger();
  private ScheduledExecutorService executor;

  @PostConstruct
  void start() {
    executor =
        Executors.newSingleThreadScheduledExecutor(
            r -> {
              Thread t = new Thread(r, "game-clock");
              t.setDaemon(true);
              return t;
            });
    executor.scheduleWithFixedDelay(
        () -> liveGames.tick(ticks.incrementAndGet() % CLOCK_EVERY_TICKS == 0), 1, 1, TimeUnit.SECONDS);
  }

  @PreDestroy
  void stop() {
    executor.shutdownNow();
  }
}
