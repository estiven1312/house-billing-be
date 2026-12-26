package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.command.StartNewBillingPeriodCommand;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.enums.PreviousReadingSource;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class StartNewBillingPeriodUseCaseImplTest {

  private static final YearMonth JANUARY = YearMonth.of(2027, 1);

  @Mock private BillMonthlyPort billMonthlyPort;
  @Mock private BillPort billPort;
  @Mock private TenantPort tenantPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private PropertyPort propertyPort;

  private StartNewBillingPeriodUseCaseImpl useCase;
  private Bill bill;
  private Tenant tenant;

  @BeforeEach
  void setUp() {
    useCase =
        new StartNewBillingPeriodUseCaseImpl(
            billMonthlyPort,
            billPort,
            tenantPort,
            tenantBillMonthlyPort,
            propertyPort,
            Clock.fixed(Instant.parse("2027-01-01T06:00:00Z"), ZoneOffset.UTC));
    bill =
        Bill.create(
            new Id("property-1"),
            "Electricity",
            "Monthly electricity",
            new BillType("Electricity", "Power", "kWh"),
            List.of(
                BillItem.create(
                    "Energy", "kWh", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("0.85"))));
    tenant =
        Tenant.createTenant(
            new Id("property-1"), new Id("user-1"), true, LocalDate.of(2026, 1, 1), null, "12345678",
            TypeIdentifierDocument.PASSPORT);
    when(billPort.findById(bill.getId())).thenReturn(Mono.just(bill));
    when(billMonthlyPort.findByBillIdAndBillingPeriod(bill.getId(), JANUARY)).thenReturn(Mono.empty());
    when(billMonthlyPort.save(any(BillMonthly.class))).thenAnswer(call -> Mono.just(call.getArgument(0)));
    when(tenantPort.findByPropertyId(new Id("property-1"))).thenReturn(Flux.just(tenant));
    when(tenantBillMonthlyPort.save(any(TenantBillMonthly.class)))
        .thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private TenantBillMonthly savedTenantBill() {
    var saved = ArgumentCaptor.forClass(TenantBillMonthly.class);
    verify(tenantBillMonthlyPort).save(saved.capture());
    return saved.getValue();
  }

  @Test
  void aTenantWithAPreviousPeriodFollowsItsClosingReading() {
    // given
    var december = BillMonthly.create(bill, JANUARY.minusMonths(1));
    var decemberTenantBill =
        TenantBillMonthly.create(
            december.getId(), tenant.getId(), new BigDecimal("4000"), null, null, null, null, null,
            List.of());
    decemberTenantBill.registerCurrentMonthMeasure(new BigDecimal("4100"));
    when(billMonthlyPort.findByBillIdAndBillingPeriod(bill.getId(), JANUARY.minusMonths(1)))
        .thenReturn(Mono.just(december));
    when(tenantBillMonthlyPort.findByBillMonthlyId(december.getId()))
        .thenReturn(Flux.just(decemberTenantBill));

    // when
    StepVerifier.create(useCase.execute(new StartNewBillingPeriodCommand(bill.getId())))
        .expectNextCount(1)
        .verifyComplete();

    // then
    var january = savedTenantBill();
    assertAll(
        () -> assertEquals(new BigDecimal("4100"), january.getLastMonthMeasure()),
        () -> assertEquals(PreviousReadingSource.PREVIOUS_PERIOD, january.getPreviousReadingSource()));
  }

  @Test
  void aTenantWithoutAPreviousPeriodStartsFromAnOpeningReading() {
    // given
    when(billMonthlyPort.findByBillIdAndBillingPeriod(bill.getId(), JANUARY.minusMonths(1)))
        .thenReturn(Mono.empty());

    // when
    StepVerifier.create(useCase.execute(new StartNewBillingPeriodCommand(bill.getId())))
        .expectNextCount(1)
        .verifyComplete();

    // then
    var january = savedTenantBill();
    assertAll(
        () -> assertEquals(BigDecimal.ZERO, january.getLastMonthMeasure()),
        () -> assertEquals(PreviousReadingSource.OPENING, january.getPreviousReadingSource()));
  }
}
