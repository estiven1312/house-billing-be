package pe.com.peruapps.house_bills_be.application.use_case;

import java.util.List;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.entity.BillMonthly;

/** The edited template and the open periods that took its items (empty unless asked). */
public record UpdateBillResult(Bill bill, List<BillMonthly> updatedPeriods) {}
