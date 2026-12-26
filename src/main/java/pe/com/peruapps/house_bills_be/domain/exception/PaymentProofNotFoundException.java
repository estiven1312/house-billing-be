package pe.com.peruapps.house_bills_be.domain.exception;

public class PaymentProofNotFoundException extends DomainException {

  public PaymentProofNotFoundException() {
    super("Payment proof not found");
  }
}
