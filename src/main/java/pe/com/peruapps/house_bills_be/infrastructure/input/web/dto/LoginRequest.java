package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank @Email String email, @NotBlank @MaxUtf8Bytes(72) String password) {
  @Override
  public String toString() {
    return "LoginRequest[email=" + email + ", password=****]";
  }
}
