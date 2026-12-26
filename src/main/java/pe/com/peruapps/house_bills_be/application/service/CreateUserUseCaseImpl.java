package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import pe.com.peruapps.house_bills_be.application.port.PasswordHasherPort;
import pe.com.peruapps.house_bills_be.application.use_case.CreateUserUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.UserAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import pe.com.peruapps.house_bills_be.domain.vo.Email;
import pe.com.peruapps.house_bills_be.domain.vo.PhoneNumber;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class CreateUserUseCaseImpl implements CreateUserUseCase {

  private final UserPort userPort;
  private final PasswordHasherPort passwordHasherPort;

  @Override
  public Mono<User> execute(CreateUserCommand command) {
    return Mono.fromCallable(() -> new Email(command.email()))
        .flatMap(
            email ->
                userPort
                    .existsByEmail(email)
                    .flatMap(
                        exists ->
                            exists
                                ? Mono.<User>error(new UserAlreadyExistsException())
                                : createUser(command, email)));
  }

  private Mono<User> createUser(CreateUserCommand command, Email email) {
    return passwordHasherPort
        .hash(command.password())
        .map(
            passwordHash ->
                User.createUser(
                    command.name(),
                    command.lastName(),
                    email,
                    command.userName(),
                    new PhoneNumber(command.phoneNumber()),
                    passwordHash,
                    command.role()))
        .flatMap(userPort::save);
  }
}
