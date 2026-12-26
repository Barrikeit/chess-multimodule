package dev.barrikeit.security.auth;

import dev.barrikeit.rest.Response;
import dev.barrikeit.security.rest.dto.JwtDto;
import dev.barrikeit.security.util.JwtConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Authentication", description = "Endpoints for user authentication and session management")
@RequestMapping("/auth")
public interface AuthApi {
  @Operation(summary = "Register a new user")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Registered successfully",
          content = @Content)
  })
  @PostMapping("/register")
  Response<Void> register(@RequestBody @Valid RegisterRequest request);

  @Operation(summary = "Verify email using the code sent to it")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Verified successfully")
  })
  @PostMapping("/verify")
  Response<Void> verify(@RequestBody @Valid VerifyRequest request);

  @Operation(summary = "Send a new verification code. The answer is the same if there is nothing to send")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Request accepted")
  })
  @PostMapping("/verify/resend")
  Response<Void> resendCode(@RequestBody @Valid ResendCodeRequest request);

  @Operation(summary = "Login and obtain JWT tokens")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Authenticated",
          content = @Content(schema = @Schema(implementation = JwtDto.class)))
  })
  @PostMapping("/login")
  Response<JwtDto> login(@RequestBody @Valid LoginRequest request);

  @Operation(summary = "Refresh access token using refresh token")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Refreshed",
          content = @Content(schema = @Schema(implementation = JwtDto.class)))
  })
  @PostMapping("/refresh")
  Response<JwtDto> refresh(
      @Parameter(description = "Refresh token", required = true)
      @RequestHeader(name = JwtConstants.JWT_REFRESH, required = false) String refreshToken);

  @Operation(summary = "Logout current session", security = {@SecurityRequirement(name = "bearerAuth")})
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Logged out")
  })
  @PostMapping("/logout")
  Response<Void> logout(
      HttpServletRequest request,
      @RequestHeader(name = JwtConstants.JWT_REFRESH, required = false) String refreshToken);

  @Operation(summary = "Check current session and return user info", security = {@SecurityRequirement(name = "bearerAuth")})
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Active session",
          content = @Content(schema = @Schema(implementation = JwtDto.class))),
      @ApiResponse(responseCode = "401", description = "Unauthorized")
  })
  @PostMapping("/check")
  Response<JwtDto> checkSession(HttpServletRequest request);
}
