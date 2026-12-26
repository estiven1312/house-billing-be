package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.UpdateBillCommand;
import reactor.core.publisher.Mono;

public interface UpdateBillUseCase {
  Mono<UpdateBillResult> execute(UpdateBillCommand command);
}
