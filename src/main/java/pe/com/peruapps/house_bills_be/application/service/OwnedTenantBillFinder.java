package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * Finds a tenant bill that belongs to the given user. A missing bill and another tenant's bill
 * give the same {@link TenantBillNotFoundException}, so ids cannot be probed.
 */
@Component
@RequiredArgsConstructor
public class OwnedTenantBillFinder {

  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final TenantPort tenantPort;

  public Mono<TenantBillMonthly> find(Id tenantBillMonthlyId, Id userId) {
    return tenantBillMonthlyPort
        .findById(tenantBillMonthlyId)
        .filterWhen(
            bill ->
                tenantPort
                    .findById(bill.getTenantId())
                    .map(tenant -> tenant.getUserId().equals(userId))
                    .defaultIfEmpty(false))
        .switchIfEmpty(Mono.error(TenantBillNotFoundException::new));
  }
}
