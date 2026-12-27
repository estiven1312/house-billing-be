package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.com.peruapps.house_bills_be.domain.vo.FileOrigin;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import pe.com.peruapps.house_bills_be.infrastructure.config.FileStorageProperties;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class FileStorageAdapterTest {

  private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final StoredFile RECEIPT = new StoredFile("recibo ñ.pdf", "application/pdf", new byte[] {1, 2, 3});
  private static final FileOrigin ORIGIN = new FileOrigin(new Id("property-1"), new Id("user-1"));

  @Mock private ReactiveStoredFileRepository repository;
  @Mock private GridFsContentStore gridFs;
  @Mock private S3ContentStore s3;

  @BeforeEach
  void setUp() {
    lenient().when(gridFs.name()).thenReturn(FileStoreName.GRIDFS);
    lenient().when(s3.name()).thenReturn(FileStoreName.S3);
    lenient().when(repository.save(any())).thenAnswer(call -> Mono.just(call.getArgument(0)));
  }

  private FileStorageAdapter adapter(FileStoreName active) {
    return new FileStorageAdapter(
        repository, List.of(gridFs, s3), gridFs, new FileStorageProperties(active, null), CLOCK);
  }

  private static StoredFileDocument document(FileStoreName store) {
    return new StoredFileDocument(
        "file-1", "recibo ñ.pdf", "application/pdf", 3, "property-1", "user-1", NOW, store, "key-1", null, null);
  }

  @Test
  void ac2_theBytesGoToTheActiveStoreAndTheMetadataIsRecorded() {
    // given
    when(s3.put(RECEIPT)).thenReturn(Mono.just("key-1"));

    // when
    var fileId = adapter(FileStoreName.S3).store(RECEIPT, ORIGIN).block();

    // then
    var saved = ArgumentCaptor.forClass(StoredFileDocument.class);
    verify(repository).save(saved.capture());
    var file = saved.getValue();
    assertAll(
        () -> assertEquals(fileId, file.id()),
        () -> assertEquals("recibo ñ.pdf", file.fileName()),
        () -> assertEquals("application/pdf", file.contentType()),
        () -> assertEquals(3, file.size()),
        () -> assertEquals("property-1", file.propertyId()),
        () -> assertEquals("user-1", file.uploadedBy()),
        () -> assertEquals(NOW, file.uploadedAt()),
        () -> assertEquals(FileStoreName.S3, file.store()),
        () -> assertEquals("key-1", file.contentKey()),
        () -> assertNull(file.deletedAt()));
    verify(gridFs, never()).put(any());
  }

  @Test
  void nothingIsRecordedWhenTheStoreFails() {
    // given
    when(s3.put(RECEIPT)).thenReturn(Mono.error(new IllegalStateException("bucket unavailable")));

    // when / then
    StepVerifier.create(adapter(FileStoreName.S3).store(RECEIPT, ORIGIN)).verifyError(IllegalStateException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void aFileIsReadFromTheStoreItWasWrittenToEvenAfterChangingTheProvider() {
    // given
    when(repository.findById("file-1")).thenReturn(Mono.just(document(FileStoreName.GRIDFS)));
    when(gridFs.get("key-1")).thenReturn(Mono.just(new byte[] {1, 2, 3}));

    // when / then
    StepVerifier.create(adapter(FileStoreName.S3).read("file-1")).expectNext(RECEIPT).verifyComplete();
  }

  @Test
  void aProofStoredBeforeTheMetadataExistedIsStillReadFromGridFs() {
    // given
    when(repository.findById("65f0c0ffee65f0c0ffee65f0")).thenReturn(Mono.empty());
    when(gridFs.read("65f0c0ffee65f0c0ffee65f0")).thenReturn(Mono.just(RECEIPT));

    // when / then
    StepVerifier.create(adapter(FileStoreName.S3).read("65f0c0ffee65f0c0ffee65f0")).expectNext(RECEIPT).verifyComplete();
  }

  @Test
  void aRecordedFileWhoseBytesAreMissingIsEmpty() {
    // given
    when(repository.findById("file-1")).thenReturn(Mono.just(document(FileStoreName.S3)));
    when(s3.get("key-1")).thenReturn(Mono.empty());

    // when / then
    StepVerifier.create(adapter(FileStoreName.S3).read("file-1")).verifyComplete();
    verify(gridFs, never()).read(any());
  }

  @Test
  void ac5_aDeletedFileKeepsItsBytesAndRecordsWhoAndWhen() {
    // given
    when(repository.findById("file-1")).thenReturn(Mono.just(document(FileStoreName.S3)));

    // when
    StepVerifier.create(adapter(FileStoreName.S3).markDeleted("file-1", new Id("user-2"), NOW)).verifyComplete();

    // then
    var saved = ArgumentCaptor.forClass(StoredFileDocument.class);
    verify(repository).save(saved.capture());
    assertAll(
        () -> assertEquals(NOW, saved.getValue().deletedAt()),
        () -> assertEquals("user-2", saved.getValue().deletedBy()),
        () -> assertEquals("key-1", saved.getValue().contentKey()));
  }

  @Test
  void anActiveStoreThatIsNotConfiguredStopsTheApplication() {
    // when / then
    var properties = new FileStorageProperties(FileStoreName.S3, null);
    assertThrows(IllegalStateException.class,
        () -> new FileStorageAdapter(repository, List.of(gridFs), gridFs, properties, CLOCK));
  }
}
