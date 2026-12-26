package pe.com.peruapps.house_bills_be.application.command;

import java.math.BigDecimal;
import java.util.Objects;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/** A tenant's current meter reading for one of their bills; the value rules live in the domain. */
public record RegisterReadingCommand(Id tenantBillMonthlyId, BigDecimal reading) {
  public RegisterReadingCommand {
    Objects.requireNonNull(tenantBillMonthlyId, "tenantBillMonthlyId must not be null");
  }
}
