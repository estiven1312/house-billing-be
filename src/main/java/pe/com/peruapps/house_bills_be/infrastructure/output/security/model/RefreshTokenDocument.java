package pe.com.peruapps.house_bills_be.infrastructure.output.security.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** A refresh token session; only the SHA-256 digest of the token is stored. */
@Document(collection = "refresh_tokens")
public record RefreshTokenDocument(
    @Id String id, String userId, String tokenDigest, Instant expiresAt, boolean revoked) {
  @Override
  public String toString() {
    return "RefreshTokenDocument[id=" + id + ", userId=" + userId + ", expiresAt=" + expiresAt
        + ", revoked=" + revoked + ", tokenDigest=****]";
  }
}
