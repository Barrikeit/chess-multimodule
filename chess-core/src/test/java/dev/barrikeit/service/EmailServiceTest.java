package dev.barrikeit.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import dev.barrikeit.config.ApplicationProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class EmailServiceTest {

  private static final String EMAIL = "alice@example.test";
  private static final String CODE = "123456";

  private final JavaMailSender sender = mock(JavaMailSender.class);
  private final EmailService service =
      new EmailService(sender, new ApplicationProperties.MailProperties());
  private final Logger logger = Logger.getLogger(EmailService.class.getName());
  private final List<String> logged = new ArrayList<>();
  private final Handler handler =
      new Handler() {
        @Override
        public void publish(LogRecord entry) {
          logged.add(entry.getMessage() + entry.getThrown());
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}
      };

  @BeforeEach
  void listen() {
    logger.addHandler(handler);
  }

  @AfterEach
  void stopListening() {
    logger.removeHandler(handler);
  }

  @Test
  void sendsTheCodeAndLogsNeitherItNorTheAddress() {
    service.sendVerificationCode(EMAIL, "Alice", CODE);

    ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(sender).send(message.capture());
    assertArrayEquals(new String[] {EMAIL}, message.getValue().getTo());
    assertTrue(message.getValue().getText().contains(CODE));
    assertNothingLeaked();
  }

  @Test
  void aFailedEmailIsOnlyLoggedWithoutTheAddress() {
    doThrow(new MailSendException("Invalid address <" + EMAIL + ">"))
        .when(sender)
        .send(any(SimpleMailMessage.class));
    assertDoesNotThrow(() -> service.sendVerificationCode(EMAIL, "Alice", CODE));
    assertNothingLeaked();
  }

  private void assertNothingLeaked() {
    assertEquals(1, logged.size());
    assertFalse(logged.get(0).contains(EMAIL) || logged.get(0).contains(CODE));
  }
}
