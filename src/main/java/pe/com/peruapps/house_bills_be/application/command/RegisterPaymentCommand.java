package pe.com.peruapps.house_bills_be.application.command;

import java.util.Objects;
import java.util.Optional;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.PaymentProof;

/** Marks a tenant's month as paid; the proof file is optional. */
public record RegisterPaymentCommand(Id tenantBillMonthlyId, Optional<PaymentProof> proof) {

  public RegisterPaymentCommand {
    Objects.requireNonNull(tenantBillMonthlyId, "tenantBillMonthlyId must not be null");
    proof = Objects.requireNonNullElse(proof, Optional.empty());
  }
}
