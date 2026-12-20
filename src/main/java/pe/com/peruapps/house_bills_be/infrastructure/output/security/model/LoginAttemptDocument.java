package pe.com.peruapps.house_bills_be.infrastructure.output.security.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "login_attempts")
public record LoginAttemptDocument(@Id String userId, int failedAttempts, Instant lockedUntil) {}
