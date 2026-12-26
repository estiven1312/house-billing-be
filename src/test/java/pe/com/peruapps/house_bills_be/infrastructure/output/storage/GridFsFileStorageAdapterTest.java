package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.ReactiveGridFsOperations;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class GridFsFileStorageAdapterTest {

  @Mock private ReactiveGridFsOperations gridFs;

  @Test
  void storeReturnsTheIdOfTheStoredFile() {
    // given
    var id = new ObjectId();
    var adapter = new GridFsFileStorageAdapter(gridFs);
    when(gridFs.store(any(Flux.class), eq("receipt.pdf"), eq("application/pdf")))
        .thenReturn(Mono.just(id));

    // when / then
    StepVerifier.create(adapter.store(new StoredFile("receipt.pdf", "application/pdf", new byte[] {1, 2})))
        .expectNext(id.toHexString())
        .verifyComplete();
  }

  @Test
  void readingAMissingFileIsEmpty() {
    // given
    var adapter = new GridFsFileStorageAdapter(gridFs);
    when(gridFs.findOne(any(Query.class))).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(adapter.read(new ObjectId().toHexString())).verifyComplete();
  }

  @Test
  void readingAnIdThatIsNotAFileIdIsEmpty() {
    // given
    var adapter = new GridFsFileStorageAdapter(gridFs);

    // when / then
    StepVerifier.create(adapter.read("not-an-object-id")).verifyComplete();
  }
}
