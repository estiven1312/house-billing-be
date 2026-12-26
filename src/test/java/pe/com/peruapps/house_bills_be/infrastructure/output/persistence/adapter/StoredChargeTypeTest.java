package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;

class StoredChargeTypeTest {

  @Test
  void everyCurrentNameReadsBackAsItself() {
    for (ChargeType type : ChargeType.values()) {
      assertEquals(type, StoredChargeType.parse(type.name()));
    }
  }

  @Test
  void theLegacyPerTeenantNameReadsBackAsPerTenant() {
    assertEquals(ChargeType.PER_TENANT, StoredChargeType.parse("PER_TEENANT"));
  }

  @Test
  void anUnknownNameFails() {
    assertAll(() -> assertThrows(IllegalArgumentException.class, () -> StoredChargeType.parse("FLAT")));
  }
}
