package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.application.command.CreateUserCommand;
import reactor.core.publisher.Mono;

public interface CreateUserUseCase {
  Mono<User> execute(CreateUserCommand command);
}
