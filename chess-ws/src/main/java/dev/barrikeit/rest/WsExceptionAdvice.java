package dev.barrikeit.rest;

import dev.barrikeit.exception.BaseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.web.bind.annotation.ControllerAdvice;

/** A rejected action reaches only the player who sent it, on {@code /user/queue/errors}. */
@Slf4j
@ControllerAdvice
public class WsExceptionAdvice {

  public record ErrorMessage(String error, String message) {}

  @MessageExceptionHandler
  @SendToUser("/queue/errors")
  public ErrorMessage handle(Exception e) {
    if (e instanceof BaseException) {
      return new ErrorMessage(e.getClass().getSimpleName(), e.getMessage());
    }
    log.error("Unexpected error handling a websocket message", e);
    return new ErrorMessage("InternalError", "An internal error has occurred.");
  }
}
