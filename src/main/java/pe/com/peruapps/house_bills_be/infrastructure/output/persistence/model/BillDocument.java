package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** A bill template of a property; its type and items are embedded. */
@Document(collection = "bills")
public record BillDocument(
    @Id String id,
    String propertyId,
    String name,
    String description,
    Type type,
    List<Item> items) {

  public record Type(String label, String description, String unit) {}

  public record Item(
      String id,
      String description,
      String label,
      String chargeType,
      String feeMode,
      BigDecimal feeAmount) {}
}
