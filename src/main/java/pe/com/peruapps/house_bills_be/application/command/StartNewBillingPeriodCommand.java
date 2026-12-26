package pe.com.peruapps.house_bills_be.application.command;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.util.Objects;

/** The period is not part of the command: the use case derives it from the clock. */
public record StartNewBillingPeriodCommand(Id billId) {
  public StartNewBillingPeriodCommand {
    Objects.requireNonNull(billId, "billId must not be null");
  }
}
