package dev.barrikeit.rest;

import dev.barrikeit.service.UserFilterService;
import dev.barrikeit.service.dto.UserDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Does not extend core's {@code FilterBaseController}: that one is compiled without parameter names
 * and does not name {@code search}, so every request ends in a 500.
 */
@RestController
@RequiredArgsConstructor
public class UserFilterController implements UserFilterApi {

  private final UserFilterService service;

  @Override
  public Response<Page<UserDto>> findAllFiltered(Pageable page, String search) {
    Page<UserDto> found = service.search(page, search);
    return Response.ok(found, PageMeta.of(found));
  }
}
