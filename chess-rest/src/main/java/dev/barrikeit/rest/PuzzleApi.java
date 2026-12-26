package dev.barrikeit.rest;

import dev.barrikeit.service.dto.PuzzleCheckRequest;
import dev.barrikeit.service.dto.PuzzleCheckResult;
import dev.barrikeit.service.dto.PuzzleCreateRequest;
import dev.barrikeit.service.dto.PuzzleDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "Puzzles", description = "Puzzles stored on the server; the solution never leaves it")
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/puzzles")
public interface PuzzleApi {

  @Operation(summary = "Puzzles with my progress", description = "Paged: page, size. Easiest first unless sorted")
  @GetMapping
  Response<List<PuzzleDto>> list(Principal principal, Pageable pageable);

  @Operation(summary = "One puzzle with my progress")
  @GetMapping("/{id}")
  Response<PuzzleDto> find(Principal principal, @PathVariable("id") Long id);

  @Operation(
      summary = "Check my moves so far",
      description = "CORRECT (reply = the opponent's answer), WRONG, or SOLVED. WRONG and SOLVED count as an attempt")
  @PostMapping("/{id}/check")
  Response<PuzzleCheckResult> check(
      Principal principal, @PathVariable("id") Long id, @Valid @RequestBody PuzzleCheckRequest request);

  @Operation(summary = "Add a puzzle (admin)", description = "The setup move and solution are replayed first, so illegal lines are refused")
  @PostMapping
  Response<PuzzleDto> create(Authentication authentication, @Valid @RequestBody PuzzleCreateRequest request);
}
