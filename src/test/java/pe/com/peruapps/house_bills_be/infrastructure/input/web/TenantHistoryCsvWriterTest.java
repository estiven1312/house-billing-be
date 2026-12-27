package pe.com.peruapps.house_bills_be.infrastructure.input.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import pe.com.peruapps.house_bills_be.application.query.TenantHistoryEntry;
import reactor.core.publisher.Flux;

class TenantHistoryCsvWriterTest {

  private static final String HEADER =
      "billingMonth,billName,lastReading,currentReading,consumption,finalFee,amountStatus,paymentStatus,paidDate\r\n";

  private final TenantHistoryCsvWriter writer =
      new TenantHistoryCsvWriter();

  private String write(TenantHistoryEntry... entries) {
    return DataBufferUtils.join(writer.write(Flux.just(entries), DefaultDataBufferFactory.sharedInstance))
        .map(
            buffer -> {
              var text = buffer.toString(StandardCharsets.UTF_8);
              DataBufferUtils.release(buffer);
              return text;
            })
        .block();
  }

  private static TenantHistoryEntry entry(String billName) {
    return new TenantHistoryEntry(
        YearMonth.of(2026, 12),
        billName,
        new BigDecimal("100"),
        new BigDecimal("160"),
        new BigDecimal("60"),
        new BigDecimal("42.50"),
        true,
        true,
        Instant.parse("2026-12-20T10:00:00Z"));
  }

  @Test
  void noEntriesGiveOnlyTheHeaderRow() {
    assertEquals(HEADER, write());
  }

  @Test
  void aRowHasTheColumnsInOrderWithCrlfLineEndings() {
    assertEquals(
        HEADER + "2026-12,Water,100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n",
        write(entry("Water")));
  }

  @Test
  void missingValuesAreEmptyCells() {
    var entry =
        new TenantHistoryEntry(
            YearMonth.of(2026, 12), "Water", new BigDecimal("100"), null, null, null, false, false, null);
    assertEquals(HEADER + "2026-12,Water,100,,,,,NOT_PAID,\r\n", write(entry));
  }

  @Test
  void anEstimatedFeeIsWrittenWithTheEstimatedStatus() {
    var entry =
        new TenantHistoryEntry(
            YearMonth.of(2026, 12), "Water", new BigDecimal("100"), null, null, new BigDecimal("30"), false, false, null);
    assertEquals(HEADER + "2026-12,Water,100,,,30,ESTIMATED,NOT_PAID,\r\n", write(entry));
  }

  @Test
  void fieldsWithCommaQuoteOrNewlineAreQuotedAndQuotesAreDoubled() {
    assertEquals(
        HEADER
            + "2026-12,\"Water, main\",100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n"
            + "2026-12,\"The \"\"big\"\" one\",100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n"
            + "2026-12,\"two\nlines\",100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n",
        write(entry("Water, main"), entry("The \"big\" one"), entry("two\nlines")));
  }

  @Test
  void billNamesStartingWithAFormulaCharacterGetAQuotePrefix() {
    var csv = write(entry("=SUM(A1)"), entry("+1"), entry("-1"), entry("@cmd"));
    assertEquals(
        HEADER
            + "2026-12,'=SUM(A1),100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n"
            + "2026-12,'+1,100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n"
            + "2026-12,'-1,100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n"
            + "2026-12,'@cmd,100,160,60,42.50,FINAL,PAID,2026-12-20T10:00:00Z\r\n",
        csv);
  }
}
