package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.command.LoginCommand;
import reactor.core.publisher.Mono;

public interface LoginUseCase {
  Mono<AuthTokens> execute(LoginCommand command);
}
