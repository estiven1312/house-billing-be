package pe.com.peruapps.house_bills_be.domain.entity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidPropertyException;
import pe.com.peruapps.house_bills_be.domain.exception.PropertyNotFoundException;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

class PropertyRulesTest {

  private static final Id ADMIN = new Id("admin-1");
  private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

  private static Property tower() {
    return Property.create("Tower", "Main St 1", "Downtown", ADMIN, null);
  }

  @Test
  void aNewPropertyIsActiveAndBelongsToItsAdmin() {
    var property = tower();
    assertAll(
        () -> assertEquals(ADMIN, property.getAdminId()),
        () -> assertTrue(property.getActive()),
        () -> assertFalse(property.isDeleted()),
        () -> assertTrue(property.isOpenForBilling()));
  }

  @Test
  void aNameAndAnAddressAreRequired() {
    assertAll(
        () -> assertEquals("The property name is required",
            assertThrows(InvalidPropertyException.class, () -> Property.create(" ", "Main St 1", "", ADMIN, null)).getMessage()),
        () -> assertEquals("The property address is required",
            assertThrows(InvalidPropertyException.class, () -> Property.create("Tower", null, "", ADMIN, null)).getMessage()));
  }

  @Test
  void anEditChangesTheTextsAndAnInvalidOneChangesNothing() {
    // given
    var property = tower();

    // when
    property.update("Tower B", "Main St 2", "Uptown");
    var error = assertThrows(InvalidPropertyException.class, () -> property.update("Tower C", "", "x"));

    // then
    assertAll(
        () -> assertEquals("The property address is required", error.getMessage()),
        () -> assertEquals("Tower B", property.getName()),
        () -> assertEquals("Main St 2", property.getAddress()),
        () -> assertEquals("Uptown", property.getDescription()));
  }

  @Test
  void aDeactivatedPropertyOpensNoNewPeriods() {
    var property = tower();
    property.deactivate();
    assertAll(() -> assertFalse(property.getActive()), () -> assertFalse(property.isOpenForBilling()));
  }

  @Test
  void aDeletedPropertyKeepsWhoAndWhenAndOpensNoNewPeriods() {
    // given
    var property = tower();

    // when
    property.delete(ADMIN, NOW);

    // then
    assertAll(
        () -> assertTrue(property.isDeleted()),
        () -> assertEquals(Optional.of(NOW), property.getDeletedAt()),
        () -> assertEquals(Optional.of(ADMIN), property.getDeletedBy()),
        () -> assertFalse(property.isOpenForBilling()),
        () -> assertEquals("Tower", property.getName()));
  }

  @Test
  void aPropertyCannotBeDeletedTwice() {
    var property = tower();
    property.delete(ADMIN, NOW);
    assertThrows(PropertyNotFoundException.class, () -> property.delete(ADMIN, NOW));
  }
}
