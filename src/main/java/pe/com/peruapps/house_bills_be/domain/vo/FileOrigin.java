package pe.com.peruapps.house_bills_be.domain.vo;

import java.util.Objects;

/** Where a file comes from: the property it belongs to and the user who uploaded it. */
public record FileOrigin(Id propertyId, Id uploadedBy) {

  public FileOrigin {
    Objects.requireNonNull(propertyId, "propertyId must not be null");
    Objects.requireNonNull(uploadedBy, "uploadedBy must not be null");
  }
}
