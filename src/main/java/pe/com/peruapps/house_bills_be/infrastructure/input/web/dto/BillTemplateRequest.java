package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;

/**
 * A bill template. Structure is checked here; the business rules (required texts, fee amount per
 * fee mode, at least one item) answer with the domain's message. {@code applyToOpenPeriods} is read
 * only on an edit.
 */
public record BillTemplateRequest(
    String name,
    String description,
    @NotNull @Valid Type type,
    @NotNull List<@Valid Item> items,
    Boolean applyToOpenPeriods) {

  public record Type(String label, String description, String unit) {}

  /** {@code feeAmount} is a string so its exact decimals survive JSON, e.g. {@code "0.85"}. */
  public record Item(
      String id,
      String label,
      String description,
      ChargeType chargeType,
      FeeMode feeMode,
      @Pattern(regexp = "\\d+(\\.\\d+)?", message = "must be a non-negative number")
          String feeAmount) {}
}
