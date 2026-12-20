package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.ChangeUserStatusCommand;
import pe.com.peruapps.house_bills_be.application.port.AuthTokenPort;
import pe.com.peruapps.house_bills_be.application.use_case.ChangeUserStatusUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.UserStatus;
import pe.com.peruapps.house_bills_be.domain.exception.ForbiddenOperationException;
import pe.com.peruapps.house_bills_be.domain.exception.UserNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.UserPort;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ChangeUserStatusUseCaseImpl implements ChangeUserStatusUseCase {

  private final CurrentUserPort currentUserPort;
  private final UserPort userPort;
  private final AuthTokenPort authTokenPort;

  @Override
  public Mono<Void> execute(ChangeUserStatusCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(
            currentUser ->
                currentUser.getId().equals(command.userId())
                    ? Mono.<User>error(
                        new ForbiddenOperationException("Users cannot change their own status"))
                    : userPort
                        .findById(command.userId())
                        .switchIfEmpty(Mono.error(UserNotFoundException::new)))
        .flatMap(user -> changeStatus(user, command.status()));
  }

  private Mono<Void> changeStatus(User user, UserStatus status) {
    return switch (status) {
      case BLOCKED -> {
        user.block();
        yield userPort.save(user).then(Mono.defer(() -> authTokenPort.revokeAll(user.getId())));
      }
      case ACTIVE -> {
        user.unblock();
        yield userPort.save(user).then();
      }
      default ->
          Mono.error(new ForbiddenOperationException("Status " + status + " cannot be set"));
    };
  }
}
