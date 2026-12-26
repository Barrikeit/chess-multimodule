package dev.barrikeit.rest;

import dev.barrikeit.exception.ForbiddenException;
import dev.barrikeit.service.PuzzleService;
import dev.barrikeit.service.dto.PuzzleCheckRequest;
import dev.barrikeit.service.dto.PuzzleCheckResult;
import dev.barrikeit.service.dto.PuzzleCreateRequest;
import dev.barrikeit.service.dto.PuzzleDto;
import dev.barrikeit.util.Principals;
import dev.barrikeit.util.constants.ExceptionConstants;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PuzzleController implements PuzzleApi {

  private static final int MAX_PAGE_SIZE = 100;
  private static final String ADMIN = "ADM"; // role code of the administrators

  private final PuzzleService service;

  @Override
  public Response<List<PuzzleDto>> list(Principal principal, Pageable pageable) {
    Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : Sort.by("rating", "id");
    Pageable page = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), sort);
    Page<PuzzleDto> found = service.list(Principals.userId(principal), page);
    return Response.ok(found.getContent(), PageMeta.of(found));
  }

  @Override
  public Response<PuzzleDto> find(Principal principal, Long id) {
    return Response.ok(service.find(Principals.userId(principal), id));
  }

  @Override
  public Response<PuzzleCheckResult> check(Principal principal, Long id, PuzzleCheckRequest request) {
    return Response.ok(service.check(Principals.userId(principal), id, request.moves()));
  }

  @Override
  public Response<PuzzleDto> create(Authentication authentication, PuzzleCreateRequest request) {
    if (authentication.getAuthorities().stream().noneMatch(a -> ADMIN.equals(a.getAuthority()))) {
      throw new ForbiddenException(ExceptionConstants.ERROR_ADMIN_ONLY);
    }
    return Response.created(service.create(request));
  }
}
