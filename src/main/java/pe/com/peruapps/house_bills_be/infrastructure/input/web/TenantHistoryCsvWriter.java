package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.application.query.TenantHistoryEntry;
import reactor.core.publisher.Flux;

/**
 * Writes a tenant history as CSV (RFC 4180: UTF-8, CRLF line ends, header row), one buffer per
 * row. Text cells starting with {@code = + - @} get a leading {@code '} so a spreadsheet never
 * runs them as a formula.
 */
@Component
public class TenantHistoryCsvWriter {

  private static final String LINE_END = "\r\n";
  private static final List<String> HEADER =
      List.of(
          "billingMonth",
          "billName",
          "lastReading",
          "currentReading",
          "consumption",
          "finalFee",
          "amountStatus",
          "paymentStatus",
          "paidDate");

  public Flux<DataBuffer> write(Flux<TenantHistoryEntry> entries, DataBufferFactory bufferFactory) {
    return Flux.concat(Flux.just(line(HEADER)), entries.map(this::row))
        .map(text -> bufferFactory.wrap(text.getBytes(StandardCharsets.UTF_8)));
  }

  private String row(TenantHistoryEntry entry) {
    return line(
        List.of(
            entry.billingPeriod().toString(),
            safeText(entry.billName()),
            number(entry.lastReading()),
            number(entry.currentReading()),
            number(entry.consumption()),
            number(entry.finalFee()),
            amountStatus(entry),
            entry.paid() ? "PAID" : "NOT_PAID",
            date(entry.paidAt())));
  }

  private String line(List<String> cells) {
    return cells.stream().map(this::escape).collect(Collectors.joining(",")) + LINE_END;
  }

  private String escape(String cell) {
    var needsQuotes = cell.contains(",") || cell.contains("\"") || cell.contains("\n") || cell.contains("\r");
    return needsQuotes ? "\"" + cell.replace("\"", "\"\"") + "\"" : cell;
  }

  private String safeText(String text) {
    if (text == null) {
      return "";
    }
    var startsLikeFormula = !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0;
    return startsLikeFormula ? "'" + text : text;
  }

  private String amountStatus(TenantHistoryEntry entry) {
    if (entry.finalFee() == null) {
      return "";
    }
    return entry.feeFinal() ? "FINAL" : "ESTIMATED";
  }

  private String number(BigDecimal value) {
    return value == null ? "" : value.toPlainString();
  }

  private String date(Instant instant) {
    return instant == null ? "" : instant.toString();
  }
}
