package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository;

import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillMonthlyDocument;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ReactiveBillMonthlyRepository
    extends ReactiveMongoRepository<BillMonthlyDocument, String> {

  Mono<BillMonthlyDocument> findByBillIdAndBillingPeriod(String billId, String billingPeriod);

  Flux<BillMonthlyDocument> findByBillIdOrderByBillingPeriodAsc(String billId);

  /** Billing periods from {@code from} to {@code to}, both inclusive ("yyyy-MM"). */
  @Query("{ 'billingPeriod': { '$gte': ?0, '$lte': ?1 } }")
  Flux<BillMonthlyDocument> findByBillingPeriodRange(String from, String to);
}
