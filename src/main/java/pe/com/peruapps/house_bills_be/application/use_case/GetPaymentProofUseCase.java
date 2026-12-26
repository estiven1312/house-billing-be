package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;

public interface GetPaymentProofUseCase {
  Mono<StoredFile> execute(Id tenantBillMonthlyId);
}
