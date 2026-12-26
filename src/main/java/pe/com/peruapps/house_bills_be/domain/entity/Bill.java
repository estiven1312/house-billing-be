package pe.com.peruapps.house_bills_be.domain.entity;

import pe.com.peruapps.house_bills_be.domain.exception.InvalidBillException;
import lombok.Getter;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Getter
public class Bill {
  private Id id;
  private Id propertyId;
  private String name;
  private String description;
  private BillType type;
  private List<BillItem> structureOfItems;

  private Bill(
      Id id,
      Id propertyId,
      String name,
      String description,
      BillType type,
      List<BillItem> structureOfItems) {
    this.id = Objects.requireNonNull(id, "Id cannot be null");
    this.propertyId = Objects.requireNonNull(propertyId, "PropertyId cannot be null");
    apply(name, description, type, structureOfItems);
  }

  public static Bill create(
      Id propertyId,
      String name,
      String description,
      BillType type,
      List<BillItem> structureOfItems) {
    return new Bill(Id.generate(), propertyId, name, description, type, structureOfItems);
  }

  public static Bill reconstitute(
      Id id,
      Id propertyId,
      String name,
      String description,
      BillType type,
      List<BillItem> structureOfItems) {
    return new Bill(id, propertyId, name, description, type, structureOfItems);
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
