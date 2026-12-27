package pe.com.peruapps.house_bills_be.application.use_case;

import pe.com.peruapps.house_bills_be.application.query.DownloadTenantHistoryQuery;
import pe.com.peruapps.house_bills_be.application.query.TenantHistoryEntry;
import reactor.core.publisher.Flux;

public interface DownloadTenantHistoryUseCase {
  /** The logged-in user's monthly bills in the range, ordered by billing month, then bill name. */
  Flux<TenantHistoryEntry> execute(DownloadTenantHistoryQuery query);
}
