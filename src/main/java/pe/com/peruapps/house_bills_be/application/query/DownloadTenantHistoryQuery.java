package pe.com.peruapps.house_bills_be.application.query;

import java.time.YearMonth;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidHistoryRangeException;

/** A month range, both ends inclusive; a missing end leaves that side open. */
public record DownloadTenantHistoryQuery(YearMonth from, YearMonth to) {

  public DownloadTenantHistoryQuery {
    if (from != null && to != null && from.isAfter(to)) {
      throw new InvalidHistoryRangeException("'from' must not be after 'to'");
    }
  }

  public boolean includes(YearMonth month) {
    return (from == null || !month.isBefore(from)) && (to == null || !month.isAfter(to));
  }
}
