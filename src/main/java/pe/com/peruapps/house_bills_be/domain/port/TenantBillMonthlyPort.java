package pe.com.peruapps.house_bills_be.domain.port;

import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface TenantBillMonthlyPort {
    Mono<TenantBillMonthly> save(TenantBillMonthly tenantBillMonthly);
    Mono<TenantBillMonthly> findById(Id id);
    Flux<TenantBillMonthly> findByBillMonthlyId(Id billMonthlyId);

    /** Every monthly bill of one tenancy, in no particular order. */
    Flux<TenantBillMonthly> findByTenantId(Id tenantId);
}
