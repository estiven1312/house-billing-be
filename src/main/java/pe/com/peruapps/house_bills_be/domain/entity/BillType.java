package pe.com.peruapps.house_bills_be.domain.entity;

import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;

/** What a bill measures, e.g. Electricity in kWh. */
public record BillType(String label, String description, String unit) {
  public BillType {
    requireText(label, "The bill type label is required");
    requireText(description, "The bill type description is required");
    requireText(unit, "The bill type unit is required");
  }

  private static void requireText(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new InvalidBillException(message);
    }
  }
}
