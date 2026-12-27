package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;

public interface ListBillsUseCase {
  Flux<Bill> execute(Id propertyId, boolean includeDeleted);
}
