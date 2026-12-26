package pe.com.peruapps.house_bills_be.application.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.port.RandomLettersPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * Finds the first free generated username. The unique index is still the final guard: a
 * concurrent registration that takes the same name fails on save, and the caller retries.
 */
@Component
@RequiredArgsConstructor
public class UsernameAssigner {

  private static final int MAX_ATTEMPTS = 100;

  private final UsernameRules usernameRules;
  private final UserPort userPort;
  private final RandomLettersPort randomLettersPort;

  public Mono<String> assign(String name, String lastName, Optional<Id> propertyId) {
    String base =
        propertyId
            .map(id -> usernameRules.forProperty(name, lastName, id))
            .orElseGet(
                () ->
                    usernameRules.withLetters(
                        name, lastName, randomLettersPort.letters(UsernameRules.LETTERS)));
    return firstFree(base, 1);
  }

  private Mono<String> firstFree(String base, int attempt) {
    if (attempt > MAX_ATTEMPTS) {
      return Mono.error(new IllegalStateException("No free username for " + base));
    }
    String candidate = usernameRules.candidate(base, attempt);
    return userPort
        .existsByUserName(candidate)
        .flatMap(taken -> taken ? firstFree(base, attempt + 1) : Mono.just(candidate));
  }
}
