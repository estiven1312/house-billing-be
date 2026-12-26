package pe.com.peruapps.house_bills_be.domain.enums;

/** Where a tenant bill's previous meter reading came from. */
public enum PreviousReadingSource {
  /** Copied from the previous period's current reading; follows it while this period is open. */
  PREVIOUS_PERIOD,
  /** The opening reading of a first period (contract opening reading, or 0); never overwritten. */
  OPENING,
  /** Corrected by the property admin; never overwritten. */
  MANUAL
}
