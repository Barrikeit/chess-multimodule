package dev.barrikeit.rest;

import dev.barrikeit.service.ChallengeService;
import dev.barrikeit.service.dto.ChallengeCreateRequest;
import dev.barrikeit.service.dto.ChallengeDto;
import dev.barrikeit.util.enums.RatingCategory;
import dev.barrikeit.util.Principals;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ChallengeController implements ChallengeApi {

  private final ChallengeService service;

  @Override
  public Response<List<ChallengeDto>> findOpen(RatingCategory category) {
    return Response.ok(service.findOpen(category));
  }

  @Override
  public Response<List<ChallengeDto>> findMine(Principal principal) {
    return Response.ok(service.findMine(Principals.userId(principal)));
  }

  @Override
  public Response<ChallengeDto> create(Principal principal, ChallengeCreateRequest request) {
    return Response.created(service.create(Principals.userId(principal), request));
  }

  @Override
  public Response<Void> cancel(Principal principal, UUID id) {
    service.cancel(Principals.userId(principal), id);
    return Response.noContent();
  }
}
