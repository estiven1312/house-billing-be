package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

public interface DeleteBillUseCase {
  Mono<Void> execute(Id propertyId, Id billId);
}
