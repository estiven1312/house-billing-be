package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveBillMonthlyRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class BillMonthlyPersistenceAdapter implements BillMonthlyPort {

  private static final String FIRST_MONTH = "0000-01";
  private static final String LAST_MONTH = "9999-12";

  private final ReactiveBillMonthlyRepository repository;
  private final BillMonthlyDocumentMapper mapper;

  @Override
  public Mono<BillMonthly> findById(Id id) {
    return repository.findById(id.value()).map(mapper::toDomain);
  }

  /** The unique (billId, billingPeriod) index turns a second period of the same month into an error. */
  @Override
  public Mono<BillMonthly> save(BillMonthly bill) {
    return repository
        .save(mapper.toDocument(bill))
        .map(mapper::toDomain)
        .onErrorMap(DuplicateKeyException.class, _ -> new BillingPeriodAlreadyExistsException());
  }

  @Override
  public Mono<BillMonthly> findByBillIdAndBillingPeriod(Id billId, YearMonth billingPeriod) {
    return repository
        .findByBillIdAndBillingPeriod(billId.value(), mapper.toText(billingPeriod))
        .map(mapper::toDomain);
  }

  @Override
  public Flux<BillMonthly> findByBillId(Id billId) {
    return repository.findByBillIdOrderByBillingPeriodAsc(billId.value()).map(mapper::toDomain);
  }

  @Override
  public Mono<Void> deleteById(Id id) {
    return repository.deleteById(id.value());
  }

  /** A null bound or status means no restriction on it. */
  @Override
  public Flux<BillMonthly> search(
      YearMonth from, YearMonth to, PaymentStatus paymentStatus, BillStatus status) {
    String fromText = from == null ? FIRST_MONTH : mapper.toText(from);
    String toText = to == null ? LAST_MONTH : mapper.toText(to);
    return repository
        .findByBillingPeriodRange(fromText, toText)
        .map(mapper::toDomain)
        .filter(bill -> paymentStatus == null || bill.getPaymentStatus() == paymentStatus)
        .filter(bill -> status == null || bill.getBillStatus() == status);
  }
}
