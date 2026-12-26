package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.EMAIL;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD_HASH;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.LoginCommand;
import pe.com.peruapps.house_bills_be.application.exception.AccountLockedException;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.port.LoginAttemptPort;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.domain.exception.AccountBlockedException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidCredentialsException;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseImplTest {

  @Mock private UserPort userPort;
  @Mock private PasswordHasherPort passwordHasherPort;
  @Mock private LoginAttemptPort loginAttemptPort;
  @Mock private AuthTokenPort authTokenPort;
  @Spy private UsernameRules usernameRules = new UsernameRules();
  @InjectMocks private LoginUseCaseImpl loginUseCase;

  private final AuthTokens tokens =
      new AuthTokens("access", Instant.EPOCH, "refresh", Instant.EPOCH);

  @Test
  void shouldIssueTokensAndResetAttemptsWhenCredentialsAreValid() {
    // given
    var user = UserFixtures.tenant();
    when(userPort.findByUserName("ana")).thenReturn(Mono.just(user));
    when(loginAttemptPort.ensureNotLocked(user.getId())).thenReturn(Mono.empty());
    when(passwordHasherPort.matches(PASSWORD, PASSWORD_HASH)).thenReturn(Mono.just(true));
    when(loginAttemptPort.reset(user.getId())).thenReturn(Mono.empty());
    when(authTokenPort.issue(user)).thenReturn(Mono.just(tokens));

    // when
    var result = loginUseCase.execute(new LoginCommand("ana", PASSWORD));

    // then
    StepVerifier.create(result)
        .assertNext(issued -> assertEquals(tokens, issued))
        .verifyComplete();
    verify(loginAttemptPort).reset(user.getId());
  }

  @Test
  void shouldRejectUnknownUsernameWithInvalidCredentials() {
    // given
    when(userPort.findByUserName("ana")).thenReturn(Mono.empty());
    when(passwordHasherPort.compareWithDecoy(PASSWORD)).thenReturn(Mono.empty());

    // when
    var result = loginUseCase.execute(new LoginCommand("ana", PASSWORD));

    // then
    StepVerifier.create(result).expectError(InvalidCredentialsException.class).verify();
    verify(passwordHasherPort).compareWithDecoy(PASSWORD);
  }

  @Test
  void shouldRejectBlankUsernameWithInvalidCredentials() {
    // given
    when(passwordHasherPort.compareWithDecoy(PASSWORD)).thenReturn(Mono.empty());

    // when
    var result = loginUseCase.execute(new LoginCommand("  ", PASSWORD));

    // then
    StepVerifier.create(result).expectError(InvalidCredentialsException.class).verify();
    verifyNoInteractions(userPort);
    verify(passwordHasherPort).compareWithDecoy(PASSWORD);
  }

  @Test
  void shouldFindTheUsernameWhateverItsCase() {
    // given
    var user = UserFixtures.tenant();
    when(userPort.findByUserName("ana")).thenReturn(Mono.just(user));
    when(loginAttemptPort.ensureNotLocked(user.getId())).thenReturn(Mono.empty());
    when(passwordHasherPort.matches(PASSWORD, PASSWORD_HASH)).thenReturn(Mono.just(true));
    when(loginAttemptPort.reset(user.getId())).thenReturn(Mono.empty());
    when(authTokenPort.issue(user)).thenReturn(Mono.just(tokens));

    // when / then
    StepVerifier.create(loginUseCase.execute(new LoginCommand(" ANA ", PASSWORD)))
        .expectNext(tokens)
        .verifyComplete();
  }

  @Test
  void shouldRegisterFailureWhenPasswordIsWrong() {
    // given
    var user = UserFixtures.tenant();
    when(userPort.findByUserName("ana")).thenReturn(Mono.just(user));
    when(loginAttemptPort.ensureNotLocked(user.getId())).thenReturn(Mono.empty());
    when(passwordHasherPort.matches(PASSWORD, PASSWORD_HASH)).thenReturn(Mono.just(false));
    when(loginAttemptPort.registerFailure(user.getId())).thenReturn(Mono.empty());

    // when
    var result = loginUseCase.execute(new LoginCommand("ana", PASSWORD));

    // then
    StepVerifier.create(result).expectError(InvalidCredentialsException.class).verify();
    verify(loginAttemptPort).registerFailure(user.getId());
    verifyNoInteractions(authTokenPort);
  }

  @Test
  void shouldRejectLockedAccountEvenWithValidPasswordAfterCheckingIt() {
    // given
    var user = UserFixtures.tenant();
    when(userPort.findByUserName("ana")).thenReturn(Mono.just(user));
    when(passwordHasherPort.matches(PASSWORD, PASSWORD_HASH)).thenReturn(Mono.just(true));
    when(loginAttemptPort.ensureNotLocked(user.getId()))
        .thenReturn(Mono.error(new AccountLockedException(Instant.EPOCH)));

    // when
    var result = loginUseCase.execute(new LoginCommand("ana", PASSWORD));

    // then
    StepVerifier.create(result).expectError(AccountLockedException.class).verify();
    verify(passwordHasherPort).matches(PASSWORD, PASSWORD_HASH);
    verify(loginAttemptPort, never()).reset(any());
    verifyNoInteractions(authTokenPort);
  }

  @Test
  void shouldRejectBlockedAccountWithValidPassword() {
    // given
    var user = UserFixtures.tenant();
    user.block();
    when(userPort.findByUserName("ana")).thenReturn(Mono.just(user));
    when(loginAttemptPort.ensureNotLocked(user.getId())).thenReturn(Mono.empty());
    when(passwordHasherPort.matches(PASSWORD, PASSWORD_HASH)).thenReturn(Mono.just(true));

    // when
    var result = loginUseCase.execute(new LoginCommand("ana", PASSWORD));

    // then
    StepVerifier.create(result).expectError(AccountBlockedException.class).verify();
    verifyNoInteractions(authTokenPort);
  }
}
