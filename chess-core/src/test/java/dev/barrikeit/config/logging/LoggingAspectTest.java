package dev.barrikeit.config.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Arguments, results and exception messages contain emails, so none of them may be logged. */
class LoggingAspectTest {

  private static final String TYPE = "dev.barrikeit.service.Traced";
  private static final String SECRET = "alice@example.test";

  private final Logger logger = Logger.getLogger(TYPE);
  private final List<String> lines = new ArrayList<>();
  private final ProceedingJoinPoint call = mock(ProceedingJoinPoint.class);
  private final Handler handler =
      new Handler() {
        @Override
        public void publish(LogRecord entry) {
          lines.add(entry.getMessage() + Arrays.toString(entry.getParameters()) + entry.getThrown());
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}
      };

  @BeforeEach
  void setUp() {
    logger.setLevel(Level.ALL);
    logger.addHandler(handler);
    Signature signature = mock(Signature.class);
    when(signature.getDeclaringTypeName()).thenReturn(TYPE);
    when(signature.getName()).thenReturn("find");
    when(call.getSignature()).thenReturn(signature);
    when(call.getArgs()).thenReturn(new Object[] {SECRET});
  }

  @AfterEach
  void tearDown() {
    logger.removeHandler(handler);
  }

  @Test
  void argumentsAndResultsAreNotLogged() throws Throwable {
    when(call.proceed()).thenReturn(SECRET);
    assertEquals(SECRET, new LoggingAspect(null).logAround(call));
    assertOnlyTheMethodIsLogged();
  }

  @Test
  void exceptionMessagesAreNotLogged() throws Throwable {
    when(call.proceed()).thenThrow(new IllegalStateException(SECRET));
    assertThrows(IllegalStateException.class, () -> new LoggingAspect(null).logAround(call));
    assertOnlyTheMethodIsLogged();
  }

  private void assertOnlyTheMethodIsLogged() {
    assertEquals(2, lines.size());
    assertTrue(lines.stream().allMatch(line -> line.contains("find")));
    assertFalse(lines.toString().contains(SECRET));
  }
}
