package pe.com.peruapps.house_bills_be.application.result;

import java.time.YearMonth;
import pe.com.peruapps.house_bills_be.domain.vo.Id;

/** An open (not COMPLETED) billing period of one bill of a property. */
public record OpenPeriod(Id billingPeriodId, String billName, YearMonth billingPeriod) {}
