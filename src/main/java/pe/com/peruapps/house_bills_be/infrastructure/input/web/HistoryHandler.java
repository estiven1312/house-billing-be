package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ResponseStatusException;
import pe.com.peruapps.house_bills_be.application.query.DownloadTenantHistoryQuery;
import pe.com.peruapps.house_bills_be.application.use_case.DownloadTenantHistoryUseCase;
import pe.com.peruapps.house_bills_be.domain.exception.InvalidHistoryRangeException;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class HistoryHandler {

  private static final MediaType TEXT_CSV = MediaType.parseMediaType("text/csv");

  private final DownloadTenantHistoryUseCase downloadTenantHistoryUseCase;
  private final TenantHistoryCsvWriter csvWriter;

  /** Streams the logged-in tenant's monthly bills as a CSV attachment. */
  public Mono<ServerResponse> download(ServerRequest request) {
    return Mono.fromCallable(
            () -> {
              requireCsvAccepted(request);
              return new DownloadTenantHistoryQuery(
                  month(request, "from").orElse(null), month(request, "to").orElse(null));
            })
        .flatMap(
            query ->
                ServerResponse.ok()
                    .contentType(TEXT_CSV)
                    .header(HttpHeaders.CONTENT_DISPOSITION, attachment(query))
                    .body(
                        BodyInserters.fromDataBuffers(
                            csvWriter.write(
                                downloadTenantHistoryUseCase.execute(query),
                                request.exchange().getResponse().bufferFactory()))));
  }

  private void requireCsvAccepted(ServerRequest request) {
    var accepted = request.headers().accept();
    if (!accepted.isEmpty() && accepted.stream().noneMatch(TEXT_CSV::isCompatibleWith)) {
      throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Only text/csv is available");
    }
  }

  private Optional<YearMonth> month(ServerRequest request, String name) {
    return request
        .queryParam(name)
        .filter(value -> !value.isBlank())
        .map(
            value -> {
              try {
                return YearMonth.parse(value);
              } catch (DateTimeParseException _) {
                throw new InvalidHistoryRangeException("'%s' must be a month like 2026-12".formatted(name));
              }
            });
  }

  private String attachment(DownloadTenantHistoryQuery query) {
    var filename =
        query.from() == null && query.to() == null
            ? "history-all.csv"
            : "history-%s-%s.csv".formatted(label(query.from()), label(query.to()));
    return ContentDisposition.attachment().filename(filename).build().toString();
  }

  private String label(YearMonth month) {
    return month == null ? "all" : month.toString();
  }
}
