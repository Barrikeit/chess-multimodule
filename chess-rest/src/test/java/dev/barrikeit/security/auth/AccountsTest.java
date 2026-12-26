package dev.barrikeit.security.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.barrikeit.config.ApplicationProperties;
import dev.barrikeit.config.WebMvcConfiguration;
import dev.barrikeit.model.domain.Role;
import dev.barrikeit.model.domain.User;
import dev.barrikeit.model.domain.UserSecurity;
import dev.barrikeit.model.repository.RoleRepository;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.rest.AppExceptionController;
import dev.barrikeit.rest.ExceptionController;
import dev.barrikeit.rest.UserCrudController;
import dev.barrikeit.security.config.SecurityConfiguration;
import dev.barrikeit.security.config.SecurityProperties;
import dev.barrikeit.security.data.entity.BasicUserDetails;
import dev.barrikeit.security.data.entity.UserSession;
import dev.barrikeit.security.data.repository.UserSessionRepository;
import dev.barrikeit.security.rest.SecurityExceptionController;
import dev.barrikeit.security.service.UserSessionService;
import dev.barrikeit.security.util.JwtUtil;
import dev.barrikeit.service.EmailService;
import dev.barrikeit.service.UserCrudService;
import dev.barrikeit.service.mapper.DirectionMapperImpl;
import dev.barrikeit.service.mapper.LocationMapperImpl;
import dev.barrikeit.service.mapper.ModuleMapperImpl;
import dev.barrikeit.service.mapper.RoleMapperImpl;
import dev.barrikeit.service.mapper.UserMapperImpl;
import dev.barrikeit.service.mapper.UserSecurityMapperImpl;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Accounts and sessions over HTTP, with the real security chain and settings. The repositories are
 * in memory, so what depends on row locks and unique indexes is not covered here.
 */
@SpringBootTest(
    classes = AccountsTest.App.class,
    properties = {"spring.main.banner-mode=off", "security.rate-limit.capacity=100000"})
class AccountsTest {

  @EnableConfigurationProperties({
    SecurityProperties.class,
    ApplicationProperties.ServerProperties.class
  })
  @Import({
    WebMvcConfiguration.class,
    SecurityConfiguration.class,
    AuthController.class,
    UserCrudController.class,
    AppExceptionController.class,
    ExceptionController.class,
    SecurityExceptionController.class,
    AuthService.class,
    BasicUserDetailsService.class,
    SessionService.class,
    UserSessionService.class,
    JwtUtil.class,
    UserCrudService.class,
    UserMapperImpl.class,
    UserSecurityMapperImpl.class,
    RoleMapperImpl.class,
    ModuleMapperImpl.class,
    DirectionMapperImpl.class,
    LocationMapperImpl.class
  })
  static class App {}

  private static final String PASSWORD = "Secret!pw#9X"; // '!' was refused by the login of core
  private static final String EMAIL = "alice@example.test";

  @MockitoBean UserRepository users;
  @MockitoBean RoleRepository roles;
  @MockitoBean UserSessionRepository sessions;
  @MockitoBean EmailService emails;

  @Autowired WebApplicationContext context;
  @Autowired SecurityProperties properties;

  private final ObjectMapper json = new ObjectMapper();
  private final Map<UUID, User> storedUsers = new LinkedHashMap<>();
  private final List<UserSession> storedSessions = new ArrayList<>();
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    when(roles.findByCode("USR")).thenReturn(Optional.of(role("USR")));

    when(users.saveAndFlush(any())).thenAnswer(i -> store(i.getArgument(0)));
    when(users.save(any())).thenAnswer(i -> i.getArgument(0));
    when(users.findById(any()))
        .thenAnswer(i -> Optional.ofNullable(storedUsers.get(i.<UUID>getArgument(0))));
    when(users.findByUsernameEqualsIgnoreCase(anyString()))
        .thenAnswer(i -> findUser(u -> u.getUsername().equalsIgnoreCase(i.getArgument(0))));
    when(users.findWithLockByUsernameEqualsIgnoreCase(anyString()))
        .thenAnswer(i -> findUser(u -> u.getUsername().equalsIgnoreCase(i.getArgument(0))));
    when(users.findByEmailEqualsIgnoreCase(anyString()))
        .thenAnswer(i -> findUser(u -> u.getEmail().equalsIgnoreCase(i.getArgument(0))));
    when(users.lockAllById(anyCollection())).thenReturn(List.of());

    when(sessions.save(any()))
        .thenAnswer(
            i -> {
              storedSessions.add(i.getArgument(0));
              return i.getArgument(0);
            });
    when(sessions.findAllByUserId(any()))
        .thenAnswer(
            i ->
                storedSessions.stream()
                    .filter(s -> s.getUserId().equals(i.getArgument(0)))
                    .toList());
    when(sessions.findByUserIdAndJti(any(), any()))
        .thenAnswer(i -> findSession(i.getArgument(0), i.getArgument(1)));
    when(sessions.existsByUserIdAndJti(any(), any()))
        .thenAnswer(i -> findSession(i.getArgument(0), i.getArgument(1)).isPresent());
    doAnswer(i -> findSession(i.getArgument(0), i.getArgument(1)).map(storedSessions::remove))
        .when(sessions)
        .deleteByUserIdAndJti(any(), any());
    doAnswer(i -> storedSessions.removeAll(i.<Collection<UserSession>>getArgument(0)))
        .when(sessions)
        .deleteAll(anyIterable());
  }

  // Registration

  @Test
  void aNewUserRegistersVerifiesAndLogsIn() throws Exception {
    send("/auth/register", registration("Alice", EMAIL, PASSWORD))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").doesNotExist())
        .andExpect(content().string(not(containsString(lastCode()))));
    assertEquals("USR", user("Alice").getRoles().iterator().next().getCode());
    assertNotEquals(lastCode(), user("Alice").getSecurity().getVerificationCodeHash());

    expectError(login("alice", PASSWORD), 403, "ACCOUNT_NOT_VERIFIED");
    verifyCode("ALICE", lastCode())
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").doesNotExist());
    login("alice", PASSWORD)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.token").isNotEmpty())
        .andExpect(jsonPath("$.content.refreshToken").isNotEmpty())
        .andExpect(jsonPath("$.content.expireAt").isNotEmpty())
        .andExpect(jsonPath("$.content.expireRefreshAt").isNotEmpty());
  }

  @Test
  void takenNamesAndEmailsAreConflictsWhateverTheCase() throws Exception {
    register("Alice", EMAIL);
    expectError(
        send("/auth/register", registration("aLICE", "b@example.test", PASSWORD)),
        409,
        "USERNAME_TAKEN");
    expectError(
        send("/auth/register", registration("Bob", EMAIL.toUpperCase(), PASSWORD)),
        409,
        "EMAIL_TAKEN");
  }

  @Test
  void losingARaceForAnEmailIsAConflict() throws Exception {
    doAnswer(
            i -> {
              store(account("Winner", EMAIL));
              throw new DataIntegrityViolationException("duplicate key");
            })
        .when(users)
        .saveAndFlush(any());
    expectError(send("/auth/register", registration("Loser", EMAIL, PASSWORD)), 409, "EMAIL_TAKEN");
    verify(emails, never()).sendVerificationCode(any(), any(), any());
  }

  @Test
  void invalidFieldsAreListedWithoutTheirValues() throws Exception {
    expectError(send("/auth/register", registration("a b", "nope", "TypedByUser")), 400, "VALIDATION")
        .andExpect(jsonPath("$.errors[*].field", hasItems("username", "email", "password")))
        .andExpect(
            jsonPath(
                "$.errors[*].message", // shown alone by the app, so each names its field
                hasItems(
                    startsWith("Username "), startsWith("Email "), startsWith("Password "))))
        .andExpect(jsonPath("$.errors[0].rejected").doesNotExist())
        .andExpect(content().string(not(containsString("TypedByUser"))));
  }

  @Test
  void aPasswordBcryptCannotHashIsAnInvalidField() throws Exception {
    String tooLong = "Aa1#" + "x".repeat(69);
    expectError(send("/auth/register", registration("Alice", EMAIL, tooLong)), 400, "VALIDATION")
        .andExpect(jsonPath("$.errors[0].field").value("password"));
  }

  @Test
  void aBodyThatIsNotJsonIsAnInvalidRequest() throws Exception {
    expectError(
            mvc.perform(
                request(post("/api/v1/auth/login"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"password\": \"TypedByUser")),
            400,
            "VALIDATION")
        .andExpect(content().string(not(containsString("TypedByUser"))));
  }

  // Codes

  @Test
  void aNewCodeReplacesTheOldOne() throws Exception {
    register("Alice", EMAIL);
    String old = lastCode();
    minutesPass("Alice", 1);
    resend("alice");
    verify(emails, times(2)).sendVerificationCode(eq(EMAIL), eq("Alice"), any());
    if (!old.equals(lastCode())) {
      expectError(verifyCode("Alice", old), 400, "INVALID_CODE");
    }
    verifyCode("Alice", lastCode()).andExpect(status().isOk());
  }

  @Test
  void resendingAnswersTheSameButSendsOnlyWhenNeeded() throws Exception {
    register("Alice", EMAIL);
    resend("Alice"); // less than a minute later
    resend("nobody");
    verifyCode("Alice", lastCode()).andExpect(status().isOk());
    resend("Alice"); // already verified
    verify(emails, times(1)).sendVerificationCode(any(), any(), any());
  }

  @Test
  void aCodeIsUnusableAfterFiveWrongTries() throws Exception {
    register("Alice", EMAIL);
    for (int i = 0; i < 5; i++) {
      expectError(verifyCode("Alice", "wrong"), 400, "INVALID_CODE");
    }
    expectError(verifyCode("Alice", lastCode()), 400, "INVALID_CODE");
    minutesPass("Alice", 1);
    resend("Alice");
    verifyCode("Alice", lastCode()).andExpect(status().isOk());
  }

  @Test
  void aCodeWorksAfterFourWrongTries() throws Exception {
    register("Alice", EMAIL);
    for (int i = 0; i < 4; i++) {
      expectError(verifyCode("Alice", "wrong"), 400, "INVALID_CODE");
    }
    verifyCode("Alice", lastCode()).andExpect(status().isOk());
  }

  @Test
  void expiredUsedAndUnknownCodesGiveTheSameAnswer() throws Exception {
    register("Alice", EMAIL);
    minutesPass("Alice", 15);
    expectError(verifyCode("Alice", lastCode()), 400, "INVALID_CODE");
    resend("Alice");
    verifyCode("Alice", lastCode()).andExpect(status().isOk());
    expectError(verifyCode("Alice", lastCode()), 400, "INVALID_CODE");
    expectError(verifyCode("nobody", "123456"), 400, "INVALID_CODE");
  }

  // Login

  @Test
  void loginErrors() throws Exception {
    verifiedUser("Alice", EMAIL);
    UserSecurity security = user("Alice").getSecurity();
    expectError(login("Alice", "wrong"), 401, "BAD_CREDENTIALS");
    expectError(login("nobody", PASSWORD), 401, "BAD_CREDENTIALS");
    expectError(login("", ""), 400, "VALIDATION");
    security.setBanned(true);
    expectError(login("Alice", "wrong"), 401, "BAD_CREDENTIALS");
    expectError(login("Alice", PASSWORD), 403, "ACCOUNT_LOCKED");
    security.setBanned(false);
    security.setEnabled(false);
    expectError(login("Alice", PASSWORD), 403, "ACCOUNT_LOCKED");
  }

  @Test
  void aDisabledAccountCannotEnableItselfWithACode() throws Exception {
    verifiedUser("Alice", EMAIL);
    user("Alice").getSecurity().setEnabled(false);
    reset(emails);
    resend("Alice");
    verify(emails, never()).sendVerificationCode(any(), any(), any());
  }

  // Sessions

  @Test
  void theRefreshTokenAloneRenewsAnExpiredSession() throws Exception {
    verifiedUser("Alice", EMAIL);
    JsonNode first = tokens(login("Alice", PASSWORD));
    String expired = expireAccess(first);
    expectError(readProfile("Alice", expired), 401, "SESSION_EXPIRED");

    JsonNode second =
        tokens(
            mvc.perform(
                request(post("/api/v1/auth/refresh"))
                    .header("Authorization", "Bearer " + expired)
                    .header("refresh-token", first.get("refreshToken").asText())));
    readProfile("Alice", second.get("token").asText()).andExpect(status().isOk());

    expectError(readProfile("Alice", first.get("token").asText()), 401, "SESSION_EXPIRED");
    expectError(refresh(first.get("refreshToken").asText()), 401, "SESSION_EXPIRED");
    refresh(second.get("refreshToken").asText()).andExpect(status().isOk());
  }

  @Test
  void uselessRefreshTokensAreExpiredSessions() throws Exception {
    verifiedUser("Alice", EMAIL);
    JsonNode session = tokens(login("Alice", PASSWORD));
    expectError(mvc.perform(request(post("/api/v1/auth/refresh"))), 401, "SESSION_EXPIRED");
    expectError(refresh("garbage"), 401, "SESSION_EXPIRED");
    expectError(refresh(session.get("token").asText()), 401, "SESSION_EXPIRED");
    expectError(readProfile("Alice", "garbage"), 401, "SESSION_EXPIRED");
    expectError(
        mvc.perform(request(get("/api/v1/users/Alice"))), 401, "SESSION_EXPIRED");
  }

  @Test
  void unusableAccountsCannotRefresh() throws Exception {
    verifiedUser("Alice", EMAIL);
    String token = tokens(login("Alice", PASSWORD)).get("refreshToken").asText();
    UserSecurity security = user("Alice").getSecurity();
    security.setBanned(true);
    expectError(refresh(token), 401, "SESSION_EXPIRED");
    security.setBanned(false);
    security.setEnabled(false);
    expectError(refresh(token), 401, "SESSION_EXPIRED");
  }

  @Test
  void aSixthLoginEndsTheOldestSession() throws Exception {
    verifiedUser("Alice", EMAIL);
    List<JsonNode> opened = new ArrayList<>();
    for (int i = 0; i < 6; i++) {
      opened.add(tokens(login("Alice", PASSWORD)));
      storedSessions.stream()
          .filter(s -> "ACCESS".equals(s.getTokenType()))
          .forEach(s -> s.setExpiresAt(OffsetDateTime.now().minusMinutes(1)));
    }
    assertEquals(10, storedSessions.size()); // the sessions whose access token expired are alive
    expectError(refresh(opened.get(0).get("refreshToken").asText()), 401, "SESSION_EXPIRED");
    for (JsonNode live : opened.subList(1, 6)) {
      refresh(live.get("refreshToken").asText()).andExpect(status().isOk());
    }
  }

  @Test
  void expiredSessionsDoNotCountAndAreRemoved() throws Exception {
    verifiedUser("Alice", EMAIL);
    for (int i = 0; i < 5; i++) {
      tokens(login("Alice", PASSWORD));
    }
    storedSessions.forEach(s -> s.setExpiresAt(OffsetDateTime.now().minusMinutes(1)));
    login("Alice", PASSWORD).andExpect(status().isOk());
    assertEquals(2, storedSessions.size());
  }

  @Test
  void logoutWorksWithEitherTokenAndAlwaysAnswersOk() throws Exception {
    verifiedUser("Alice", EMAIL);
    String expired = expireAccess(tokens(login("Alice", PASSWORD)));
    mvc.perform(
            request(post("/api/v1/auth/logout")).header("Authorization", "Bearer " + expired))
        .andExpect(status().isOk());
    assertTrue(storedSessions.isEmpty());

    String refreshToken = tokens(login("Alice", PASSWORD)).get("refreshToken").asText();
    for (String token : List.of(refreshToken, refreshToken, "garbage")) {
      mvc.perform(request(post("/api/v1/auth/logout")).header("refresh-token", token))
          .andExpect(status().isOk());
    }
    assertTrue(storedSessions.isEmpty());
    mvc.perform(request(post("/api/v1/auth/logout"))).andExpect(status().isOk());
  }

  @Test
  void tokensLiveTenMinutesAndThirtyDaysOutsideDev() throws Exception {
    // The dev profile, active here, overrides both
    String settings =
        new String(
            getClass().getResourceAsStream("/config/application-security.yaml").readAllBytes());
    assertTrue(settings.contains("expiration: 600 "));
    assertTrue(settings.contains("expiration-refresh: 2592000 "));
  }

  // Privacy

  @Test
  void onlyTheUserAndAdministratorsSeeAProfile() throws Exception {
    verifiedUser("Alice", EMAIL);
    verifiedUser("Bob", "bob@example.test");
    String alice = tokens(login("Alice", PASSWORD)).get("token").asText();
    String bob = tokens(login("Bob", PASSWORD)).get("token").asText();
    user("Bob").getRoles().add(role("ADM"));
    String admin = tokens(login("Bob", PASSWORD)).get("token").asText();

    for (String path : List.of("/users/alice", "/users/id/" + user("Alice").getId())) {
      JsonNode seenByOther = body(read(path, bob)).get("content");
      assertEquals(2, seenByOther.size());
      assertEquals("Alice", seenByOther.get("username").asText());
      assertTrue(seenByOther.has("id"));

      for (String token : List.of(alice, admin)) {
        read(path, token)
            .andExpect(jsonPath("$.content.email").value(EMAIL))
            .andExpect(content().string(not(containsString("erification"))));
      }
    }
  }

  @Test
  void anUnexpectedErrorShowsNoDetails() throws Exception {
    verifiedUser("Alice", EMAIL);
    String token = tokens(login("Alice", PASSWORD)).get("token").asText();
    doThrow(new IllegalStateException("internal detail"))
        .when(users)
        .findByUsernameEqualsIgnoreCase("broken");
    read("/users/broken", token)
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.title").isNotEmpty())
        .andExpect(content().string(not(containsString("internal detail"))));
  }

  @Test
  void anUnknownPathIsNotFound() throws Exception {
    verifiedUser("Alice", EMAIL);
    String token = tokens(login("Alice", PASSWORD)).get("token").asText();
    read("/nothing", token)
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").isNotEmpty());
  }

  @Test
  void requestsDoNotPrintTheirSecrets() {
    String text =
        new RegisterRequest("Alice", EMAIL, PASSWORD)
            + " "
            + new LoginRequest("Alice", PASSWORD)
            + " "
            + new VerifyRequest("Alice", "123456");
    assertFalse(text.contains(PASSWORD) || text.contains(EMAIL) || text.contains("123456"));
  }

  // Requests

  private MockHttpServletRequestBuilder request(MockHttpServletRequestBuilder builder) {
    return builder.header("app-called-service", "chess-rest");
  }

  private ResultActions send(String path, Map<String, String> body) throws Exception {
    return mvc.perform(
        request(post("/api/v1" + path))
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body)));
  }

  private ResultActions read(String path, String token) throws Exception {
    return mvc.perform(
        request(get("/api/v1" + path)).header("Authorization", "Bearer " + token));
  }

  private ResultActions readProfile(String username, String token) throws Exception {
    return read("/users/" + username, token);
  }

  private static Map<String, String> registration(String username, String email, String password) {
    return Map.of("username", username, "email", email, "password", password);
  }

  private void register(String username, String email) throws Exception {
    send("/auth/register", registration(username, email, PASSWORD)).andExpect(status().isOk());
  }

  private void verifiedUser(String username, String email) throws Exception {
    register(username, email);
    verifyCode(username, lastCode()).andExpect(status().isOk());
  }

  private ResultActions verifyCode(String username, String code) throws Exception {
    return send("/auth/verify", Map.of("username", username, "code", code));
  }

  private void resend(String username) throws Exception {
    send("/auth/verify/resend", Map.of("username", username))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").doesNotExist())
        .andExpect(jsonPath("$.message").doesNotExist());
  }

  private ResultActions login(String username, String password) throws Exception {
    return send("/auth/login", Map.of("username", username, "password", password));
  }

  private ResultActions refresh(String token) throws Exception {
    return mvc.perform(request(post("/api/v1/auth/refresh")).header("refresh-token", token));
  }

  private JsonNode body(ResultActions result) throws Exception {
    return json.readTree(result.andReturn().getResponse().getContentAsString());
  }

  private JsonNode tokens(ResultActions result) throws Exception {
    return body(result.andExpect(status().isOk())).get("content");
  }

  private ResultActions expectError(ResultActions result, int status, String code)
      throws Exception {
    return result
        .andExpect(status().is(status))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(status))
        .andExpect(jsonPath("$.code").value(code))
        .andExpect(jsonPath("$.title").isNotEmpty())
        .andExpect(jsonPath("$.type").isNotEmpty())
        .andExpect(jsonPath("$.instance").isNotEmpty());
  }

  // Stored data

  private String lastCode() {
    ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
    verify(emails, atLeastOnce()).sendVerificationCode(any(), any(), code.capture());
    assertTrue(code.getValue().matches("\\d{6}"));
    return code.getValue();
  }

  private void minutesPass(String username, int minutes) {
    UserSecurity security = user(username).getSecurity();
    security.setVerificationSentAt(security.getVerificationSentAt().minusMinutes(minutes));
  }

  /** The same access token, as it will be once expired. */
  private String expireAccess(JsonNode session) {
    SecurityProperties.JwtProperties jwt = new SecurityProperties.JwtProperties();
    jwt.setIssuer(properties.getJwt().getIssuer());
    jwt.setSecret(properties.getJwt().getSecret());
    jwt.setExpiration(-60);
    SecurityProperties expired = new SecurityProperties();
    expired.setJwt(jwt);
    JwtUtil real = new JwtUtil(properties);
    String token = session.get("token").asText();
    User user = storedUsers.get(real.extractUserId(token));
    return new JwtUtil(expired)
        .generateAccessToken(
            new BasicUserDetails(
                user.getId(), user.getUsername(), null, true, false, List.of(), List.of()),
            real.extractJti(token));
  }

  private User user(String username) {
    return findUser(u -> u.getUsername().equals(username)).orElseThrow();
  }

  private Optional<User> findUser(Predicate<User> condition) {
    return storedUsers.values().stream().filter(condition).findFirst();
  }

  private Optional<UserSession> findSession(UUID userId, String jti) {
    return storedSessions.stream()
        .filter(s -> s.getUserId().equals(userId) && s.getJti().equals(jti))
        .findFirst();
  }

  private User store(User user) {
    user.setId(UUID.randomUUID());
    storedUsers.put(user.getId(), user);
    return user;
  }

  private static User account(String username, String email) {
    User user = new User();
    user.setUsername(username);
    user.setEmail(email);
    return user;
  }

  private static Role role(String code) {
    Role role = new Role();
    role.setCode(code);
    role.setName(code);
    return role;
  }
}
