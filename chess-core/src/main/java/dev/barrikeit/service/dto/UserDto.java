package dev.barrikeit.service.dto;

import dev.barrikeit.data.dto.BaseDto;
import dev.barrikeit.validation.Alphanumeric;
import dev.barrikeit.validation.Password;
import com.fasterxml.jackson.annotation.JsonInclude;
import dev.barrikeit.util.Principals;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;
import java.util.UUID;
import lombok.*;
import org.springframework.security.core.Authentication;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDto extends BaseDto {

  private UUID id;

  @Alphanumeric @NotBlank private String username;

  private String name;

  private String surname1;

  private String surname2;

  @Email @NotBlank private String email;

  @Password @NotBlank private String password;

  private String phone;

  private DirectionDto direction;

  private UserSecurityDto security;

  @Valid private Set<RoleDto> roles;

  /** Only administrators and the user themselves see more than the id and the username. */
  public UserDto visibleTo(Authentication viewer) {
    if (Principals.isAdmin(viewer) || id.equals(Principals.userId(viewer))) {
      return this;
    }
    return UserDto.builder().id(id).username(username).build();
  }

  @Override
  public String toString() {
    return "UserDto{" + "username='" + username + '\'' + '}';
  }
}
