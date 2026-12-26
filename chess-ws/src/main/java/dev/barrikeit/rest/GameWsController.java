package dev.barrikeit.rest;

import dev.barrikeit.game.GameEvent;
import dev.barrikeit.game.LiveGameService;
import dev.barrikeit.game.WsUsers;
import dev.barrikeit.service.dto.ChallengeDto;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

/**
 * Everything a player does in a game, under {@code /app/games/{id}/...}. Results are pushed to
 * {@code /topic/games/{id}}; the caller's own answers and errors go to {@code /user/queue/...}.
 */
@Controller
@RequiredArgsConstructor
public class GameWsController {

  public record MoveRequest(String from, String to, String promotion) {}

  private final LiveGameService games;
  private final WsUsers users;

  @MessageMapping("/challenges/{id}/accept")
  public void accept(@DestinationVariable("id") UUID id, Principal principal) {
    games.accept(id, users.idOf(principal)); // both players get GAME_STARTED on /user/queue/games
  }

  @MessageMapping("/games/{id}/move")
  public void move(@DestinationVariable("id") UUID id, @Payload MoveRequest move, Principal principal) {
    games.move(id, users.idOf(principal), move.from(), move.to(), move.promotion());
  }

  @MessageMapping("/games/{id}/resign")
  public void resign(@DestinationVariable("id") UUID id, Principal principal) {
    games.resign(id, users.idOf(principal));
  }

  @MessageMapping("/games/{id}/draw/offer")
  public void offerDraw(@DestinationVariable("id") UUID id, Principal principal) {
    games.offerDraw(id, users.idOf(principal));
  }

  @MessageMapping("/games/{id}/draw/accept")
  public void acceptDraw(@DestinationVariable("id") UUID id, Principal principal) {
    games.acceptDraw(id, users.idOf(principal));
  }

  @MessageMapping("/games/{id}/draw/decline")
  public void declineDraw(@DestinationVariable("id") UUID id, Principal principal) {
    games.declineDraw(id, users.idOf(principal));
  }

  @MessageMapping("/games/{id}/state")
  @SendToUser("/queue/games")
  public GameEvent state(@DestinationVariable("id") UUID id, Principal principal) {
    return games.state(id, users.idOf(principal));
  }

  /** The opponent gets a CHALLENGE on {@code /user/queue/challenges}; the caller gets the challenge back. */
  @MessageMapping("/games/{id}/rematch")
  @SendToUser("/queue/challenges")
  public ChallengeDto rematch(@DestinationVariable("id") UUID id, Principal principal) {
    return games.rematch(id, users.idOf(principal));
  }
}
