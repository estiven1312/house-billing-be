package pe.com.peruapps.house_bills_be.domain.entity;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/** A refresh token session. Only the digest of the token is kept, never the raw secret. */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class RefreshToken {

  public static final Duration VALIDITY = Duration.ofDays(7);

  @EqualsAndHashCode.Include private final Id id;
  private final Id userId;
  private final String tokenDigest;
  private final Instant expiresAt;
  private boolean revoked;

  private RefreshToken(Id id, Id userId, String tokenDigest, Instant expiresAt, boolean revoked) {
    this.id = Objects.requireNonNull(id, "Id cannot be null");
    this.userId = Objects.requireNonNull(userId, "User id cannot be null");
    if (tokenDigest == null || tokenDigest.isBlank()) {
      throw new IllegalArgumentException("Token digest cannot be null or blank");
    }
    this.tokenDigest = tokenDigest;
    this.expiresAt = Objects.requireNonNull(expiresAt, "Expiration cannot be null");
    this.revoked = revoked;
  }

  public static RefreshToken create(Id userId, String tokenDigest, Instant now) {
    return new RefreshToken(Id.generate(), userId, tokenDigest, now.plus(VALIDITY), false);
  }

  public static RefreshToken reconstitute(
      Id id, Id userId, String tokenDigest, Instant expiresAt, boolean revoked) {
    return new RefreshToken(id, userId, tokenDigest, expiresAt, revoked);
  }

  public boolean isActiveAt(Instant now) {
    return !revoked && now.isBefore(expiresAt);
  }

  public void revoke() {
    revoked = true;
  }
}
