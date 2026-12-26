package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.RegisterReadingCommand;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import reactor.core.publisher.Mono;

public interface RegisterReadingUseCase {
  Mono<TenantBillMonthly> execute(RegisterReadingCommand command);
}
