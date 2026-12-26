package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.ChangeUserStatusCommand;
import reactor.core.publisher.Mono;

public interface ChangeUserStatusUseCase {
  Mono<Void> execute(ChangeUserStatusCommand command);
}
