package pe.com.peruapps.house_bills_be.infrastructure.output.persistence.adapter;

import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.model.BillDocument;
import pe.com.peruapps.house_bills_be.infrastructure.output.persistence.repository.ReactiveBillRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class BillPersistenceAdapterTest {

  @Mock private ReactiveBillRepository repository;

  private BillPersistenceAdapter adapter() {
    return new BillPersistenceAdapter(repository, new BillDocumentMapper());
  }

  private BillDocument document(String id) {
    return new BillDocument(
        id,
        "property-1",
        "Water bill",
        "Monthly water",
        new BillDocument.Type("Water", "Water service", "m3"),
        List.of(
            new BillDocument.Item(
                "item-1", "Water", "W", "PER_CONSUME", "VARIABLE", new BigDecimal("2.50"))));
  }

  @Test
  void searchByPropertyIdReturnsThePropertyBills() {
    // given
    when(repository.findByPropertyId("property-1"))
        .thenReturn(Flux.just(document("bill-1"), document("bill-2")));

    // when / then
    StepVerifier.create(adapter().searchByPropertyId(new Id("property-1")))
        .expectNextMatches(bill -> bill.getId().equals(new Id("bill-1")))
        .expectNextMatches(bill -> bill.getId().equals(new Id("bill-2")))
        .verifyComplete();
  }

  @Test
  void findAllReturnsEveryBill() {
    // given
    when(repository.findAll()).thenReturn(Flux.just(document("bill-1")));

    // when / then
    StepVerifier.create(adapter().findAll()).expectNextCount(1).verifyComplete();
  }

  @Test
  void deleteByIdDeletesTheDocument() {
    // given
    when(repository.deleteById("bill-1")).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(adapter().deleteById(new Id("bill-1"))).verifyComplete();
  }
}
