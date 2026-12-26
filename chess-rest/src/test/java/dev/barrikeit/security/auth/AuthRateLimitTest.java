package dev.barrikeit.security.auth;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.barrikeit.model.repository.RoleRepository;
import dev.barrikeit.model.repository.UserRepository;
import dev.barrikeit.security.data.repository.UserSessionRepository;
import dev.barrikeit.service.EmailService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Every route that takes a password, a code or a name allows five requests a minute per address. */
@SpringBootTest(classes = AccountsTest.App.class, properties = "spring.main.banner-mode=off")
class AuthRateLimitTest {

  @MockitoBean UserRepository users;
  @MockitoBean RoleRepository roles;
  @MockitoBean UserSessionRepository sessions;
  @MockitoBean EmailService emails;

  @Autowired WebApplicationContext context;

  @ParameterizedTest
  @ValueSource(strings = {"login", "register", "refresh", "verify", "verify/resend"})
  void theSixthRequestInAMinuteIsRefused(String route) throws Exception {
    MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    for (int i = 0; i < 5; i++) {
      send(mvc, route).andExpect(status().is4xxClientError()).andExpect(jsonPath("$.code").exists());
    }
    send(mvc, route)
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.status").value(429))
        .andExpect(jsonPath("$.error").isNotEmpty())
        .andExpect(jsonPath("$.message").isNotEmpty());
  }

  private static ResultActions send(MockMvc mvc, String route) throws Exception {
    return mvc.perform(
        post("/api/v1/auth/" + route)
            .header("app-called-service", "chess-rest")
            .header("X-Forwarded-For", route) // its own bucket
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"));
  }
}
