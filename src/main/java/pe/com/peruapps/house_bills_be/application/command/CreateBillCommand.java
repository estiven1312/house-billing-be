package pe.com.peruapps.house_bills_be.application.command;

import java.util.List;
import pe.com.peruapps.house_bills_be.domain.entity.BillType;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

public record CreateBillCommand(
    Id propertyId, String name, String description, BillType type, List<BillItemCommand> items) {}
