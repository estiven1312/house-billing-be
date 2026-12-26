package pe.com.peruapps.house_bills_be.infrastructure.input.web.dto;

import java.time.Instant;

public record PaymentResponse(String tenantBillMonthlyId, boolean paid, Instant paidAt, boolean hasProof) {}
