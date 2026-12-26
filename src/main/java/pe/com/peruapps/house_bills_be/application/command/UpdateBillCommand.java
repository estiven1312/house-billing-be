package pe.com.peruapps.house_bills_be.application.command;

import java.util.List;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/**
 * Edits a bill template. Periods opened afterwards always use the new content; {@code
 * applyToOpenPeriods} also applies it to the bill's periods that are not COMPLETED yet.
 */
public record UpdateBillCommand(
    Id propertyId,
    Id billId,
    String name,
    String description,
    BillType type,
    List<BillItemCommand> items,
    boolean applyToOpenPeriods) {}
