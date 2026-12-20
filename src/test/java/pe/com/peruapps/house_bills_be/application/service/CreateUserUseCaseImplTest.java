package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.EMAIL;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD_HASH;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class CreateUserUseCaseImplTest {

  @Mock private UserPort userPort;
  @Mock private PasswordHasherPort passwordHasherPort;
  @InjectMocks private CreateUserUseCaseImpl createUserUseCase;

  private final CreateUserCommand command =
      new CreateUserCommand("Ana", "Perez", EMAIL, "ana", "+51987654321", PASSWORD, Role.TENANT);

  @Test
  void shouldCreateActiveUserWithHashedPassword() {
    // given
    when(userPort.existsByEmail(new Email(EMAIL))).thenReturn(Mono.just(false));
    when(passwordHasherPort.hash(PASSWORD)).thenReturn(Mono.just(PASSWORD_HASH));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    // when
    var result = createUserUseCase.execute(command);

    // then
    StepVerifier.create(result)
        .assertNext(
            user ->
                assertAll(
                    () -> assertEquals(new Email(EMAIL), user.getEmail()),
                    () -> assertEquals(PASSWORD_HASH, user.getPasswordHash()),
                    () -> assertEquals(Role.TENANT, user.getRole()),
                    () -> assertEquals(UserStatus.ACTIVE, user.getStatus())))
        .verifyComplete();
  }

  @Test
  void shouldRejectDuplicateEmail() {
    // given
    when(userPort.existsByEmail(new Email(EMAIL))).thenReturn(Mono.just(true));

    // when
    var result = createUserUseCase.execute(command);

    // then
    StepVerifier.create(result).expectError(UserAlreadyExistsException.class).verify();
    verifyNoInteractions(passwordHasherPort);
  }

  @Test
  void shouldRejectInvalidEmailBeforeAnyLookup() {
    // given
    var invalid =
        new CreateUserCommand("Ana", "Perez", "bad", "ana", "+51987654321", PASSWORD, Role.TENANT);

    // when
    var result = createUserUseCase.execute(invalid);

    // then
    StepVerifier.create(result).expectError(IllegalArgumentException.class).verify();
    verifyNoInteractions(userPort, passwordHasherPort);
  }
}
