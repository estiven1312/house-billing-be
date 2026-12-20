package pe.com.peruapps.house_bills_be.application.port;

import reactor.core.publisher.Mono;

/** Hashes and verifies passwords. Implementations must not block the calling thread. */
public interface PasswordHasherPort {
  Mono<String> hash(String rawPassword);

  Mono<Boolean> matches(String rawPassword, String passwordHash);
}
