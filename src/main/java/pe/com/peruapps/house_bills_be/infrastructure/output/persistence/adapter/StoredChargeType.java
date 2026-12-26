package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;

/** Reads a stored charge type, accepting the legacy spelling {@code PER_TEENANT}. */
final class StoredChargeType {

  private static final String LEGACY_PER_TENANT = "PER_TEENANT";

  private StoredChargeType() {}

  static ChargeType parse(String stored) {
    return LEGACY_PER_TENANT.equals(stored) ? ChargeType.PER_TENANT : ChargeType.valueOf(stored);
  }
}
