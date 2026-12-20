package pe.com.peruapps.house_bills_be.application.result;

import java.time.Instant;

/** Tokens handed to a client after login or refresh. The refresh token is the raw secret. */
public record AuthTokens(
    String accessToken,
    Instant accessTokenExpiresAt,
    String refreshToken,
    Instant refreshTokenExpiresAt) {
  @Override
  public String toString() {
    return "AuthTokens[accessToken=****, accessTokenExpiresAt=" + accessTokenExpiresAt
        + ", refreshToken=****, refreshTokenExpiresAt=" + refreshTokenExpiresAt + "]";
  }
}
