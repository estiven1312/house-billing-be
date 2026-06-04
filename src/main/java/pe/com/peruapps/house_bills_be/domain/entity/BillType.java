package pe.com.peruapps.house_bills_be.domain.entity;

import java.util.Objects;

public record BillType(String label, String description, String unit) {
  public BillType {
    Objects.requireNonNull(label, "Label cannot be null");
    if (label.isEmpty()) throw new IllegalArgumentException("Label cannot be empty");
    Objects.requireNonNull(description, "Description cannot be null");
    if (description.isEmpty()) throw new IllegalArgumentException("Description cannot be empty");
    Objects.requireNonNull(unit, "Unit cannot be null");
    if (unit.isEmpty()) throw new IllegalArgumentException("Unit cannot be empty");
  }
}
