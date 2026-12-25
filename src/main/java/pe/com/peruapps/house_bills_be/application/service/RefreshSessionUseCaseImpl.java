package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.RefreshSessionCommand;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.use_case.RefreshSessionUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class RefreshSessionUseCaseImpl implements RefreshSessionUseCase {

  private final AuthTokenPort authTokenPort;
  private final UserPort userPort;

  /**
   * The user status is checked before the refresh token is used up, so a blocked user keeps their
   * token untouched and gets 403. It is checked again after the new tokens are issued: blocking
   * saves the status first and then revokes every refresh token, so if the second check still sees
   * an active user, that revocation runs after the new token was stored and also covers it.
   */
  @Override
  public Mono<AuthTokens> execute(RefreshSessionCommand command) {
    return authTokenPort
        .resolve(command.refreshToken())
        .flatMap(this::findActiveUser)
        .flatMap(user -> rotate(command.refreshToken(), user));
  }

  private Mono<AuthTokens> rotate(String refreshToken, User user) {
    return authTokenPort
        .consume(refreshToken)
        .then(Mono.defer(() -> authTokenPort.issue(user)))
        .flatMap(tokens -> confirmStillActive(user.getId(), tokens));
  }

  private Mono<AuthTokens> confirmStillActive(Id userId, AuthTokens tokens) {
    return findActiveUser(userId)
        .thenReturn(tokens)
        .onErrorResume(
            error -> authTokenPort.revoke(tokens.refreshToken()).then(Mono.error(error)));
  }

  private Mono<User> findActiveUser(Id userId) {
    return userPort
        .findById(userId)
        .switchIfEmpty(Mono.error(InvalidRefreshTokenException::new))
        .flatMap(user -> Mono.fromRunnable(user::ensureIsActive).thenReturn(user));
  }
}
