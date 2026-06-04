package pe.com.peruapps.house_bills_be.domain.entity;

import lombok.Getter;
import lombok.Setter;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

import java.time.LocalDate;
import java.util.Objects;

@Getter
@Setter
public class Contract {
  private Id id;
  private LocalDate startDate;
  private LocalDate endDate;
  private Id propertyId;
  private Id teenantId;
  private String contractFileId;
  private Id parentContractId;

  private Contract(
      Id id,
      LocalDate startDate,
      LocalDate endDate,
      Id propertyId,
      Id teenantId,
      String contractFileId,
      Id parentContractId) {
    this.id = id;
    this.startDate = Objects.requireNonNull(startDate, "startDate must not be null");
    this.endDate = Objects.requireNonNull(endDate, "endDate must not be null");
    if (startDate.isAfter(endDate)) {
      throw new IllegalArgumentException("startDate must be before endDate");
    }
    this.propertyId = Objects.requireNonNull(propertyId, "propertyId must not be null");
    this.teenantId = Objects.requireNonNull(teenantId, "teenantId must not be null");
    this.contractFileId = contractFileId;
    this.parentContractId = parentContractId;
  }

  public static Contract create(
      LocalDate startDate,
      LocalDate endDate,
      Id propertyId,
      Id teenantId,
      String contractFileId,
      Id parentContractId) {
    return new Contract(
        Id.generate(), startDate, endDate, propertyId, teenantId, contractFileId, parentContractId);
  }

  public static Contract reconstitute(
      Id id,
      LocalDate startDate,
      LocalDate endDate,
      Id propertyId,
      Id teenantId,
      String contractFileId,
      Id parentContractId) {
    return new Contract(
        id, startDate, endDate, propertyId, teenantId, contractFileId, parentContractId);
  }

  public void updateContractFileId(String contractFileId) {
    this.contractFileId = Objects.requireNonNull(contractFileId, "contractFileId must not be null");
  }

  public void changeStartDate(LocalDate newStartDate) {
    Objects.requireNonNull(newStartDate, "newStartDate must not be null");
    if (newStartDate.isAfter(this.endDate)) {
      throw new IllegalArgumentException("newStartDate must be before endDate");
    }
    this.startDate = newStartDate;
  }

  public void changeEndDate(LocalDate newEndDate) {
    Objects.requireNonNull(newEndDate, "newEndDate must not be null");
    if (this.startDate.isAfter(newEndDate)) {
      throw new IllegalArgumentException("startDate must be before newEndDate");
    }
    this.endDate = newEndDate;
  }

  public void changePropertyId(Id newPropertyId) {
    Objects.requireNonNull(newPropertyId, "propertyId must not be null");
    this.propertyId = newPropertyId;
  }
}
