package pe.com.peruapps.house_bills_be.application.service;

import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.RegisterPaymentCommand;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterPaymentUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.exception.TenantBillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.FileStoragePort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * A tenant marks their own month as paid, with or without a proof. Ownership is checked before
 * the file is stored; a bill of another user answers "not found", like a missing one.
 */
@Service
@RequiredArgsConstructor
public class RegisterPaymentUseCaseImpl implements RegisterPaymentUseCase {

  private final CurrentUserPort currentUserPort;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final TenantPort tenantPort;
  private final FileStoragePort fileStoragePort;
  private final Clock clock;

  @Override
  public Mono<TenantBillMonthly> execute(RegisterPaymentCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(user -> findOwnedBill(command.tenantBillMonthlyId(), user.getId()))
        .flatMap(bill -> markAsPaid(bill, command))
        .flatMap(tenantBillMonthlyPort::save);
  }

  private Mono<TenantBillMonthly> findOwnedBill(Id tenantBillMonthlyId, Id userId) {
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

  private Mono<TenantBillMonthly> markAsPaid(TenantBillMonthly bill, RegisterPaymentCommand command) {
    return storeProof(command)
        .map(Optional::of)
        .defaultIfEmpty(Optional.empty())
        .map(
            proofFileId -> {
              bill.markAsPaid(clock.instant(), proofFileId.orElse(null));
              return bill;
            });
  }

  private Mono<String> storeProof(RegisterPaymentCommand command) {
    return Mono.justOrEmpty(command.proof())
        .flatMap(proof -> fileStoragePort.store(proof.toStoredFile()));
  }
}
