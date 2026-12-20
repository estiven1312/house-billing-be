package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
public record UserDocument(
    @Id String id,
    String name,
    String lastName,
    String email,
    String userName,
    String phoneNumber,
    String passwordHash,
    String role,
    String status) {
  @Override
  public String toString() {
    return "UserDocument[id=" + id + ", email=" + email + ", role=" + role + ", status=" + status
        + ", passwordHash=****]";
  }
}
