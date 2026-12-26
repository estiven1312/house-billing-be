package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.EMAIL;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD_HASH;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.service.UsernameRules;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class CreateUserUseCaseImplTest {

  @Mock private UserPort userPort;
  @Mock private PasswordHasherPort passwordHasherPort;
  @Mock private UsernameAssigner usernameAssigner;

  private CreateUserUseCaseImpl createUserUseCase;

  @BeforeEach
  void setUp() {
    createUserUseCase = new CreateUserUseCaseImpl(userPort, passwordHasherPort, usernameAssigner, new UsernameRules());
  }

  private CreateUserCommand command(Optional<String> userName) {
    return new CreateUserCommand("Ana", "Perez", EMAIL, userName, "+51987654321", PASSWORD, Role.TENANT, Optional.empty());
  }

  @Test
  void shouldCreateActiveUserWithAGeneratedUsernameAndHashedPassword() {
    // given
    when(usernameAssigner.assign("Ana", "Perez", Optional.empty())).thenReturn(Mono.just("aperez-qx7k"));
    when(passwordHasherPort.hash(PASSWORD)).thenReturn(Mono.just(PASSWORD_HASH));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    // when / then
    StepVerifier.create(createUserUseCase.execute(command(Optional.empty())))
        .assertNext(user -> assertAll(
            () -> assertEquals("aperez-qx7k", user.getUserName()),
            () -> assertEquals(new Email(EMAIL), user.getEmail()),
            () -> assertEquals(PASSWORD_HASH, user.getPasswordHash()),
            () -> assertEquals(Role.TENANT, user.getRole()),
            () -> assertEquals(UserStatus.ACTIVE, user.getStatus())))
        .verifyComplete();
  }

  @Test
  void shouldAcceptAnEmailAnotherAccountAlreadyUses() {
    // given
    when(usernameAssigner.assign(anyString(), anyString(), any())).thenReturn(Mono.just("aperez-qx7k"));
    when(passwordHasherPort.hash(PASSWORD)).thenReturn(Mono.just(PASSWORD_HASH));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    // when / then
    StepVerifier.create(createUserUseCase.execute(command(Optional.empty()))).expectNextCount(1).verifyComplete();
    verify(userPort, never()).existsByEmail(any());
  }

  @Test
  void shouldRetryWithANewUsernameWhenAConcurrentAccountTookIt() {
    // given
    when(usernameAssigner.assign("Ana", "Perez", Optional.empty()))
        .thenReturn(Mono.just("aperez-qx7k"), Mono.just("aperez-qx7k-2"));
    when(passwordHasherPort.hash(PASSWORD)).thenReturn(Mono.just(PASSWORD_HASH));
    when(userPort.save(any()))
        .thenReturn(Mono.error(new UserAlreadyExistsException()))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    // when / then
    StepVerifier.create(createUserUseCase.execute(command(Optional.empty())))
        .assertNext(user -> assertEquals("aperez-qx7k-2", user.getUserName()))
        .verifyComplete();
    verify(userPort, times(2)).save(any(User.class));
  }

  @Test
  void shouldUseAGivenUsernameInLowercaseAndRejectItWhenTaken() {
    // given
    when(userPort.existsByUserName("admin")).thenReturn(Mono.just(false), Mono.just(true));
    when(passwordHasherPort.hash(PASSWORD)).thenReturn(Mono.just(PASSWORD_HASH));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

    // when / then
    StepVerifier.create(createUserUseCase.execute(command(Optional.of(" Admin "))))
        .assertNext(user -> assertEquals("admin", user.getUserName()))
        .verifyComplete();
    StepVerifier.create(createUserUseCase.execute(command(Optional.of("admin"))))
        .expectError(UserAlreadyExistsException.class)
        .verify();
    verifyNoInteractions(usernameAssigner);
  }

  @Test
  void shouldTakeTheUsernameLettersFromThePropertyWhenOneIsGiven() {
    // given
    var propertyId = new Id("ab12cd34-property");
    when(usernameAssigner.assign("Ana", "Perez", Optional.of(propertyId))).thenReturn(Mono.just("aperez-ab12"));
    when(passwordHasherPort.hash(PASSWORD)).thenReturn(Mono.just(PASSWORD_HASH));
    when(userPort.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    var command = new CreateUserCommand(
        "Ana", "Perez", EMAIL, Optional.empty(), "+51987654321", PASSWORD, Role.TENANT, Optional.of(propertyId));

    // when / then
    StepVerifier.create(createUserUseCase.execute(command))
        .assertNext(user -> assertEquals("aperez-ab12", user.getUserName()))
        .verifyComplete();
  }

  @Test
  void shouldRejectInvalidEmailBeforeAnyLookup() {
    // given
    var invalid = new CreateUserCommand("Ana", "Perez", "bad", Optional.empty(), "+51987654321", PASSWORD, Role.TENANT, Optional.empty());

    // when / then
    StepVerifier.create(createUserUseCase.execute(invalid)).expectError(IllegalArgumentException.class).verify();
    verifyNoInteractions(userPort, passwordHasherPort, usernameAssigner);
  }
}
