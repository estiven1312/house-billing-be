package pe.com.peruapps.house_bills_be.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.use_case.GetPaymentProofUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.Tenant;
import pe.com.peruapps.house_bills_be.domain.entity.User;
import pe.com.peruapps.house_bills_be.domain.exception.PaymentProofNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.FileStoragePort;
import pe.com.peruapps.house_bills_be.domain.port.PropertyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;

/**
 * Returns a payment proof to the tenant who owns the bill or to the admin of the tenant's
 * property. Anyone else gets "not found", the same answer as for a bill that does not exist.
 */
@Service
@RequiredArgsConstructor
public class GetPaymentProofUseCaseImpl implements GetPaymentProofUseCase {

  private final CurrentUserPort currentUserPort;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final TenantPort tenantPort;
  private final PropertyPort propertyPort;
  private final FileStoragePort fileStoragePort;

  @Override
  public Mono<StoredFile> execute(Id tenantBillMonthlyId) {
    return currentUserPort
        .getFromContext()
        .flatMap(
            user ->
                tenantBillMonthlyPort
                    .findById(tenantBillMonthlyId)
                    .filterWhen(
                        bill ->
                            tenantPort
                                .findById(bill.getTenantId())
                                .flatMap(tenant -> maySee(user, tenant))
                                .defaultIfEmpty(false)))
        .switchIfEmpty(Mono.error(TenantBillNotFoundException::new))
        .flatMap(
            bill ->
                Mono.justOrEmpty(bill.getPaymentBillFileId())
                    .flatMap(fileStoragePort::read)
                    .switchIfEmpty(Mono.error(PaymentProofNotFoundException::new)));
  }

  private Mono<Boolean> maySee(User user, Tenant tenant) {
    if (tenant.getUserId().equals(user.getId())) {
      return Mono.just(true);
    }
    return propertyPort
        .findById(tenant.getPropertyId())
        .map(property -> property.getAdminId().equals(user.getId()))
        .defaultIfEmpty(false);
  }
}
