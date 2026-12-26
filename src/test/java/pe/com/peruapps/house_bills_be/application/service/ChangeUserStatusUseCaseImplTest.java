package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.ChangeUserStatusCommand;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.exception.UserNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class ChangeUserStatusUseCaseImplTest {

  @Mock private CurrentUserPort currentUserPort;
  @Mock private UserPort userPort;
  @Mock private AuthTokenPort authTokenPort;
  @InjectMocks private ChangeUserStatusUseCaseImpl changeUserStatusUseCase;

  @Test
  void shouldBlockUserAndRevokeAllSessions() {
    // given
    var admin = UserFixtures.admin();
    var tenant = UserFixtures.tenant();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    when(userPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    when(authTokenPort.revokeAll(tenant.getId())).thenReturn(Mono.empty());
    var saved = ArgumentCaptor.forClass(User.class);

    // when
    var result =
        changeUserStatusUseCase.execute(
            new ChangeUserStatusCommand(tenant.getId(), UserStatus.BLOCKED));

    // then
    StepVerifier.create(result).verifyComplete();
    verify(userPort).save(saved.capture());
    assertEquals(UserStatus.BLOCKED, saved.getValue().getStatus());
    verify(authTokenPort).revokeAll(tenant.getId());
  }

  @Test
  void shouldUnblockUserWithoutTouchingSessions() {
    // given
    var admin = UserFixtures.admin();
    var tenant = UserFixtures.tenant();
    tenant.block();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    when(userPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    var saved = ArgumentCaptor.forClass(User.class);

    // when
    var result =
        changeUserStatusUseCase.execute(
            new ChangeUserStatusCommand(tenant.getId(), UserStatus.ACTIVE));

    // then
    StepVerifier.create(result).verifyComplete();
    verify(userPort).save(saved.capture());
    assertEquals(UserStatus.ACTIVE, saved.getValue().getStatus());
    verifyNoInteractions(authTokenPort);
  }

  @Test
  void shouldRejectChangingOwnStatus() {
    // given
    var admin = UserFixtures.admin();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));

    // when
    var result =
        changeUserStatusUseCase.execute(
            new ChangeUserStatusCommand(admin.getId(), UserStatus.BLOCKED));

    // then
    StepVerifier.create(result).expectError(ForbiddenOperationException.class).verify();
    verifyNoInteractions(userPort, authTokenPort);
  }

  @Test
  void shouldRejectUnknownUser() {
    // given
    var admin = UserFixtures.admin();
    var tenant = UserFixtures.tenant();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    when(userPort.findById(tenant.getId())).thenReturn(Mono.empty());

    // when
    var result =
        changeUserStatusUseCase.execute(
            new ChangeUserStatusCommand(tenant.getId(), UserStatus.BLOCKED));

    // then
    StepVerifier.create(result).expectError(UserNotFoundException.class).verify();
  }

  @Test
  void shouldNotBlockDisabledUser() {
    // given
    var admin = UserFixtures.admin();
    var disabled =
        User.reconstituteUser(
            new pe.com.peruapps.house_bills_be.domain.vo.Id("user-2"), "Ana", "Perez",
            new pe.com.peruapps.house_bills_be.domain.vo.Email("ana@mail.com"), "ana",
            new pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber("+51987654321"), "hash",
            pe.com.peruapps.house_bills_be.domain.enums.Role.TENANT, UserStatus.DISABLED);
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    when(userPort.findById(disabled.getId())).thenReturn(Mono.just(disabled));

    // when
    var result =
        changeUserStatusUseCase.execute(
            new ChangeUserStatusCommand(disabled.getId(), UserStatus.BLOCKED));

    // then
    StepVerifier.create(result).expectError(ForbiddenOperationException.class).verify();
    org.mockito.Mockito.verify(userPort, org.mockito.Mockito.never()).save(any());
    verifyNoInteractions(authTokenPort);
  }

  @Test
  void shouldRejectStatusThatCannotBeSetManually() {
    // given
    var admin = UserFixtures.admin();
    var tenant = UserFixtures.tenant();
    when(currentUserPort.getFromContext()).thenReturn(Mono.just(admin));
    when(userPort.findById(tenant.getId())).thenReturn(Mono.just(tenant));

    // when
    var result =
        changeUserStatusUseCase.execute(
            new ChangeUserStatusCommand(tenant.getId(), UserStatus.DISABLED));

    // then
    StepVerifier.create(result).expectError(ForbiddenOperationException.class).verify();
  }
}
