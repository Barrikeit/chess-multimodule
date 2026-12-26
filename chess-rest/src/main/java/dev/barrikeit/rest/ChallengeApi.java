package dev.barrikeit.rest;

import dev.barrikeit.service.dto.ChallengeCreateRequest;
import dev.barrikeit.service.dto.ChallengeDto;
import dev.barrikeit.util.enums.RatingCategory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Challenges", description = "Open seeks, direct challenges and rematch offers. Accepting one is done over the websocket.")
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/challenges")
public interface ChallengeApi {

  @Operation(summary = "Open seeks anyone can accept", description = "Newest first; optionally one rating category")
  @GetMapping
  Response<List<ChallengeDto>> findOpen(@RequestParam(value = "category", required = false) RatingCategory category);

  @Operation(summary = "My open challenges, and direct challenges sent to me")
  @GetMapping("/mine")
  Response<List<ChallengeDto>> findMine(Principal principal);

  @Operation(summary = "Post a seek, or challenge a player directly when opponent is set")
  @PostMapping
  Response<ChallengeDto> create(Principal principal, @Valid @RequestBody ChallengeCreateRequest request);

  @Operation(summary = "Cancel one of my open challenges")
  @DeleteMapping("/{id}")
  Response<Void> cancel(Principal principal, @PathVariable("id") UUID id);
}
