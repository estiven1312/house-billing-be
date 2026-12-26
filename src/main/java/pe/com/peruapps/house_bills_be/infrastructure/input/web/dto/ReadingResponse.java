package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

/**
 * A tenant bill's reading. {@code status}: MISSING (no reading yet), SENT, or INCONSISTENT (the
 * previous reading followed later is above the current one; blocks the split).
 */
public record ReadingResponse(
    String tenantBillMonthlyId,
    String previousReading,
    String previousReadingSource,
    String currentReading,
    String consumption,
    String status) {}
