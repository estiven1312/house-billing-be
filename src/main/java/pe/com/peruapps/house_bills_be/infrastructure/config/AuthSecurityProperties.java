package pe.com.peruapps.house_bills_be.infrastructure.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Security settings under the {@code security} prefix. */
@ConfigurationProperties(prefix = "security")
public record AuthSecurityProperties(Jwt jwt, Login login, BootstrapAdmin bootstrapAdmin) {

  public record Jwt(
      String secret, String issuer, Duration accessTokenValidity, Duration refreshTokenValidity) {
    private static final int MIN_SECRET_BYTES = 32;

    public Jwt {
      if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
        throw new IllegalArgumentException(
            "security.jwt.secret must be at least " + MIN_SECRET_BYTES + " bytes");
      }
    }
  }

  public record Login(int maxFailedAttempts, Duration lockDuration, Duration failureWindow) {
    public Login {
      if (maxFailedAttempts < 1) {
        throw new IllegalArgumentException("security.login.max-failed-attempts must be positive");
      }
      if (failureWindow == null || failureWindow.isNegative() || failureWindow.isZero()) {
        throw new IllegalArgumentException("security.login.failure-window must be positive");
      }
    }
  }

  /** First administrator, created at startup only when an email is configured. */
  public record BootstrapAdmin(
      String email,
      String password,
      String name,
      String lastName,
      String userName,
      String phoneNumber) {

    public boolean isConfigured() {
      return email != null && !email.isBlank();
    }

    @Override
    public String toString() {
      return "BootstrapAdmin[email=" + email + ", password=****]";
    }
  }
}
