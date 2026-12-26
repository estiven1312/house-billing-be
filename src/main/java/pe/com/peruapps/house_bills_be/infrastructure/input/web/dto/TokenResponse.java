package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import java.time.Instant;

public record TokenResponse(
    String accessToken,
    String tokenType,
    Instant accessTokenExpiresAt,
    String refreshToken,
    Instant refreshTokenExpiresAt) {
  @Override
  public String toString() {
    return "TokenResponse[accessToken=****, tokenType=" + tokenType + ", refreshToken=****]";
  }
}
