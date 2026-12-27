package pe.com.peruapps.house_bills_be.application.query;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

/**
 * One month of a tenant's history. Values that do not exist yet are null: a reading not sent (and
 * so the consumption), a fee not calculated, a payment date of an unpaid month. {@code feeFinal}
 * is true once the billing period is COMPLETED; before that the fee is only an estimate.
 */
public record TenantHistoryEntry(
    YearMonth billingPeriod,
    String billName,
    BigDecimal lastReading,
    BigDecimal currentReading,
    BigDecimal consumption,
    BigDecimal finalFee,
    boolean feeFinal,
    boolean paid,
    Instant paidAt) {}
