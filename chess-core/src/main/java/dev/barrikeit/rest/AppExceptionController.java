package dev.barrikeit.rest;

import dev.barrikeit.exception.ForbiddenException;
import dev.barrikeit.exception.UnauthorizedException;
import dev.barrikeit.util.enums.ErrorCode;
import dev.barrikeit.util.exceptions.CodedException;
import dev.barrikeit.util.exceptions.CodedException.FieldMessage;
import dev.barrikeit.web.filter.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.net.URI;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Application-specific exception handling that takes precedence over the core {@link
 * dev.barrikeit.rest.ExceptionController}.
 *
 * <p>It inherits core's catch-all handler, so with the highest precedence it receives <b>every</b>
 * exception: anything that needs its own status, Spring Security's exceptions included, must be
 * handled here or it becomes a 500.
 *
 * <p>Exception messages of invalid requests are never logged, because they contain what the user
 * typed.
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class AppExceptionController extends ExceptionController {

  /** {@link CodedException} and the rest of the {@code GenericException} family. */
  @ExceptionHandler(ErrorResponseException.class)
  public ProblemDetail handleErrorResponse(ErrorResponseException ex, HttpServletRequest req) {
    log.debug("ErrorResponseException: {}", ex.getMessage());
    ProblemDetail problem = ex.getBody();
    problem.setInstance(URI.create(req.getRequestURI()));
    problem.setProperty("correlationId", MDC.get(CorrelationIdFilter.MDC_KEY));
    return problem;
  }

  @Override
  public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
    return validation(
        ex.getBindingResult().getAllErrors().stream()
            .map(e -> fieldMessage(e.getObjectName(), e))
            .toList(),
        req);
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ProblemDetail handleParameterValidation(
      HandlerMethodValidationException ex, HttpServletRequest req) {
    return validation(
        ex.getParameterValidationResults().stream()
            .flatMap(
                r ->
                    r.getResolvableErrors().stream()
                        .map(e -> fieldMessage(parameterName(r.getMethodParameter()), e)))
            .toList(),
        req);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ProblemDetail handleConstraintViolation(
      ConstraintViolationException ex, HttpServletRequest req) {
    return validation(
        ex.getConstraintViolations().stream()
            .map(v -> new FieldMessage(lastNode(v), v.getMessage()))
            .toList(),
        req);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ProblemDetail handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
    return validation(List.of(new FieldMessage("body", "The request could not be read.")), req);
  }

  /** No token, or one that is expired or revoked. */
  @ExceptionHandler(AuthenticationException.class)
  public ProblemDetail handleAuthentication(AuthenticationException ex, HttpServletRequest req) {
    return handleErrorResponse(new CodedException(ErrorCode.SESSION_EXPIRED), req);
  }

  @Override
  public ProblemDetail handleUnauthorized(UnauthorizedException ex, HttpServletRequest req) {
    return handleErrorResponse(new CodedException(ErrorCode.SESSION_EXPIRED), req);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ProblemDetail handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {
    return handleErrorResponse(new CodedException(ErrorCode.FORBIDDEN), req);
  }

  @Override
  public ProblemDetail handleForbidden(ForbiddenException ex, HttpServletRequest req) {
    ProblemDetail problem = handleErrorResponse(new CodedException(ErrorCode.FORBIDDEN), req);
    problem.setTitle(ex.getFormattedMessage());
    return problem;
  }

  /** No route or file at this address. */
  @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
  public ProblemDetail handleUnknownPath(Exception ex, HttpServletRequest req) {
    ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
    problem.setType(URI.create("urn:error:not-found"));
    problem.setTitle("This address does not exist.");
    problem.setInstance(URI.create(req.getRequestURI()));
    problem.setProperty("correlationId", MDC.get(CorrelationIdFilter.MDC_KEY));
    return problem;
  }

  @Override
  public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest req) {
    ProblemDetail problem = super.handleUnexpected(ex, req);
    problem.setTitle("Something went wrong. Please try again later.");
    return problem;
  }

  private ProblemDetail validation(List<FieldMessage> errors, HttpServletRequest req) {
    return handleErrorResponse(new CodedException(errors), req);
  }

  private static FieldMessage fieldMessage(String name, MessageSourceResolvable error) {
    String field = error instanceof FieldError fe ? fe.getField() : name;
    return new FieldMessage(field, error.getDefaultMessage());
  }

  private static String parameterName(MethodParameter parameter) {
    RequestParam named = parameter.getParameterAnnotation(RequestParam.class);
    return named != null ? named.name() : parameter.getParameterName();
  }

  private static String lastNode(ConstraintViolation<?> violation) {
    String field = "";
    for (Path.Node node : violation.getPropertyPath()) {
      field = node.getName();
    }
    return field;
  }
}
