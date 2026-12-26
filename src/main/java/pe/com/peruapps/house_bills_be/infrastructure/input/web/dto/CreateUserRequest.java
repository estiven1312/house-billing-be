package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pe.com.peruapps.house_bills_be.domain.enums.Role;

/**
 * BCrypt only uses the first 72 bytes of a password, hence the upper bound. The username is
 * generated (backlog feature 24); one sent here is ignored.
 */
public record CreateUserRequest(
    @NotBlank String name,
    @NotBlank String lastName,
    @NotBlank @Email String email,
    @NotBlank String phoneNumber,
    @NotNull @Size(min = 8) @MaxUtf8Bytes(72) String password,
    @NotNull Role role) {
  @Override
  public String toString() {
    return "CreateUserRequest[email=" + email + ", role=" + role + ", password=****]";
  }
}
