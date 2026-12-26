package dev.barrikeit.rest;

import dev.barrikeit.service.RatingService;
import dev.barrikeit.service.dto.RatingDto;
import dev.barrikeit.util.Principals;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RatingController implements RatingApi {

  private final RatingService service;

  @Override
  public Response<List<RatingDto>> mine(Principal principal) {
    return Response.ok(service.ratingsOf(Principals.userId(principal)));
  }

  @Override
  public Response<List<RatingDto>> of(String username) {
    return Response.ok(service.ratingsOf(username));
  }
}
