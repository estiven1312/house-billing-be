package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.TenantBillMonthlyDocument;
import reactor.core.publisher.Flux;

public interface ReactiveTenantBillMonthlyRepository
    extends ReactiveMongoRepository<TenantBillMonthlyDocument, String> {

  Flux<TenantBillMonthlyDocument> findByBillMonthlyId(String billMonthlyId);

  Flux<TenantBillMonthlyDocument> findByTenantId(String tenantId);
}
