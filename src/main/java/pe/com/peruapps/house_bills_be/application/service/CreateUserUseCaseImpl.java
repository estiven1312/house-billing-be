package pe.com.peruapps.house_bills_be.application.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * Business rules (backlog feature 24): several accounts may share an email; every account gets a
 * unique username, generated unless one is given. A generated username that a concurrent
 * registration took first is generated again.
 */
@Service
@RequiredArgsConstructor
public class CreateUserUseCaseImpl implements CreateUserUseCase {

  private static final int GENERATION_RETRIES = 3;

  private final UserPort userPort;
  private final PasswordHasherPort passwordHasherPort;
  private final UsernameAssigner usernameAssigner;
  private final UsernameRules usernameRules;

  @Override
  public Mono<User> execute(CreateUserCommand command) {
    return Mono.fromCallable(() -> new Email(command.email()))
        .flatMap(
            email ->
                passwordHasherPort
                    .hash(command.password())
                    .flatMap(passwordHash -> create(command, email, passwordHash)));
  }

  private Mono<User> create(CreateUserCommand command, Email email, String passwordHash) {
    return command
        .userName()
        .map(given -> createWithGiven(command, email, passwordHash, usernameRules.normalize(given)))
        .orElseGet(() -> createWithGenerated(command, email, passwordHash));
  }

  private Mono<User> createWithGiven(
      CreateUserCommand command, Email email, String passwordHash, String userName) {
    return userPort
        .existsByUserName(userName)
        .flatMap(
            taken ->
                taken
                    ? Mono.error(new UserAlreadyExistsException())
                    : save(command, email, passwordHash, userName));
  }

  private Mono<User> createWithGenerated(
      CreateUserCommand command, Email email, String passwordHash) {
    return Mono.defer(
            () ->
                usernameAssigner
                    .assign(command.name(), command.lastName(), Optional.empty())
                    .flatMap(userName -> save(command, email, passwordHash, userName)))
        .retryWhen(
            Retry.max(GENERATION_RETRIES)
                .filter(UserAlreadyExistsException.class::isInstance)
                .onRetryExhaustedThrow((spec, signal) -> signal.failure()));
  }

  private Mono<User> save(
      CreateUserCommand command, Email email, String passwordHash, String userName) {
    return Mono.fromCallable(
            () ->
                User.createUser(
                    command.name(),
                    command.lastName(),
                    email,
                    userName,
                    new PhoneNumber(command.phoneNumber()),
                    passwordHash,
                    command.role()))
        .flatMap(userPort::save);
  }
}
