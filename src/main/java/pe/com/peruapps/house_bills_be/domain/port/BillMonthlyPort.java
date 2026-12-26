package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;
import pe.com.peruapps.house_bills_be.domain.enums.BillStatus;
import pe.com.peruapps.house_bills_be.domain.enums.PaymentStatus;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.YearMonth;

public interface BillMonthlyPort {
    Mono<BillMonthly> findById(Id id);
    Mono<BillMonthly> save(BillMonthly bill);

    /**
     * Finds the billing period of a bill. Adapters must back (billId, billingPeriod) with a unique
     * index so concurrent/repeated creations cannot produce duplicates.
     */
    Mono<BillMonthly> findByBillIdAndBillingPeriod(Id billId, YearMonth billingPeriod);

    /** Every billing period of a bill, oldest first. */
    Flux<BillMonthly> findByBillId(Id billId);

    Mono<Void> deleteById(Id id);
    Flux<BillMonthly> search(YearMonth from, YearMonth to, PaymentStatus paymentStatus, BillStatus status);
}
