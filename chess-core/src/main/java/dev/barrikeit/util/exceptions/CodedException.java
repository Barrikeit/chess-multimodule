package dev.barrikeit.util.exceptions;

import dev.barrikeit.util.enums.ErrorCode;
import java.io.Serial;
import java.net.URI;
import java.util.List;
import lombok.Getter;

/** An error with a {@code code} property, so that the app can tell it apart from others. */
@Getter
public class CodedException extends GenericException {
  @Serial private static final long serialVersionUID = 1L;

  public record FieldMessage(String field, String message) {}

  private final ErrorCode code;

  public CodedException(ErrorCode code) {
    super(code.getStatus(), type(code), code.getTitle(), null);
    this.code = code;
    getBody().setProperty("code", code.name());
  }

  /** Invalid fields. The messages must not repeat the rejected value. */
  public CodedException(List<FieldMessage> errors) {
    this(ErrorCode.VALIDATION);
    getBody().setProperty("errors", errors);
  }

  private static URI type(ErrorCode code) {
    return URI.create("urn:error:" + code.name().toLowerCase().replace('_', '-'));
  }
}
