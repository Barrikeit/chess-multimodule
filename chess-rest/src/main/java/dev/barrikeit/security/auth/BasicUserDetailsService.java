package dev.barrikeit.security.auth;

import dev.barrikeit.exception.NotFoundException;
import dev.barrikeit.model.domain.Module;
import dev.barrikeit.model.domain.Role;
import dev.barrikeit.model.domain.User;
import dev.barrikeit.model.domain.UserSecurity;
import dev.barrikeit.model.repository.RoleRepository;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.security.data.entity.BasicUserDetails;
import dev.barrikeit.util.RandomUtil;
import dev.barrikeit.util.TimeUtil;
import dev.barrikeit.util.constants.ExceptionConstants;
import dev.barrikeit.util.enums.ErrorCode;
import dev.barrikeit.util.exceptions.CodedException;
import dev.barrikeit.util.exceptions.CodedException.FieldMessage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application {@link dev.barrikeit.security.service.BasicUserDetailsService} — loads users from the
 * application database and maps them to security {@link BasicUserDetails}. Implements the core
 * contract and overrides {@code authenticate} to add brute-force lockout; also carries the
 * application account lifecycle (registration + email verification, ban/unban).
 */
@Slf4j
@Service
public class BasicUserDetailsService extends dev.barrikeit.security.service.BasicUserDetailsService {

  /** A code that was just created. Only its hash is stored, so this is the only chance to send it. */
  public record NewCode(String email, String username, String code) {}

  private static final String DEFAULT_ROLE = "USR";
  private static final int MAX_PASSWORD_BYTES = 72; // bcrypt refuses longer ones
  private static final int MAX_CODE_ATTEMPTS = 5;
  private static final Duration CODE_LIFETIME = Duration.ofMinutes(15);
  private static final Duration CODE_INTERVAL = Duration.ofMinutes(1);

  private final UserRepository repository;
  private final RoleRepository roleRepository;

  public BasicUserDetailsService(
      UserRepository repository,
      RoleRepository roleRepository) {
    super(PasswordEncoderFactories.createDelegatingPasswordEncoder());
    this.repository = repository;
    this.roleRepository = roleRepository;
  }

  @Override
  protected BasicUserDetails loadDetails(String username) {
    return toDetails(findByUsername(username));
  }

  @Override
  protected BasicUserDetails loadDetailsByCode(UUID userId) {
    return toDetails(
        repository
            .findById(userId)
            .orElseThrow(() -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, userId)));
  }

  /** Adds brute-force lockout on top of the standard credential check. */
  @Override
  @Transactional(noRollbackFor = CodedException.class)
  public BasicUserDetails authenticate(String username, String rawPassword) {
    User user =
        repository
            .findWithLockByUsernameEqualsIgnoreCase(username)
            .orElseThrow(() -> new CodedException(ErrorCode.BAD_CREDENTIALS));
    UserSecurity security = user.getSecurity();
    if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
      checkAttempts(user);
      throw new CodedException(ErrorCode.BAD_CREDENTIALS);
    }
    if (!security.isEnabled() && !security.isEmailVerified() && !security.isBanned()) {
      throw new CodedException(ErrorCode.ACCOUNT_NOT_VERIFIED);
    }
    if (!security.isEnabled() || security.isBanned()) {
      throw new CodedException(ErrorCode.ACCOUNT_LOCKED);
    }
    updateLoginDateAndResetAttempts(user);
    return toDetails(user);
  }

  private BasicUserDetails toDetails(User user) {
    return new BasicUserDetails(
        user.getId(),
        user.getUsername(),
        user.getPassword(),
        user.getSecurity().isEnabled(),
        user.getSecurity().isBanned(),
        getRoles(user),
        getAuthorities(user));
  }

  public User findByUsername(final String username) throws NotFoundException {
    return repository
        .findByUsernameEqualsIgnoreCase(username)
        .orElseThrow(
            () -> {
              log.info("Usuario {} no encontrado", username);
              return new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, username);
            });
  }

  /** Creates an account that cannot log in until its email is verified. Returns the code to send. */
  @Transactional
  public String register(final RegisterRequest request) {
    if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
      throw new CodedException(
          List.of(new FieldMessage("password", "Password is too long: 72 characters at most, fewer with accents or symbols like €.")));
    }
    checkAvailable(request);
    User user = new User();
    user.setUsername(request.username());
    user.setEmail(request.email());
    user.setPassword(passwordEncoder.encode(request.password()));
    user.getRoles()
        .add(
            roleRepository
                .findByCode(DEFAULT_ROLE)
                .orElseThrow(
                    () -> new NotFoundException(ExceptionConstants.ERROR_NOT_FOUND, DEFAULT_ROLE)));
    UserSecurity security = new UserSecurity();
    security.setOwner(user);
    security.setRegistrationDate(TimeUtil.offsetDateTimeNow());
    user.setSecurity(security);
    String code = newCode(security);
    repository.saveAndFlush(user);
    return code;
  }

  public void checkAvailable(final RegisterRequest request) {
    if (repository.findByUsernameEqualsIgnoreCase(request.username()).isPresent()) {
      throw new CodedException(ErrorCode.USERNAME_TAKEN);
    }
    if (repository.findByEmailEqualsIgnoreCase(request.email()).isPresent()) {
      throw new CodedException(ErrorCode.EMAIL_TAKEN);
    }
  }

  /** Every failure gives the same answer, so that it tells nothing about the account. */
  @Transactional(noRollbackFor = CodedException.class)
  public void verify(final String username, final String code) {
    UserSecurity security =
        repository
            .findWithLockByUsernameEqualsIgnoreCase(username)
            .map(User::getSecurity)
            .filter(this::hasUsableCode)
            .orElseThrow(() -> new CodedException(ErrorCode.INVALID_CODE));
    if (!passwordEncoder.matches(code, security.getVerificationCodeHash())) {
      security.setVerificationAttempts(security.getVerificationAttempts() + 1);
      throw new CodedException(ErrorCode.INVALID_CODE);
    }
    security.setVerificationCodeHash(null);
    security.setVerificationSentAt(null);
    security.setVerificationAttempts(0);
    security.setEmailVerified(true);
    security.setEnabled(true);
  }

  private boolean hasUsableCode(UserSecurity security) {
    return security.getVerificationCodeHash() != null
        && security.getVerificationAttempts() < MAX_CODE_ATTEMPTS
        && security
            .getVerificationSentAt()
            .plus(CODE_LIFETIME)
            .isAfter(TimeUtil.offsetDateTimeNow());
  }

  /** Replaces the code of an account that needs one, at most once a minute. */
  @Transactional
  public Optional<NewCode> renewCode(final String username) {
    return repository
        .findWithLockByUsernameEqualsIgnoreCase(username)
        .filter(user -> needsCode(user.getSecurity()))
        .map(
            user ->
                new NewCode(user.getEmail(), user.getUsername(), newCode(user.getSecurity())));
  }

  private boolean needsCode(UserSecurity security) {
    return !security.isEnabled()
        && !security.isEmailVerified()
        && (security.getVerificationSentAt() == null
            || !security
                .getVerificationSentAt()
                .plus(CODE_INTERVAL)
                .isAfter(TimeUtil.offsetDateTimeNow()));
  }

  private String newCode(UserSecurity security) {
    String code = RandomUtil.randomNumericCode(6);
    security.setVerificationCodeHash(passwordEncoder.encode(code));
    security.setVerificationSentAt(TimeUtil.offsetDateTimeNow());
    security.setVerificationAttempts(0);
    return code;
  }

  public void checkAttempts(final User user) {
    int loginAttempts = user.getSecurity().getLoginAttempts();
    if (loginAttempts < 10) {
      loginAttempts++;
      user.getSecurity().setLoginAttempts(loginAttempts);
    } else {
      banUser(user);
    }
    repository.save(user);
  }

  public User banUser(final User user) {
    user.getSecurity().setBanned(Boolean.TRUE);
    user.getSecurity().setBanDate(TimeUtil.offsetDateTimeNow());
    return repository.save(user);
  }

  public User unbanUser(final User user) {
    user.getSecurity().setBanned(Boolean.FALSE);
    user.getSecurity().setBanDate(null);
    return repository.save(user);
  }

  public User updateLoginDateAndResetAttempts(final User user) {
    return repository.save(resetAttempts(updateLoginDate(user)));
  }

  private User resetAttempts(final User user) {
    user.getSecurity().setBanned(false);
    user.getSecurity().setBanDate(null);
    user.getSecurity().setLoginAttempts(0);
    return user;
  }

  private User updateLoginDate(final User user) {
    user.getSecurity().setLoginDate(TimeUtil.offsetDateTimeNow());
    return user;
  }

  private List<? extends GrantedAuthority> getRoles(User user) {
    List<GrantedAuthority> roles = new ArrayList<>();
    if (user.getRoles() != null) {
      for (Role role : user.getRoles().stream().toList()) {
        roles.add(new SimpleGrantedAuthority((role.getCode())));
      }
    } else {
      return Collections.emptyList();
    }
    return roles;
  }

  private List<? extends GrantedAuthority> getAuthorities(User user) {
    List<GrantedAuthority> authorities = new ArrayList<>();
    if (user.getRoles() != null) {
      for (Role role : user.getRoles().stream().toList()) {
        for (Module modulo : role.getModules().stream().toList()) {
          authorities.add(new SimpleGrantedAuthority(role.getCode() + "_" + modulo.getCode()));
        }
      }
    } else {
      return Collections.emptyList();
    }
    return authorities;
  }
}
