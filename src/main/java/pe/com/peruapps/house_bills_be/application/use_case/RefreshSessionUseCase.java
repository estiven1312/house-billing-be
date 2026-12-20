package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.result.AuthTokens;
import pe.com.peruapps.house_bills_be.application.command.RefreshSessionCommand;
import reactor.core.publisher.Mono;

public interface RefreshSessionUseCase {
  Mono<AuthTokens> execute(RefreshSessionCommand command);
}
