package pe.com.peruapps.house_bills_be.infrastructure.input.startup;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.command.BootstrapAdminCommand;
import pe.com.peruapps.house_bills_be.application.use_case.BootstrapAdminUseCase;
import pe.com.peruapps.house_bills_be.infrastructure.config.AuthSecurityProperties;
import reactor.core.publisher.Mono;

/**
 * Creates the first administrator from {@code security.bootstrap-admin.*} when none exists. Runs
 * once on the startup thread (not an event loop), so waiting for the result is safe there and
 * guarantees the admin exists before the application reports ready.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapAdminRunner implements ApplicationRunner {

  private static final Duration TIMEOUT = Duration.ofSeconds(30);
  private static final int MIN_PASSWORD_LENGTH = 8;

  private final BootstrapAdminUseCase bootstrapAdminUseCase;
  private final AuthSecurityProperties properties;

  @Override
  public void run(ApplicationArguments args) {
    var admin = properties.bootstrapAdmin();
    if (admin == null || !admin.isConfigured()) {
      log.info("No bootstrap admin configured; skipping");
      return;
    }
    if (admin.password() == null || admin.password().length() < MIN_PASSWORD_LENGTH) {
      throw new IllegalStateException(
          "security.bootstrap-admin.password must have at least " + MIN_PASSWORD_LENGTH + " characters");
    }
    bootstrapAdminUseCase
        .execute(
            new BootstrapAdminCommand(
                admin.name(),
                admin.lastName(),
                admin.email(),
                admin.userName(),
                admin.phoneNumber(),
                admin.password()))
        .doOnNext(created -> log.info("Bootstrap admin created: {}", created.getEmail().value()))
        .switchIfEmpty(
            Mono.fromRunnable(
                () -> log.info("An admin already exists; bootstrap admin not created")))
        .block(TIMEOUT);
  }
}
