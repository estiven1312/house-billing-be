package pe.com.peruapps.house_bills_be.infrastructure.output.security.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** BCrypt is CPU-bound and slow by design, so it runs off the event loop. */
@Component
@RequiredArgsConstructor
public class PasswordHasherSecurityAdapter implements PasswordHasherPort {

  private final PasswordEncoder passwordEncoder;

  @Override
  public Mono<String> hash(String rawPassword) {
    return Mono.fromCallable(() -> passwordEncoder.encode(rawPassword))
        .subscribeOn(Schedulers.boundedElastic());
  }

  @Override
  public Mono<Boolean> matches(String rawPassword, String passwordHash) {
    return Mono.fromCallable(() -> passwordEncoder.matches(rawPassword, passwordHash))
        .subscribeOn(Schedulers.boundedElastic());
  }
}
