package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import java.time.LocalDate;
import java.util.List;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;

/** {@code initialPassword} is shown only here, once; it is left out of the string form. */
public record RegisterTenantResponse(
    String id,
    String propertyId,
    String userId,
    String userName,
    String initialPassword,
    String name,
    String lastName,
    String email,
    String phoneNumber,
    TypeIdentifierDocument documentType,
    String documentNumber,
    LocalDate moveInDate,
    LocalDate moveOutDate,
    boolean active,
    List<OpenPeriodResponse> openPeriodsWithoutTenant) {

  @Override
  public String toString() {
    return "RegisterTenantResponse[id=" + id + ", userName=" + userName + ", initialPassword=****]";
  }
}
