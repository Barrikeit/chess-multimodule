package dev.barrikeit.security.auth;

import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.security.config.SecurityProperties;
import dev.barrikeit.security.data.entity.BasicUserDetails;
import dev.barrikeit.security.data.entity.UserSession;
import dev.barrikeit.security.data.repository.UserSessionRepository;
import dev.barrikeit.security.rest.dto.JwtDto;
import dev.barrikeit.security.service.UserSessionService;
import dev.barrikeit.security.util.JwtConstants;
import dev.barrikeit.security.util.JwtUtil;
import dev.barrikeit.security.util.TokenType;
import dev.barrikeit.util.TimeUtil;
import dev.barrikeit.util.enums.ErrorCode;
import dev.barrikeit.util.exceptions.CodedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opens, renews and closes sessions. A session is a pair of rows, ACCESS and REFRESH, and lives as
 * long as its REFRESH row: the ACCESS row expires long before.
 *
 * <p>Every method locks the user first, so the limit holds and a refresh token works only once even
 * when requests arrive together.
 */
@Service
@RequiredArgsConstructor
public class SessionService {

  private final SecurityProperties securityProperties;
  private final BasicUserDetailsService userDetailsService;
  private final UserSessionService userSessionService;
  private final UserSessionRepository sessions;
  private final UserRepository users;
  private final JwtUtil jwtUtil;

  /** Starts a session, ending the oldest ones if there would be too many. */
  @Transactional
  public JwtDto open(BasicUserDetails user) {
    users.lockAllById(Set.of(user.getId()));
    makeRoom(user.getId());
    return issue(user);
  }

  /** Exchanges a refresh token for a new pair. The old pair stops working. */
  @Transactional
  public JwtDto renew(String refreshToken) {
    Claims claims;
    try {
      claims = jwtUtil.parseToken(refreshToken);
    } catch (JwtException | IllegalArgumentException e) {
      throw new CodedException(ErrorCode.SESSION_EXPIRED);
    }
    if (!Boolean.TRUE.equals(claims.get(JwtConstants.REFRESHABLE, Boolean.class))) {
      throw new CodedException(ErrorCode.SESSION_EXPIRED);
    }
    UUID userId = userId(claims);
    users.lockAllById(Set.of(userId));
    UserSession session =
        sessions
            .findByUserIdAndJti(userId, claims.getId())
            .orElseThrow(() -> new CodedException(ErrorCode.SESSION_EXPIRED));
    BasicUserDetails user = userDetailsService.loadUserByCode(userId);
    if (!user.isEnabled() || user.isBanned()) {
      throw new CodedException(ErrorCode.SESSION_EXPIRED);
    }
    delete(session);
    return issue(user);
  }

  /** Ends the session of either of its tokens, expired or not. Does nothing if there is none. */
  @Transactional
  public void close(String token) {
    Claims claims;
    try {
      claims = jwtUtil.parseToken(token);
    } catch (ExpiredJwtException e) {
      claims = e.getClaims(); // the signature was already checked
    } catch (JwtException | IllegalArgumentException e) {
      return;
    }
    users.lockAllById(Set.of(userId(claims)));
    sessions.findByUserIdAndJti(userId(claims), claims.getId()).ifPresent(this::delete);
  }

  private static UUID userId(Claims claims) {
    return UUID.fromString(claims.get(JwtConstants.USER, String.class));
  }

  private void delete(UserSession session) {
    sessions.deleteByUserIdAndJti(session.getUserId(), session.getJti());
    sessions.deleteByUserIdAndJti(session.getUserId(), session.getJtiPair());
  }

  /** Keeps the newest live sessions and leaves room for one more. Everything else is deleted. */
  private void makeRoom(UUID userId) {
    OffsetDateTime now = TimeUtil.offsetDateTimeNow();
    List<UserSession> rows = sessions.findAllByUserId(userId);
    Set<String> kept =
        rows.stream()
            .filter(row -> TokenType.REFRESH.name().equals(row.getTokenType()))
            .filter(row -> row.getExpiresAt().isAfter(now))
            .sorted(Comparator.comparing(UserSession::getIssuedAt).reversed())
            .limit(securityProperties.getMaxConcurrentSessions() - 1L)
            .flatMap(row -> Stream.of(row.getJti(), row.getJtiPair()))
            .collect(Collectors.toSet());
    sessions.deleteAll(rows.stream().filter(row -> !kept.contains(row.getJti())).toList());
  }

  private JwtDto issue(BasicUserDetails user) {
    String accessJti = UUID.randomUUID().toString();
    String refreshJti = UUID.randomUUID().toString();
    String accessToken = jwtUtil.generateAccessToken(user, accessJti);
    String refreshToken = jwtUtil.generateRefreshToken(user, refreshJti);
    Date accessExpiry = jwtUtil.extractExpirationDate(accessToken);
    Date refreshExpiry = jwtUtil.extractExpirationDate(refreshToken);
    save(user.getId(), accessJti, refreshJti, accessExpiry, TokenType.ACCESS);
    save(user.getId(), refreshJti, accessJti, refreshExpiry, TokenType.REFRESH);
    return JwtDto.builder()
        .token(accessToken)
        .refreshToken(refreshToken)
        .expireAt(accessExpiry)
        .expireRefreshAt(refreshExpiry)
        .build();
  }

  private void save(UUID userId, String jti, String jtiPair, Date expiry, TokenType type) {
    userSessionService.createSession(
        userId,
        jti,
        jtiPair,
        TimeUtil.offsetDateTimeNow(),
        TimeUtil.toOffsetDateTime(expiry),
        type.name());
  }
}
