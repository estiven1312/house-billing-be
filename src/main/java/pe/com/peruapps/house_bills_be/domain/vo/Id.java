package pe.com.peruapps.house_bills_be.domain.vo;

import java.util.UUID;

public record Id(String value) {
  public Id {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Id cannot be null or empty");
    }
  }

  public static Id generate() {
    return new Id(UUID.randomUUID().toString());
  }
}
