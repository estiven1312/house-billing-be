package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import java.util.List;

public record BillTemplateResponse(
    String id,
    String propertyId,
    String name,
    String description,
    Type type,
    List<Item> items,
    List<UpdatedPeriod> updatedPeriods,
    boolean deleted) {

  public record Type(String label, String description, String unit) {}

  public record Item(
      String id,
      String label,
      String description,
      String chargeType,
      String feeMode,
      String feeAmount) {}

  /** An open period that took the edited items. */
  public record UpdatedPeriod(String billingPeriodId, String billingPeriod) {}
}
