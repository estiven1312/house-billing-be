package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.AccessLevel;
import lombok.Getter;
import pe.com.peruapps.house_bills_be.domain.exception.BillNotFoundException;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A bill template of a property. Deleting it keeps the record (soft delete) with who deleted it
 * and when; no new billing period is opened for a deleted template.
 */
@Getter
public class Bill {
  private Id id;
  private Id propertyId;
  private String name;
  private String description;
  private BillType type;
  private List<BillItem> structureOfItems;

  @Getter(AccessLevel.NONE)
  private Instant deletedAt;

  @Getter(AccessLevel.NONE)
  private Id deletedBy;

  private Bill(
      Id id,
      Id propertyId,
      String name,
      String description,
      BillType type,
      List<BillItem> structureOfItems,
      Instant deletedAt,
      Id deletedBy) {
    this.id = Objects.requireNonNull(id, "Id cannot be null");
    this.propertyId = Objects.requireNonNull(propertyId, "PropertyId cannot be null");
    apply(name, description, type, structureOfItems);
    this.deletedAt = deletedAt;
    this.deletedBy = deletedBy;
  }

  public static Bill create(
      Id propertyId,
      String name,
      String description,
      BillType type,
      List<BillItem> structureOfItems) {
    return new Bill(
        Id.generate(), propertyId, name, description, type, structureOfItems, null, null);
  }

  /** {@code deletedAt} and {@code deletedBy} are null for a template that was never deleted. */
  public static Bill reconstitute(
      Id id,
      Id propertyId,
      String name,
      String description,
      BillType type,
      List<BillItem> structureOfItems,
      Instant deletedAt,
      Id deletedBy) {
    return new Bill(
        id, propertyId, name, description, type, structureOfItems, deletedAt, deletedBy);
  }

  /** Soft delete: the template stays readable; deleting it again finds nothing to delete. */
  public void delete(Id by, Instant at) {
    if (isDeleted()) throw new BillNotFoundException();
    this.deletedBy = Objects.requireNonNull(by, "by must not be null");
    this.deletedAt = Objects.requireNonNull(at, "at must not be null");
  }

  public boolean isDeleted() {
    return deletedAt != null;
  }

  public Optional<Instant> getDeletedAt() {
    return Optional.ofNullable(deletedAt);
  }

  public Optional<Id> getDeletedBy() {
    return Optional.ofNullable(deletedBy);
  }

  /**
   * Replaces the template's content. Periods opened afterwards copy the new items; periods already
   * opened keep the items they copied. Nothing changes when a value is invalid.
   */
  public void update(String name, String description, BillType type, List<BillItem> items) {
    apply(name, description, type, items);
  }

  private void apply(String name, String description, BillType type, List<BillItem> items) {
    requireText(name, "The bill name is required");
    requireText(description, "The bill description is required");
    if (type == null) throw new InvalidBillException("The bill type is required");
    if (items == null || items.isEmpty())
      throw new InvalidBillException("A bill needs at least one item");
    if (items.stream().map(BillItem::getId).distinct().count() < items.size())
      throw new InvalidBillException("Each item of a bill must have a different id");
    this.name = name;
    this.description = description;
    this.type = type;
    this.structureOfItems = new ArrayList<>(items);
  }

  private static void requireText(String value, String message) {
    if (value == null || value.isBlank()) throw new InvalidBillException(message);
  }

  public List<BillItem> getStructureOfItems() {
    return Collections.unmodifiableList(structureOfItems);
  }

  public void addNewStructureOfItem(BillItem billItem) {
    Objects.requireNonNull(billItem, "BillItem cannot be null");
    this.structureOfItems.add(billItem);
  }



}
