package pe.com.peruapps.house_bills_be.infrastructure.output.security.model;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Failed logins of one user. {@code failures} holds the server times of the recent failures inside
 * the failure window, at most {@code max-failed-attempts} of them. {@code expiresAt} only lets the
 * TTL index clean up idle documents; lockout decisions never depend on it.
 */
@Document(collection = "login_attempts")
public record LoginAttemptDocument(
    @Id String userId, List<Instant> failures, Instant lockedUntil, Instant expiresAt) {}
