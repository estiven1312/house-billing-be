package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Login by username (backlog feature 24); the email is no longer used to log in. */
public record LoginRequest(@NotBlank String username, @NotBlank @MaxUtf8Bytes(72) String password) {
  @Override
  public String toString() {
    return "LoginRequest[username=" + username + ", password=****]";
  }
}
