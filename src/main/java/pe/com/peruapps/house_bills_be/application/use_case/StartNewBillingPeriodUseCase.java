package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.command.StartNewBillingPeriodCommand;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface StartNewBillingPeriodUseCase {

  /** Opens the current month's period for one bill. Idempotent: returns the existing period. */
  Mono<BillMonthly> execute(StartNewBillingPeriodCommand command);

  /**
   * Opens the current month's period for every bill. A failure on one bill does not stop the
   * others.
   */
  Flux<BillMonthly> executeForAllBills();
}
