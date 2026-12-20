package pe.com.peruapps.house_bills_be.infrastructure.input.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.use_case.StartNewBillingPeriodUseCase;
import reactor.core.publisher.Mono;

/** Input adapter: only triggers the use case; the business rule lives in the use case. */
@Slf4j
@Component
@RequiredArgsConstructor
public class MonthlyBillingPeriodScheduler {

  private final StartNewBillingPeriodUseCase startNewBillingPeriodUseCase;

  @Scheduled(cron = "${billing.monthly-period.cron}", zone = "${billing.zone}")
  public Mono<Void> openMonthlyPeriods() {
    return startNewBillingPeriodUseCase
        .executeForAllBills()
        .count()
        .doOnNext(count -> log.info("Monthly billing run finished: {} periods open", count))
        .then();
  }
}
