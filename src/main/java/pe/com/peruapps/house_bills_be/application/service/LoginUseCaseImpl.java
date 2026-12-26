package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.LoginCommand;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.port.LoginAttemptPort;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.use_case.LoginUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidCredentialsException;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class LoginUseCaseImpl implements LoginUseCase {

  private final UserPort userPort;
  private final PasswordHasherPort passwordHasherPort;
  private final LoginAttemptPort loginAttemptPort;
  private final AuthTokenPort authTokenPort;
  private final UsernameRules usernameRules;

  /**
   * Every attempt costs exactly one password comparison and every rejection looks the same, so the
   * response does not reveal whether the username exists or the account is locked.
   */
  @Override
  public Mono<AuthTokens> execute(LoginCommand command) {
    return Mono.justOrEmpty(command.username())
        .filter(username -> !username.isBlank())
        .map(usernameRules::normalize)
        .flatMap(userPort::findByUserName)
        .flatMap(user -> authenticate(user, command.password()))
        .switchIfEmpty(Mono.defer(() -> rejectUnknownUsername(command.password())));
  }

  /** The lock is checked after the password so locked accounts take the same time to answer. */
  private Mono<AuthTokens> authenticate(User user, String password) {
    return passwordHasherPort
        .matches(password, user.getPasswordHash())
        .flatMap(matches -> loginAttemptPort.ensureNotLocked(user.getId()).thenReturn(matches))
        .flatMap(matches -> matches ? onValidPassword(user) : onInvalidPassword(user));
  }

  private Mono<AuthTokens> rejectUnknownUsername(String password) {
    return passwordHasherPort
        .compareWithDecoy(password)
        .then(Mono.error(InvalidCredentialsException::new));
  }

  private Mono<AuthTokens> onValidPassword(User user) {
    return Mono.fromRunnable(user::ensureIsActive)
        .then(Mono.defer(() -> loginAttemptPort.reset(user.getId())))
        .then(Mono.defer(() -> authTokenPort.issue(user)));
  }

  private Mono<AuthTokens> onInvalidPassword(User user) {
    return loginAttemptPort
        .registerFailure(user.getId())
        .then(Mono.error(InvalidCredentialsException::new));
  }
}
