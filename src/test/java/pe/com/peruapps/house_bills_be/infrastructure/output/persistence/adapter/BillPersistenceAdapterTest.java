package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.entity.Bill;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveBillRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class BillPersistenceAdapterTest {

  private static final Instant DELETED_AT = Instant.parse("2026-12-26T10:00:00Z");

  @Mock private ReactiveBillRepository repository;

  private BillPersistenceAdapter adapter() {
    return new BillPersistenceAdapter(repository, new BillDocumentMapper());
  }

  private BillDocument document(String id) {
    return document(id, null, null);
  }

  private BillDocument document(String id, Instant deletedAt, String deletedBy) {
    return new BillDocument(
        id,
        "property-1",
        "Water bill",
        "Monthly water",
        new BillDocument.Type("Water", "Water service", "m3"),
        List.of(
            new BillDocument.Item(
                "item-1", "Water", "W", "PER_CONSUME", "VARIABLE", new BigDecimal("2.50"))),
        deletedAt,
        deletedBy);
  }

  @Test
  void searchByPropertyIdHidesDeletedBillsUnlessAsked() {
    // given
    var deleted = document("bill-2", DELETED_AT, "admin-1");
    when(repository.findByPropertyIdAndDeletedAtIsNull("property-1")).thenReturn(Flux.just(document("bill-1")));
    when(repository.findByPropertyId("property-1")).thenReturn(Flux.just(document("bill-1"), deleted));

    // when / then
    StepVerifier.create(adapter().searchByPropertyId(new Id("property-1"), false).map(Bill::getId))
        .expectNext(new Id("bill-1"))
        .verifyComplete();
    StepVerifier.create(adapter().searchByPropertyId(new Id("property-1"), true).map(Bill::isDeleted))
        .expectNext(false, true)
        .verifyComplete();
  }

  @Test
  void findAllNotDeletedAsksOnlyForNotDeletedBills() {
    // given
    when(repository.findByDeletedAtIsNull()).thenReturn(Flux.just(document("bill-1")));

    // when / then
    StepVerifier.create(adapter().findAllNotDeleted()).expectNextCount(1).verifyComplete();
  }

  @Test
  void theDeletionIsStoredAndReadBack() {
    // given
    var deleted = document("bill-1", DELETED_AT, "admin-1");
    when(repository.findById("bill-1")).thenReturn(Mono.just(deleted));
    when(repository.save(deleted)).thenReturn(Mono.just(deleted));

    // when / then
    StepVerifier.create(adapter().findById(new Id("bill-1")).flatMap(adapter()::save))
        .assertNext(bill -> assertAll(
            () -> assertEquals(DELETED_AT, bill.getDeletedAt().orElseThrow()),
            () -> assertEquals(new Id("admin-1"), bill.getDeletedBy().orElseThrow())))
        .verifyComplete();
  }
}
