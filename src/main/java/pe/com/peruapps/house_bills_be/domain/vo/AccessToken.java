package pe.com.peruapps.house_bills_be.domain.vo;

import java.time.Instant;
import java.util.Objects;

/** A signed access token and the instant it stops being valid. */
public record AccessToken(String value, Instant expiresAt) {
  public AccessToken {
    Objects.requireNonNull(value, "Access token value cannot be null");
    Objects.requireNonNull(expiresAt, "Access token expiration cannot be null");
  }
}
