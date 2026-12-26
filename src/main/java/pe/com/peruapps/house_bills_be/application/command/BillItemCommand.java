package pe.com.peruapps.house_bills_be.application.command;

import java.math.BigDecimal;
import java.util.Optional;
import pe.com.peruapps.house_bills_be.domain.enums.ChargeType;
import pe.com.peruapps.house_bills_be.domain.enums.FeeMode;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/**
 * One item of a bill template. {@code id} identifies an existing item on an edit; the item rules
 * (fee amount per fee mode, required fields) live in the domain.
 */
public record BillItemCommand(
    Optional<Id> id,
    String description,
    String label,
    ChargeType chargeType,
    FeeMode feeMode,
    BigDecimal feeAmount) {}
