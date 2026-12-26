package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.UpdateTenantCommand;
import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import reactor.core.publisher.Mono;

public interface UpdateTenantUseCase {
  Mono<TenantDetails> execute(UpdateTenantCommand command);
}
