package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.RegisterTenantCommand;
import pe.com.peruapps.house_bills_be.application.result.RegisteredTenant;
import reactor.core.publisher.Mono;

public interface RegisterTenantUseCase {
  Mono<RegisteredTenant> execute(RegisterTenantCommand command);
}
