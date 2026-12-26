package dev.barrikeit.rest;

import java.util.Map;
import org.springframework.data.domain.Page;

/** The {@code meta} block of a paged {@code Response}. */
final class PageMeta {

  private PageMeta() {}

  static Map<String, Object> of(Page<?> page) {
    return Map.of(
        "page", page.getNumber(),
        "size", page.getSize(),
        "totalElements", page.getTotalElements(),
        "totalPages", page.getTotalPages());
  }
}
