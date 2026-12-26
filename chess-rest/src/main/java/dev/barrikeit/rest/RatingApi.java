package dev.barrikeit.rest;

import dev.barrikeit.service.dto.RatingDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "Ratings", description = "Elo ratings per time-control category")
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/ratings")
public interface RatingApi {

  @Operation(summary = "My ratings", description = "Only categories I have played in; others start at 1500")
  @GetMapping("/me")
  Response<List<RatingDto>> mine(Principal principal);

  @Operation(summary = "A player's ratings")
  @GetMapping("/{username}")
  Response<List<RatingDto>> of(@PathVariable("username") String username);
}
