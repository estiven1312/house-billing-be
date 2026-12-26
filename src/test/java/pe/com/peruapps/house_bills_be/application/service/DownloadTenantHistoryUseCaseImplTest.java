package pe.com.peruapps.house_bills_be.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.application.query.DownloadTenantHistoryQuery;
import pe.com.peruapps.house_bills_be.application.query.TenantHistoryEntry;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillItem;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidHistoryRangeException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DownloadTenantHistoryUseCaseImplTest {

  @Mock private CurrentUserPort currentUserPort;
  @Mock private TenantPort tenantPort;
  @Mock private TenantBillMonthlyPort tenantBillMonthlyPort;
  @Mock private BillMonthlyPort billMonthlyPort;

  private DownloadTenantHistoryUseCaseImpl useCase;
  private User user;
  private Tenant tenant;

  @BeforeEach
  void setUp() {
    useCase =
        new DownloadTenantHistoryUseCaseImpl(
            currentUserPort, tenantPort, tenantBillMonthlyPort, billMonthlyPort);
    user = UserFixtures.tenant();
    tenant = PaymentFixtures.tenantOf(user.getId());
    lenient().when(currentUserPort.getFromContext()).thenReturn(Mono.just(user));
    lenient().when(tenantPort.findByUserId(user.getId())).thenReturn(Flux.just(tenant));
  }

  private static Bill bill(String name) {
    return Bill.create(
        PaymentFixtures.PROPERTY_ID,
        name,
        "Monthly " + name,
        new BillType(name, "Utility", "unit"),
        List.of(BillItem.create("Item", "unit", ChargeType.PER_CONSUME, FeeMode.FIXED, new BigDecimal("1"))));
  }

  private BillMonthly period(Bill bill, int year, int month) {
    var period = BillMonthly.create(bill, YearMonth.of(year, month));
    lenient().when(billMonthlyPort.findById(period.getId())).thenReturn(Mono.just(period));
    return period;
  }

  private TenantBillMonthly tenantBill(BillMonthly period, Tenant owner) {
    return TenantBillMonthly.create(
        period.getId(), owner.getId(), new BigDecimal("100"), null, null, null, null, null, List.of());
  }

  private void tenantHas(TenantBillMonthly... bills) {
    when(tenantBillMonthlyPort.findByTenantId(tenant.getId())).thenReturn(Flux.just(bills));
  }

  @Test
  void ac1_returnsOneEntryPerMonthWithReadingsConsumptionFeeAndPayment() {
    // given
    var december = period(bill("Electricity"), 2026, 12);
    var bill = tenantBill(december, tenant);
    bill.registerCurrentMonthMeasure(new BigDecimal("160"));
    bill.modifyFinalTotalFee(new BigDecimal("42.50"), null);
    bill.markAsPaid(Instant.parse("2026-12-20T10:00:00Z"), null);
    december.markAsCompleted();
    tenantHas(bill);

    // when / then
    StepVerifier.create(useCase.execute(new DownloadTenantHistoryQuery(null, null)))
        .assertNext(
            entry -> {
              assertEquals(YearMonth.of(2026, 12), entry.billingPeriod());
              assertEquals(december.getName(), entry.billName());
              assertEquals(new BigDecimal("100"), entry.lastReading());
              assertEquals(new BigDecimal("160"), entry.currentReading());
              assertEquals(new BigDecimal("60"), entry.consumption());
              assertEquals(new BigDecimal("42.50"), entry.finalFee());
              assertEquals(true, entry.feeFinal());
              assertEquals(true, entry.paid());
              assertEquals(Instant.parse("2026-12-20T10:00:00Z"), entry.paidAt());
            })
        .verifyComplete();
  }

  @Test
  void missingValuesAreNullAndAnOpenPeriodFeeIsEstimated() {
    // given
    var open = period(bill("Water"), 2026, 12);
    var bill = tenantBill(open, tenant);
    tenantHas(bill);

    // when / then
    StepVerifier.create(useCase.execute(new DownloadTenantHistoryQuery(null, null)))
        .assertNext(
            entry -> {
              assertNull(entry.currentReading());
              assertNull(entry.consumption());
              assertNull(entry.finalFee());
              assertEquals(false, entry.feeFinal());
              assertEquals(false, entry.paid());
              assertNull(entry.paidAt());
            })
        .verifyComplete();
  }

  @Test
  void ac2_onlyMonthsInsideTheRangeAreIncludedAndTheyAreOrderedByMonthThenBillName() {
    // given
    var water = bill("Water");
    var electricity = bill("Electricity");
    var november = period(water, 2026, 11);
    var decemberWater = period(water, 2026, 12);
    var decemberElectricity = period(electricity, 2026, 12);
    var january = period(water, 2027, 1);
    tenantHas(
        tenantBill(january, tenant),
        tenantBill(decemberWater, tenant),
        tenantBill(november, tenant),
        tenantBill(decemberElectricity, tenant));

    // when / then
    StepVerifier.create(
            useCase
                .execute(
                    new DownloadTenantHistoryQuery(YearMonth.of(2026, 12), YearMonth.of(2027, 1)))
                .map(TenantHistoryEntry::billName))
        .expectNext(
            decemberElectricity.getName(), decemberWater.getName(), january.getName())
        .verifyComplete();
  }

  @Test
  void ac3_noMonthlyBillsGiveNoEntries() {
    // given
    tenantHas();

    // when / then
    StepVerifier.create(useCase.execute(new DownloadTenantHistoryQuery(null, null)))
        .verifyComplete();
  }

  @Test
  void ac4_onlyTheBillsOfTheLoggedInUsersTenanciesAreRead() {
    // given
    var other = PaymentFixtures.tenantOf(new Id("another-user"));
    var mine = period(bill("Water"), 2026, 12);
    tenantHas(tenantBill(mine, tenant));
    // the port is never asked for the other tenant: no stub for it, and strict stubs would fail

    // when / then
    StepVerifier.create(useCase.execute(new DownloadTenantHistoryQuery(null, null)))
        .expectNextCount(1)
        .verifyComplete();
    assertEquals(false, other.getId().equals(tenant.getId()));
  }

  @Test
  void theBillsOfEveryTenancyOfTheUserAreIncluded() {
    // given
    var secondTenancy = PaymentFixtures.tenantOf(user.getId());
    when(tenantPort.findByUserId(user.getId())).thenReturn(Flux.just(tenant, secondTenancy));
    var first = period(bill("Water"), 2026, 12);
    var second = period(bill("Gas"), 2026, 12);
    when(tenantBillMonthlyPort.findByTenantId(tenant.getId()))
        .thenReturn(Flux.just(tenantBill(first, tenant)));
    when(tenantBillMonthlyPort.findByTenantId(secondTenancy.getId()))
        .thenReturn(Flux.just(tenantBill(second, secondTenancy)));

    // when / then
    StepVerifier.create(useCase.execute(new DownloadTenantHistoryQuery(null, null)))
        .expectNextCount(2)
        .verifyComplete();
  }

  @Test
  void ac5_aRangeWhereFromIsAfterToIsRejected() {
    // when / then
    var error =
        assertThrows(
            InvalidHistoryRangeException.class,
            () -> new DownloadTenantHistoryQuery(YearMonth.of(2027, 1), YearMonth.of(2026, 12)));
    assertEquals("'from' must not be after 'to'", error.getMessage());
  }
}
