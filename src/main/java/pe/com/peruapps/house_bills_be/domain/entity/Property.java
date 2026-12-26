package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.util.Objects;

@Getter
@Setter
public class Property {
  private Id id;
  private String name;
  private String address;
  private String description;
  private Boolean active;
  private Id adminId;
  private String photoId;

  public static Property create(
      String name, String address, String description, Id adminId, String photoId) {
    return new Property(Id.generate(), name, address, description, adminId, photoId, Boolean.TRUE);
  }

  public static Property reconstitute(
      Id id,
      String name,
      String address,
      String description,
      Id adminId,
      String photoId,
      Boolean isActive) {
    return new Property(id, name, address, description, adminId, photoId, isActive);
  }

  private Property(
      Id id, String name, String address, String description, Id adminId, String photoId, Boolean isActive) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    setName(name);
    setAddress(address);
    setDescription(description);
    this.photoId = photoId;
    this.active = isActive;
    this.adminId = Objects.requireNonNull(adminId, "adminId must not be null");
  }

  public void deactivateProperty() {
    this.active = Boolean.FALSE;
  }

  public void setName(String name) {
    if (name == null || name.isBlank())
      throw new IllegalArgumentException("name must not be null or blank");
    this.name = name;
  }

  public void setAddress(String address) {
    if (address == null || address.isBlank())
      throw new IllegalArgumentException("address must not be null or blank");
    this.address = address;
  }

  public void photoId(String photoId) {
    if (photoId == null) throw new IllegalArgumentException("photoId must not be null");
    if (photoId.isBlank()) throw new IllegalArgumentException("photoId must not be blank");
    this.photoId = photoId;
  }
}
