package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.RefreshSessionCommand;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.use_case.RefreshSessionUseCase;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class RefreshSessionUseCaseImpl implements RefreshSessionUseCase {

  private final AuthTokenPort authTokenPort;
  private final UserPort userPort;

  @Override
  public Mono<AuthTokens> execute(RefreshSessionCommand command) {
    return authTokenPort
        .consume(command.refreshToken())
        .flatMap(userPort::findById)
        .switchIfEmpty(Mono.error(InvalidRefreshTokenException::new))
        .flatMap(
            user ->
                Mono.fromRunnable(user::ensureIsActive)
                    .then(Mono.defer(() -> authTokenPort.issue(user))));
  }
}
