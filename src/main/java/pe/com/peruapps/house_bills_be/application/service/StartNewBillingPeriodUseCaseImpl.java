package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.StartNewBillingPeriodCommand;
import pe.com.peruapps.house_bills_be.application.use_case.StartNewBillingPeriodUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.Property;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.BillPort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Map;

/**
 * Business rule: every bill gets a new billing period at the start of each month (triggered on the
 * 1st by a scheduler). The period is always the current month according to the injected {@link
 * Clock}, so the rule lives here and not in the entity.
 *
 * <p>A new period may be opened while the previous one is still open: on the 1st the previous
 * month's invoice usually has not arrived yet.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StartNewBillingPeriodUseCaseImpl implements StartNewBillingPeriodUseCase {

  private final BillMonthlyPort billMonthlyPort;
  private final BillPort billPort;
  private final TenantPort tenantPort;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final PropertyPort propertyPort;
  private final Clock clock;

  @Override
  public Mono<BillMonthly> execute(StartNewBillingPeriodCommand command) {
    YearMonth period = currentPeriod();
    return billPort
        .findById(command.billId())
        .filter(bill -> !bill.isDeleted())
        .switchIfEmpty(Mono.error(new IllegalArgumentException("Bill not found")))
        .flatMap(bill -> openPeriod(bill, period));
  }

  @Override
  public Flux<BillMonthly> executeForAllBills() {
    YearMonth period = currentPeriod(); // same period for every bill, even if the run crosses midnight
    return billPort
        .findAllNotDeleted()
        .filterWhen(this::isPropertyOpenForBilling)
        .concatMap(
            bill ->
                openPeriod(bill, period)
                    .onErrorResume(
                        e -> {
                          log.error(
                              "Could not open period {} for bill {}",
                              period,
                              bill.getId().value(),
                              e);
                          return Mono.empty();
                        }));
  }

  /** An inactive or deleted property (or a missing one) opens no new period. */
  private Mono<Boolean> isPropertyOpenForBilling(Bill bill) {
    return propertyPort
        .findById(bill.getPropertyId())
        .map(Property::isOpenForBilling)
        .defaultIfEmpty(Boolean.FALSE);
  }

  private YearMonth currentPeriod() {
    return YearMonth.now(clock);
  }

  /** Idempotent: if the period already exists it is returned instead of creating a duplicate. */
  private Mono<BillMonthly> openPeriod(Bill bill, YearMonth period) {
    return billMonthlyPort
        .findByBillIdAndBillingPeriod(bill.getId(), period)
        .switchIfEmpty(
            Mono.defer(
                () ->
                    previousReadingsByTenant(bill, period.minusMonths(1))
                        .flatMap(previous -> createWithTenants(bill, period, previous))));
  }

  private Mono<Map<Id, TenantBillMonthly>> previousReadingsByTenant(
      Bill bill, YearMonth previousPeriod) {
    return billMonthlyPort
        .findByBillIdAndBillingPeriod(bill.getId(), previousPeriod)
        .flatMap(
            previous ->
                tenantBillMonthlyPort
                    .findByBillMonthlyId(previous.getId())
                    .collectMap(TenantBillMonthly::getTenantId))
        .defaultIfEmpty(Map.of());
  }

  private Mono<BillMonthly> createWithTenants(
      Bill bill, YearMonth period, Map<Id, TenantBillMonthly> previousByTenantId) {
    return billMonthlyPort
        .save(BillMonthly.create(bill, period))
        .flatMap(
            newBillMonthly ->
                tenantPort
                    .findByPropertyId(bill.getPropertyId())
                    .filter(Tenant::getIsActive)
                    .concatMap(
                        tenant ->
                            tenantBillMonthlyPort.save(
                                openTenantBill(
                                    newBillMonthly, tenant, previousByTenantId.get(tenant.getId()))))
                    .then(Mono.just(newBillMonthly)));
  }

  /**
   * The previous reading is the previous period's current reading, and keeps following it while
   * that reading arrives or changes (BUG-002). A tenant without a previous period starts from an
   * opening reading (0 until contracts carry opening readings, feature 18) that never follows.
   */
  private TenantBillMonthly openTenantBill(
      BillMonthly billMonthly, Tenant tenant, TenantBillMonthly previous) {
    var tenantBill =
        TenantBillMonthly.create(
            billMonthly.getId(),
            tenant.getId(),
            previous == null ? BigDecimal.ZERO : previous.getCurrentMonthMeasure(),
            BigDecimal.ZERO,
            null,
            null,
            null,
            null,
            billMonthly.getItemsToCharge());
    if (previous == null) {
      tenantBill.markPreviousReadingAsOpening();
    }
    return tenantBill;
  }
}
