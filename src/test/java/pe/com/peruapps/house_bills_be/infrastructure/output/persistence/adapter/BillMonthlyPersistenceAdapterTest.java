package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthlyItem;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodAlreadyExistsException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillMonthlyDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveBillMonthlyRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class BillMonthlyPersistenceAdapterTest {

  @Mock private ReactiveBillMonthlyRepository repository;

  private BillMonthlyPersistenceAdapter adapter() {
    return new BillMonthlyPersistenceAdapter(repository, new BillMonthlyDocumentMapper());
  }

  private BillMonthlyDocument document(String id, String period, String status, String payment) {
    return new BillMonthlyDocument(
        id, "bill-1", period, "Water bill",
        List.of(new BillMonthlyDocument.Item("item-1", "GENERAL", "FIXED", BigDecimal.ONE)),
        BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.ZERO, BigDecimal.ZERO, status, payment, null, null);
  }

  private BillMonthly billMonthly() {
    return BillMonthly.reconstitute(
        new Id("bm-1"), new Id("bill-1"), YearMonth.of(2027, 1), "Water bill",
        List.of(BillMonthlyItem.reconstitute(new Id("item-1"), ChargeType.GENERAL, FeeMode.FIXED, BigDecimal.ONE)),
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BillStatus.IN_PROGRESS, PaymentStatus.NOT_PAYED, null, null);
  }

  @Test
  void findsTheBillingPeriodByItsMonthText() {
    // given
    when(repository.findByBillIdAndBillingPeriod("bill-1", "2027-01"))
        .thenReturn(Mono.just(document("bm-1", "2027-01", "IN_PROGRESS", "NOT_PAYED")));

    // when / then
    StepVerifier.create(
            adapter().findByBillIdAndBillingPeriod(new Id("bill-1"), YearMonth.of(2027, 1)))
        .expectNextMatches(bill -> bill.getBillingPeriod().equals(YearMonth.of(2027, 1)))
        .verifyComplete();
  }

  @Test
  void aDuplicateBillingPeriodIsADomainError() {
    // given
    when(repository.save(any(BillMonthlyDocument.class)))
        .thenReturn(Mono.error(new DuplicateKeyException("E11000")));

    // when / then
    StepVerifier.create(adapter().save(billMonthly()))
        .expectError(BillingPeriodAlreadyExistsException.class)
        .verify();
  }

  @Test
  void searchKeepsOnlyTheRequestedStatuses() {
    // given
    when(repository.findByBillingPeriodRange("2027-01", "2027-03"))
        .thenReturn(
            Flux.just(
                document("bm-1", "2027-01", "FULFILLED", "PAYED"),
                document("bm-2", "2027-02", "FULFILLED", "NOT_PAYED"),
                document("bm-3", "2027-03", "IN_PROGRESS", "PAYED")));

    // when / then
    StepVerifier.create(
            adapter()
                .search(
                    YearMonth.of(2027, 1),
                    YearMonth.of(2027, 3),
                    PaymentStatus.PAYED,
                    BillStatus.FULFILLED))
        .expectNextMatches(bill -> bill.getId().equals(new Id("bm-1")))
        .verifyComplete();
  }

  @Test
  void searchWithoutFiltersHasOpenBounds() {
    // given
    when(repository.findByBillingPeriodRange("0000-01", "9999-12"))
        .thenReturn(Flux.just(document("bm-1", "2027-01", "IN_PROGRESS", "NOT_PAYED")));

    // when / then
    StepVerifier.create(adapter().search(null, null, null, null))
        .expectNextCount(1)
        .verifyComplete();
  }

  @Test
  void deleteByIdDeletesTheDocument() {
    // given
    when(repository.deleteById("bm-1")).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(adapter().deleteById(new Id("bm-1"))).verifyComplete();
  }
}
