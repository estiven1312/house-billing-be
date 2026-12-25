package pe.com.peruapps.house_bills_be.application.port;

import reactor.core.publisher.Mono;

/** Hashes and verifies passwords. Implementations must not block the calling thread. */
public interface PasswordHasherPort {
  Mono<String> hash(String rawPassword);

  Mono<Boolean> matches(String rawPassword, String passwordHash);

  /**
   * Runs one comparison against a hash no password matches, so a login for an unknown email costs
   * the same time as one for an existing account.
   */
  Mono<Void> compareWithDecoy(String rawPassword);
}
