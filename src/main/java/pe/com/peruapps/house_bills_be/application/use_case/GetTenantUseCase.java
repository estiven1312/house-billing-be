package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.result.TenantDetails;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

public interface GetTenantUseCase {
  Mono<TenantDetails> execute(Id propertyId, Id tenantId);
}
