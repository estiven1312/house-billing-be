package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(@NotBlank String refreshToken) {
  @Override
  public String toString() {
    return "RefreshTokenRequest[refreshToken=****]";
  }
}
