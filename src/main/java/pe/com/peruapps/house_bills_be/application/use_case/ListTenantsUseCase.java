package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;

public interface ListTenantsUseCase {
  Flux<TenantDetails> execute(Id propertyId);
}
