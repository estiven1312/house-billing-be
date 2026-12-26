package pe.com.peruapps.house_bills_be.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPropertyException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/**
 * A building an admin manages. Business rules: a name and an address are required; only an
 * active, not deleted property opens new billing periods; deleting keeps the record (soft delete)
 * with who deleted it and when.
 */
@Getter
public class Property {
  private final Id id;
  private String name;
  private String address;
  private String description;
  private Boolean active;
  private final Id adminId;
  private final String photoId;

  @Getter(AccessLevel.NONE)
  private Instant deletedAt;

  @Getter(AccessLevel.NONE)
  private Id deletedBy;

  public static Property create(
      String name, String address, String description, Id adminId, String photoId) {
    return new Property(
        Id.generate(), name, address, description, adminId, photoId, Boolean.TRUE, null, null);
  }

  /** {@code deletedAt} and {@code deletedBy} are null for a property that was never deleted. */
  public static Property reconstitute(
      Id id,
      String name,
      String address,
      String description,
      Id adminId,
      String photoId,
      Boolean isActive,
      Instant deletedAt,
      Id deletedBy) {
    return new Property(
        id, name, address, description, adminId, photoId, isActive, deletedAt, deletedBy);
  }

  private Property(
      Id id,
      String name,
      String address,
      String description,
      Id adminId,
      String photoId,
      Boolean isActive,
      Instant deletedAt,
      Id deletedBy) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    apply(name, address, description);
    this.photoId = photoId;
    this.active = isActive;
    this.adminId = Objects.requireNonNull(adminId, "adminId must not be null");
    this.deletedAt = deletedAt;
    this.deletedBy = deletedBy;
  }

  /** Validates everything before changing anything. */
  public void update(String name, String address, String description) {
    apply(name, address, description);
  }

  public void deactivate() {
    this.active = Boolean.FALSE;
  }

  /** Soft delete: the property stays readable; deleting it again finds nothing to delete. */
  public void delete(Id by, Instant at) {
    if (isDeleted()) throw new PropertyNotFoundException();
    this.deletedBy = Objects.requireNonNull(by, "by must not be null");
    this.deletedAt = Objects.requireNonNull(at, "at must not be null");
  }

  public boolean isDeleted() {
    return deletedAt != null;
  }

  public boolean isOpenForBilling() {
    return Boolean.TRUE.equals(active) && !isDeleted();
  }

  public Optional<Instant> getDeletedAt() {
    return Optional.ofNullable(deletedAt);
  }

  public Optional<Id> getDeletedBy() {
    return Optional.ofNullable(deletedBy);
  }

  private void apply(String name, String address, String description) {
    requireText(name, "The property name is required");
    requireText(address, "The property address is required");
    this.name = name;
    this.address = address;
    this.description = description;
  }

  private static void requireText(String value, String message) {
    if (value == null || value.isBlank()) throw new InvalidPropertyException(message);
  }
}
