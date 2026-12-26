package dev.barrikeit.security.auth;

import dev.barrikeit.security.rest.dto.JwtDto;
import dev.barrikeit.security.service.UserSessionService;
import dev.barrikeit.security.util.JwtUtil;
import dev.barrikeit.service.EmailService;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.web.authentication.session.SessionAuthenticationException;
import org.springframework.stereotype.Service;

/**
 * Application authentication service: accounts are handled by {@link BasicUserDetailsService} and
 * sessions by {@link SessionService}.
 *
 * <p>It does not extend core's {@code AuthService}, whose refresh and logout need an access token
 * that is still valid and whose session limit counts expired sessions. Bean name {@code
 * authService} suppresses that one via {@code @ConditionalOnMissingBean(name="authService")}.
 *
 * <p>Emails are sent here, after the transaction that stored the code has ended.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

  private final BasicUserDetailsService userDetailsService;
  private final SessionService sessions;
  private final UserSessionService sessionService;
  private final JwtUtil jwtUtil;
  private final Optional<EmailService> emailService;

  public void register(RegisterRequest request) {
    String code;
    try {
      code = userDetailsService.register(request);
    } catch (DataIntegrityViolationException e) {
      // Someone else registered the same name or email at the same moment
      userDetailsService.checkAvailable(request);
      throw e;
    }
    emailService.ifPresent(
        es -> es.sendVerificationCode(request.email(), request.username(), code));
  }

  public void verify(VerifyRequest request) {
    userDetailsService.verify(request.username(), request.code());
  }

  public void resendCode(String username) {
    userDetailsService
        .renewCode(username)
        .ifPresent(
            c ->
                emailService.ifPresent(
                    es -> es.sendVerificationCode(c.email(), c.username(), c.code())));
  }

  public JwtDto login(LoginRequest request) {
    return sessions.open(userDetailsService.authenticate(request.username(), request.password()));
  }

  public JwtDto refresh(String refreshToken) {
    return sessions.renew(refreshToken);
  }

  public void logout(String token) {
    sessions.close(token);
  }

  /** Validates that an access token's session is still active (not revoked). */
  public JwtDto checkSession(String accessToken) {
    UUID userId = jwtUtil.extractUserId(accessToken);
    String jti = jwtUtil.extractJti(accessToken);
    if (!sessionService.validateToken(userId, jti)) {
      throw new SessionAuthenticationException("Sesión no válida");
    }
    return JwtDto.builder()
        .token(accessToken)
        .expireAt(jwtUtil.extractExpirationDate(accessToken))
        .build();
  }
}
