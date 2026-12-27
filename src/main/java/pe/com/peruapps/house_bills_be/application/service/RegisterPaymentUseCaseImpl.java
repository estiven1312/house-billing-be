package pe.com.peruapps.house_bills_be.application.service;

import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import pe.com.peruapps.house_bills_be.application.command.RegisterPaymentCommand;
import pe.com.peruapps.house_bills_be.application.use_case.RegisterPaymentUseCase;
import pe.com.peruapps.house_bills_be.domain.entity.TenantBillMonthly;
import pe.com.peruapps.house_bills_be.domain.port.CurrentUserPort;
import pe.com.peruapps.house_bills_be.domain.port.FileStoragePort;
import pe.com.peruapps.house_bills_be.domain.port.TenantBillMonthlyPort;
import pe.com.peruapps.house_bills_be.domain.port.TenantPort;
import pe.com.peruapps.house_bills_be.domain.vo.FileOrigin;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import reactor.core.publisher.Mono;

/**
 * A tenant marks their own month as paid, with or without a proof. Ownership is checked before
 * the file is stored; a bill of another user answers "not found", like a missing one. A replaced
 * proof is kept and marked deleted.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterPaymentUseCaseImpl implements RegisterPaymentUseCase {

  private final CurrentUserPort currentUserPort;
  private final OwnedTenantBillFinder ownedTenantBillFinder;
  private final TenantBillMonthlyPort tenantBillMonthlyPort;
  private final TenantPort tenantPort;
  private final FileStoragePort fileStoragePort;
  private final Clock clock;

  @Override
  public Mono<TenantBillMonthly> execute(RegisterPaymentCommand command) {
    return currentUserPort
        .getFromContext()
        .flatMap(
            user ->
                ownedTenantBillFinder
                    .find(command.tenantBillMonthlyId(), user.getId())
                    .flatMap(bill -> pay(bill, command, user.getId())));
  }

  private Mono<TenantBillMonthly> pay(
      TenantBillMonthly bill, RegisterPaymentCommand command, Id userId) {
    var previousProofId = bill.getPaymentBillFileId();
    return markAsPaid(bill, command, userId)
        .flatMap(tenantBillMonthlyPort::save)
        .flatMap(saved -> retireReplacedProof(previousProofId, saved, userId).thenReturn(saved));
  }

  private Mono<TenantBillMonthly> markAsPaid(
      TenantBillMonthly bill, RegisterPaymentCommand command, Id userId) {
    return storeProof(bill, command, userId)
        .map(Optional::of)
        .defaultIfEmpty(Optional.empty())
        .map(
            proofFileId -> {
              bill.markAsPaid(clock.instant(), proofFileId.orElse(null));
              return bill;
            });
  }

  private Mono<String> storeProof(
      TenantBillMonthly bill, RegisterPaymentCommand command, Id userId) {
    return Mono.justOrEmpty(command.proof())
        .flatMap(
            proof ->
                tenantPort
                    .findById(bill.getTenantId())
                    .map(tenant -> new FileOrigin(tenant.getPropertyId(), userId))
                    .flatMap(origin -> fileStoragePort.store(proof.toStoredFile(), origin)));
  }

  /** The payment is already saved, so a failure here is logged and does not undo it. */
  private Mono<Void> retireReplacedProof(String previousProofId, TenantBillMonthly saved, Id userId) {
    if (previousProofId == null || previousProofId.equals(saved.getPaymentBillFileId())) {
      return Mono.empty();
    }
    return fileStoragePort
        .markDeleted(previousProofId, userId, clock.instant())
        .onErrorResume(
            error -> {
              log.error("Could not mark the replaced proof {} as deleted", previousProofId, error);
              return Mono.empty();
            });
  }
}
