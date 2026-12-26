package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import java.time.YearMonth;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.NotImplementedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class BillMonthlyPersistenceAdapter implements BillMonthlyPort {

  @Override
  public Mono<BillMonthly> findById(Id id) {
    return Mono.error(new NotImplementedException("BillMonthlyPort.findById"));
  }

  @Override
  public Mono<BillMonthly> save(BillMonthly bill) {
    return Mono.error(new NotImplementedException("BillMonthlyPort.save"));
  }

  @Override
  public Mono<BillMonthly> findByBillIdAndBillingPeriod(Id billId, YearMonth billingPeriod) {
    return Mono.error(new NotImplementedException("BillMonthlyPort.findByBillIdAndBillingPeriod"));
  }

  @Override
  public Mono<Void> deleteById(Id id) {
    return Mono.error(new NotImplementedException("BillMonthlyPort.deleteById"));
  }

  @Override
  public Flux<BillMonthly> search(
      YearMonth from, YearMonth to, PaymentStatus paymentStatus, BillStatus status) {
    return Flux.error(new NotImplementedException("BillMonthlyPort.search"));
  }
}
