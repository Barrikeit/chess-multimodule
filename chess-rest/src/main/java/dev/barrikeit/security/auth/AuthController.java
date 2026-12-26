package dev.barrikeit.security.auth;

import dev.barrikeit.rest.Response;
import dev.barrikeit.security.rest.dto.JwtDto;
import dev.barrikeit.security.util.JwtConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/auth")
public class AuthController implements AuthApi {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  @Override
  public Response<Void> register(@RequestBody @Valid RegisterRequest request) {
    authService.register(request);
    return Response.noContent();
  }

  @PostMapping("/verify")
  @Override
  public Response<Void> verify(@RequestBody @Valid VerifyRequest request) {
    authService.verify(request);
    return Response.noContent();
  }

  @PostMapping("/verify/resend")
  @Override
  public Response<Void> resendCode(@RequestBody @Valid ResendCodeRequest request) {
    authService.resendCode(request.username());
    return Response.noContent();
  }

  @PostMapping("/login")
  @Override
  public Response<JwtDto> login(@RequestBody @Valid LoginRequest request) {
    return Response.ok(authService.login(request));
  }

  @PostMapping("/refresh")
  @Override
  public Response<JwtDto> refresh(
      @RequestHeader(name = JwtConstants.JWT_REFRESH, required = false) String refreshToken) {
    return Response.ok(authService.refresh(refreshToken));
  }

  @PostMapping("/logout")
  @Override
  public Response<Void> logout(
      HttpServletRequest request,
      @RequestHeader(name = JwtConstants.JWT_REFRESH, required = false) String refreshToken) {
    authService.logout(refreshToken);
    authService.logout(extractToken(request));
    return Response.noContent("Logout finalizado con éxito");
  }

  @PostMapping("/check")
  @Override
  public Response<JwtDto> checkSession(HttpServletRequest request) {
    try {
      String accessToken = extractToken(request);
      return Response.ok(authService.checkSession(accessToken));
    } catch (Exception e) {
      return Response.error(HttpStatus.UNAUTHORIZED, "No autorizado");
    }
  }

  /** Null if there is no bearer token. */
  private String extractToken(HttpServletRequest request) {
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
      return null;
    }
    return header.substring(7);
  }
}
