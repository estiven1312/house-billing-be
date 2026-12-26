package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.EMAIL;
import static pe.com.peruapps.house_bills_be.application.service.UserFixtures.PASSWORD;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.BootstrapAdminCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class BootstrapAdminUseCaseImplTest {

  @Mock private UserPort userPort;
  @Mock private CreateUserUseCase createUserUseCase;
  @InjectMocks private BootstrapAdminUseCaseImpl bootstrapAdminUseCase;

  private final BootstrapAdminCommand command =
      new BootstrapAdminCommand("Ana", "Perez", EMAIL, "ana", "+51987654321", PASSWORD);

  @Test
  void shouldCreateAdminWhenNoneExists() {
    // given
    var admin = UserFixtures.admin();
    when(userPort.existsByRole(Role.ADMIN)).thenReturn(Mono.just(false));
    var created = ArgumentCaptor.forClass(CreateUserCommand.class);
    when(createUserUseCase.execute(created.capture())).thenReturn(Mono.just(admin));

    // when
    var result = bootstrapAdminUseCase.execute(command);

    // then
    StepVerifier.create(result).expectNext(admin).verifyComplete();
    assertEquals(Role.ADMIN, created.getValue().role());
    assertEquals(java.util.Optional.of("ana"), created.getValue().userName());
    assertEquals(java.util.Optional.empty(), created.getValue().propertyId());
  }

  @Test
  void shouldSkipWhenAnAdminAlreadyExists() {
    // given
    when(userPort.existsByRole(Role.ADMIN)).thenReturn(Mono.just(true));

    // when
    var result = bootstrapAdminUseCase.execute(command);

    // then
    StepVerifier.create(result).verifyComplete();
    verifyNoInteractions(createUserUseCase);
  }
}
