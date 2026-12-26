package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.TypeIdentifierDocument;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidTenantException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class TenantRulesTest {

  private Tenant tenant() {
    return Tenant.createTenant(
        new Id("p"), new Id("u"), true, LocalDate.of(2026, 1, 1), null, "123", TypeIdentifierDocument.NATIONAL_ID);
  }

  @Test
  void anUpdateReplacesTheDocumentAndTheDates() {
    // given
    var tenant = tenant();

    // when
    tenant.update(TypeIdentifierDocument.PASSPORT, " A1 ", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 3, 1));

    // then
    assertEquals(TypeIdentifierDocument.PASSPORT, tenant.getIdentifierDocumentType());
    assertEquals("A1", tenant.getIdentifierDocumentNumber());
    assertEquals(LocalDate.of(2026, 2, 1), tenant.getMoveInDate());
    assertEquals(LocalDate.of(2026, 3, 1), tenant.getMoveOutDate());
  }

  @Test
  void anInvalidUpdateChangesNothing() {
    // given
    var tenant = tenant();

    // when / then
    var error =
        assertThrows(
            InvalidTenantException.class,
            () -> tenant.update(TypeIdentifierDocument.PASSPORT, "A1", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)));
    assertEquals("The move-out date cannot be before the move-in date", error.getMessage());
    assertThrows(InvalidTenantException.class, () -> tenant.update(null, "A1", LocalDate.of(2026, 2, 1), null));
    assertThrows(InvalidTenantException.class, () -> tenant.update(TypeIdentifierDocument.PASSPORT, " ", LocalDate.of(2026, 2, 1), null));
    assertThrows(InvalidTenantException.class, () -> tenant.update(TypeIdentifierDocument.PASSPORT, "A1", null, null));
    assertEquals("123", tenant.getIdentifierDocumentNumber());
    assertEquals(TypeIdentifierDocument.NATIONAL_ID, tenant.getIdentifierDocumentType());
  }

  @Test
  void aMoveOutOnTheMoveInDayIsAllowed() {
    // when / then
    tenant().update(TypeIdentifierDocument.PASSPORT, "A1", LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 1));
  }
}
