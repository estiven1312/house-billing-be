package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.LogoutCommand;
import reactor.core.publisher.Mono;

public interface LogoutUseCase {
  Mono<Void> execute(LogoutCommand command);
}
