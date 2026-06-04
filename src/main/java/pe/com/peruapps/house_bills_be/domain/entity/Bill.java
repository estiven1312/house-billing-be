package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Getter
@Setter
@Builder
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
    setName(name);
    setDescription(description);
    this.type = Objects.requireNonNull(type, "Type cannot be null");
    setStructureOfItems(structureOfItems);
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

  public void setName(String value) {
    Objects.requireNonNull(value, "Name cannot be null");
    if (value.isEmpty()) throw new IllegalArgumentException("Name cannot be empty");
    this.name = value;
  }

  public List<BillItem> getStructureOfItems() {
    return Collections.unmodifiableList(structureOfItems);
  }

  public void addNewStructureOfItem(BillItem billItem) {
    Objects.requireNonNull(billItem, "BillItem cannot be null");
    this.structureOfItems.add(billItem);
  }

  private void setStructureOfItems(List<BillItem> items) {
    Objects.requireNonNull(items, "Items cannot be null");
    if (items.isEmpty()) throw new IllegalArgumentException("Items cannot be empty");
    this.structureOfItems = new ArrayList<>(items);
  }

  private void setDescription(String value) {
    Objects.requireNonNull(value, "Name cannot be null");
    if (value.isEmpty()) throw new IllegalArgumentException("Name cannot be empty");
    this.description = value;
  }


}
