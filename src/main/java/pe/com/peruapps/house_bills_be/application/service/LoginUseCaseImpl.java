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
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class LoginUseCaseImpl implements LoginUseCase {

  private final UserPort userPort;
  private final PasswordHasherPort passwordHasherPort;
  private final LoginAttemptPort loginAttemptPort;
  private final AuthTokenPort authTokenPort;

  @Override
  public Mono<AuthTokens> execute(LoginCommand command) {
    return Mono.fromCallable(() -> new Email(command.email()))
        .onErrorMap(IllegalArgumentException.class, error -> new InvalidCredentialsException())
        .flatMap(userPort::findByEmail)
        .switchIfEmpty(Mono.error(InvalidCredentialsException::new))
        .flatMap(user -> authenticate(user, command.password()));
  }

  /** Lockout is checked before the password; account status only after a correct password. */
  private Mono<AuthTokens> authenticate(User user, String password) {
    return loginAttemptPort
        .ensureNotLocked(user.getId())
        .then(Mono.defer(() -> passwordHasherPort.matches(password, user.getPasswordHash())))
        .flatMap(matches -> matches ? onValidPassword(user) : onInvalidPassword(user));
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
