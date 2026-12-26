package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.RegisterReadingCommand;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterReadingUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.exception.BillingPeriodClosedException;
import pe.com.peruapps.house_bills_be.domain.port.BillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import reactor.core.publisher.Mono;

/**
 * Business rules: a tenant sends or corrects the reading of their own bill while its billing
 * period is not COMPLETED, even after the calendar month ended. The next month's period of the
 * same bill, when it is open, takes this reading as its previous reading (BUG-002), unless its
 * previous reading is an opening or manual one.
 */
@Service
@RequiredArgsConstructor
public class RegisterReadingUseCaseImpl implements RegisterReadingUseCase {

  private final CurrentUserPort currentUserPort;
  private final OwnedTenantBillFinder ownedTenantBillFinder;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final BillMonthlyPort billMonthlyPort;

  @Override
  public Mono<TenantBillMonthly> execute(RegisterReadingCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> ownedTenantBillFinder.find(command.tenantBillMonthlyId(), user.getId()))
        .flatMap(
            bill ->
                openPeriodOf(bill)
                    .flatMap(
                        period -> {
                          bill.registerCurrentMonthMeasure(command.reading());
                          return tenantBillMonthlyPort
                              .save(bill)
                              .flatMap(saved -> followInNextPeriod(saved, period).thenReturn(saved));
                        }));
  }

  private Mono<BillMonthly> openPeriodOf(TenantBillMonthly bill) {
    return billMonthlyPort
        .findById(bill.getBillMonthlyId())
        .switchIfEmpty(Mono.error(() -> new IllegalStateException("Billing period not found")))
        .filter(period -> !period.isClosed())
        .switchIfEmpty(Mono.error(BillingPeriodClosedException::new));
  }

  private Mono<Void> followInNextPeriod(TenantBillMonthly bill, BillMonthly period) {
    return billMonthlyPort
        .findByBillIdAndBillingPeriod(period.getBillId(), period.getBillingPeriod().plusMonths(1))
        .filter(next -> !next.isClosed())
        .flatMapMany(next -> tenantBillMonthlyPort.findByBillMonthlyId(next.getId()))
        .filter(next -> next.getTenantId().equals(bill.getTenantId()))
        .filter(next -> next.followPreviousPeriodReading(bill.getCurrentMonthMeasure()))
        .concatMap(tenantBillMonthlyPort::save)
        .then();
  }
}
