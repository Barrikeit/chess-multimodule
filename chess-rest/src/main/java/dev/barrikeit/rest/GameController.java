package dev.barrikeit.rest;

import dev.barrikeit.service.GameService;
import dev.barrikeit.service.dto.GameDto;
import dev.barrikeit.util.Principals;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GameController implements GameApi {

  private static final int MAX_PAGE_SIZE = 100;

  private final GameService service;

  @Override
  public Response<List<GameDto>> findMine(Principal principal, Pageable pageable) {
    Pageable page =
        PageRequest.of(
            pageable.getPageNumber(),
            Math.min(pageable.getPageSize(), MAX_PAGE_SIZE),
            Sort.by(Sort.Direction.DESC, "endedAt"));
    Page<GameDto> found = service.findFinished(Principals.userId(principal), page);
    return Response.ok(found.getContent(), PageMeta.of(found));
  }

  @Override
  public Response<GameDto> findActive(Principal principal) {
    return Response.ok(service.findLive(Principals.userId(principal)).orElse(null));
  }

  @Override
  public Response<GameDto> findById(UUID id) {
    return Response.ok(service.findById(id));
  }

  @Override
  public Response<String> pgn(UUID id) {
    return Response.ok(service.pgnOf(id));
  }
}
