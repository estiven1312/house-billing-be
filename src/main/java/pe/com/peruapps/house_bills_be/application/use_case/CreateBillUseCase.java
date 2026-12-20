package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.CreateBillCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import reactor.core.publisher.Mono;

public interface CreateBillUseCase {
  Mono<Bill> execute(CreateBillCommand command);
}
