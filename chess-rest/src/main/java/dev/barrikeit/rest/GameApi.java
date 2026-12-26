package dev.barrikeit.rest;

import dev.barrikeit.service.dto.GameDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "Games", description = "Online games between registered players. Moves are played over the websocket.")
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/games")
public interface GameApi {

  @Operation(summary = "My finished games, newest first", description = "Paged: page, size. meta has the totals")
  @GetMapping("/mine")
  Response<List<GameDto>> findMine(Principal principal, Pageable pageable);

  @Operation(summary = "The game I am playing right now, to resume it", description = "content is null when there is none")
  @GetMapping("/active")
  Response<GameDto> findActive(Principal principal);

  @Operation(summary = "A game, without its moves")
  @GetMapping("/{id}")
  Response<GameDto> findById(@PathVariable("id") UUID id);

  @Operation(summary = "The PGN of a finished game")
  @GetMapping("/{id}/pgn")
  Response<String> pgn(@PathVariable("id") UUID id);
}
