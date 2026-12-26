package pe.com.peruapps.house_bills_be.application.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.BootstrapAdminCommand;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.use_case.BootstrapAdminUseCase;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.Role;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;

/** Creates the first administrator; completes empty when an administrator already exists. */
@Service
@RequiredArgsConstructor
public class BootstrapAdminUseCaseImpl implements BootstrapAdminUseCase {

  private final UserPort userPort;
  private final CreateUserUseCase createUserUseCase;

  @Override
  public Mono<User> execute(BootstrapAdminCommand command) {
    return userPort
        .existsByRole(Role.ADMIN)
        .flatMap(adminExists -> adminExists ? Mono.<User>empty() : createAdmin(command));
  }

  private Mono<User> createAdmin(BootstrapAdminCommand command) {
    return createUserUseCase.execute(
        new CreateUserCommand(
            command.name(),
            command.lastName(),
            command.email(),
            Optional.of(command.userName()),
            command.phoneNumber(),
            command.password(),
            Role.ADMIN,
            Optional.empty()));
  }
}
