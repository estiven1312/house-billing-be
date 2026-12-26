package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.RefreshSessionCommand;
import pe.com.peruapps.house_bills_be.application.exception.InvalidRefreshTokenException;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class RefreshSessionUseCaseImplTest {

  private static final AuthTokens NEW_TOKENS =
      new AuthTokens("access", Instant.EPOCH, "new-refresh", Instant.EPOCH);

  @Mock private AuthTokenPort authTokenPort;
  @Mock private UserPort userPort;
  @InjectMocks private RefreshSessionUseCaseImpl refreshSessionUseCase;

  @Test
  void shouldRotateTokensForActiveUser() {
    // given
    var user = UserFixtures.tenant();
    when(authTokenPort.resolve("refresh")).thenReturn(Mono.just(user.getId()));
    when(userPort.findById(user.getId())).thenReturn(Mono.just(user));
    when(authTokenPort.consume("refresh")).thenReturn(Mono.just(user.getId()));
    when(authTokenPort.issue(user)).thenReturn(Mono.just(NEW_TOKENS));

    // when
    var result = refreshSessionUseCase.execute(new RefreshSessionCommand("refresh"));

    // then
    StepVerifier.create(result)
        .assertNext(issued -> assertEquals(NEW_TOKENS, issued))
        .verifyComplete();
    verify(authTokenPort, never()).revoke(any());
  }

  @Test
  void shouldPropagateInvalidRefreshToken() {
    // given
    when(authTokenPort.resolve("refresh"))
        .thenReturn(Mono.error(new InvalidRefreshTokenException()));

    // when
    var result = refreshSessionUseCase.execute(new RefreshSessionCommand("refresh"));

    // then
    StepVerifier.create(result).expectError(InvalidRefreshTokenException.class).verify();
    verifyNoInteractions(userPort);
  }

  @Test
  void shouldRejectTokenOfDeletedUser() {
    // given
    var user = UserFixtures.tenant();
    when(authTokenPort.resolve("refresh")).thenReturn(Mono.just(user.getId()));
    when(userPort.findById(user.getId())).thenReturn(Mono.empty());

    // when
    var result = refreshSessionUseCase.execute(new RefreshSessionCommand("refresh"));

    // then
    StepVerifier.create(result).expectError(InvalidRefreshTokenException.class).verify();
    verify(authTokenPort, never()).consume(any());
  }

  @Test
  void shouldRejectBlockedUserWithoutUsingTheRefreshToken() {
    // given
    var user = UserFixtures.tenant();
    user.block();
    when(authTokenPort.resolve("refresh")).thenReturn(Mono.just(user.getId()));
    when(userPort.findById(user.getId())).thenReturn(Mono.just(user));

    // when
    var result = refreshSessionUseCase.execute(new RefreshSessionCommand("refresh"));

    // then
    StepVerifier.create(result).expectError(AccountBlockedException.class).verify();
    verify(authTokenPort, never()).consume(any());
    verify(authTokenPort, never()).issue(any());
  }

  @Test
  void shouldRejectRefreshTokenUsedConcurrentlyWithoutIssuingTokens() {
    // given
    var user = UserFixtures.tenant();
    when(authTokenPort.resolve("refresh")).thenReturn(Mono.just(user.getId()));
    when(userPort.findById(user.getId())).thenReturn(Mono.just(user));
    when(authTokenPort.consume("refresh"))
        .thenReturn(Mono.error(new InvalidRefreshTokenException()));

    // when
    var result = refreshSessionUseCase.execute(new RefreshSessionCommand("refresh"));

    // then
    StepVerifier.create(result).expectError(InvalidRefreshTokenException.class).verify();
    verify(authTokenPort, never()).issue(any());
  }

  @Test
  void shouldRevokeNewRefreshTokenWhenUserIsBlockedDuringRefresh() {
    // given
    var activeUser = UserFixtures.tenant();
    var blockedUser = UserFixtures.tenant();
    blockedUser.block();
    when(authTokenPort.resolve("refresh")).thenReturn(Mono.just(activeUser.getId()));
    when(userPort.findById(activeUser.getId()))
        .thenReturn(Mono.just(activeUser), Mono.just(blockedUser));
    when(authTokenPort.consume("refresh")).thenReturn(Mono.just(activeUser.getId()));
    when(authTokenPort.issue(activeUser)).thenReturn(Mono.just(NEW_TOKENS));
    when(authTokenPort.revoke("new-refresh")).thenReturn(Mono.empty());

    // when
    var result = refreshSessionUseCase.execute(new RefreshSessionCommand("refresh"));

    // then
    StepVerifier.create(result).expectError(AccountBlockedException.class).verify();
    verify(authTokenPort).revoke("new-refresh");
  }
}
