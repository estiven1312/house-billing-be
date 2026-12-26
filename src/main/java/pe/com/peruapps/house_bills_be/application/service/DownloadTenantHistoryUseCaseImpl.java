package pe.com.peruapps.house_bills_be.application.service;

import java.util.Comparator;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.query.DownloadTenantHistoryQuery;
import pe.com.peruapps.house_bills_be.application.query.TenantHistoryEntry;
import pe.com.peruapps.house_bills_be.application.use_case.DownloadTenantHistoryUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.TenantBillStatus;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Business rules: a tenant reads only their own history. The bills of every tenancy of the
 * logged-in user are included (CurrentUserPort -> Tenant.userId), never another tenant's. The fee
 * is the final fee when the tenant bill has one, else the calculated fee when it is not zero.
 */
@Service
@RequiredArgsConstructor
public class DownloadTenantHistoryUseCaseImpl implements DownloadTenantHistoryUseCase {

  private static final Comparator<TenantHistoryEntry> BY_MONTH_THEN_NAME =
      Comparator.comparing(TenantHistoryEntry::billingPeriod)
          .thenComparing(entry -> Objects.requireNonNullElse(entry.billName(), ""));

  private final CurrentUserPort currentUserPort;
  private final TenantPort tenantPort;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final BillMonthlyPort billMonthlyPort;

  @Override
  public Flux<TenantHistoryEntry> execute(DownloadTenantHistoryQuery query) {
    return currentUserPort
        .getFromContext()
        .flatMapMany(user -> tenantPort.findByUserId(user.getId()))
        .concatMap(tenant -> tenantBillMonthlyPort.findByTenantId(tenant.getId()))
        .concatMap(bill -> toEntry(bill, query))
        .collectList()
        .flatMapMany(entries -> Flux.fromIterable(entries.stream().sorted(BY_MONTH_THEN_NAME).toList()));
  }

  private Mono<TenantHistoryEntry> toEntry(TenantBillMonthly bill, DownloadTenantHistoryQuery query) {
    return billMonthlyPort
        .findById(bill.getBillMonthlyId())
        .filter(period -> query.includes(period.getBillingPeriod()))
        .map(period -> toEntry(bill, period));
  }

  private TenantHistoryEntry toEntry(TenantBillMonthly bill, BillMonthly period) {
    var readingSent = bill.getStatus() == TenantBillStatus.FULFILLED;
    var fee = bill.getFinalTotalFee();
    if (fee == null && bill.getCalculatedFee().signum() != 0) {
      fee = bill.getCalculatedFee();
    }
    return new TenantHistoryEntry(
        period.getBillingPeriod(),
        period.getName(),
        bill.getLastMonthMeasure(),
        readingSent ? bill.getCurrentMonthMeasure() : null,
        readingSent ? bill.getConsumption() : null,
        fee,
        period.isClosed(),
        bill.isPaid(),
        bill.getPaidAt());
  }
}
