package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.port.FileStoragePort;
import pe.com.peruapps.house_bills_be.domain.vo.FileOrigin;
import pe.com.peruapps.house_bills_be.domain.vo.Id;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import pe.com.peruapps.house_bills_be.infrastructure.config.FileStorageProperties;
import reactor.core.publisher.Mono;

/**
 * Metadata in MongoDB, bytes in the configured {@link FileContentStore} (ADR 0009). Each file
 * remembers its store, so files written before a change of provider are still found.
 */
@Component
public class FileStorageAdapter implements FileStoragePort {

  private final ReactiveStoredFileRepository repository;
  private final Map<FileStoreName, FileContentStore> stores;
  private final GridFsContentStore gridFs;
  private final FileContentStore activeStore;
  private final Clock clock;

  public FileStorageAdapter(
      ReactiveStoredFileRepository repository,
      List<FileContentStore> stores,
      GridFsContentStore gridFs,
      FileStorageProperties properties,
      Clock clock) {
    this.repository = repository;
    this.stores =
        stores.stream().collect(Collectors.toMap(FileContentStore::name, Function.identity()));
    this.gridFs = gridFs;
    this.activeStore = store(properties.provider());
    this.clock = clock;
  }

  /** The bytes go first: a failure in between leaves unreferenced bytes, never a broken file. */
  @Override
  public Mono<String> store(StoredFile file, FileOrigin origin) {
    return activeStore
        .put(file)
        .map(key -> newDocument(file, origin, key))
        .flatMap(repository::save)
        .map(StoredFileDocument::id);
  }

  @Override
  public Mono<StoredFile> read(String fileId) {
    return repository
        .findById(fileId)
        .map(this::readContent)
        .defaultIfEmpty(Mono.defer(() -> gridFs.read(fileId)))
        .flatMap(Function.identity());
  }

  @Override
  public Mono<Void> markDeleted(String fileId, Id by, Instant at) {
    return repository
        .findById(fileId)
        .map(file -> file.deleted(by.value(), at))
        .flatMap(repository::save)
        .then();
  }

  private Mono<StoredFile> readContent(StoredFileDocument file) {
    return store(file.store())
        .get(file.contentKey())
        .map(content -> new StoredFile(file.fileName(), file.contentType(), content));
  }

  private StoredFileDocument newDocument(StoredFile file, FileOrigin origin, String key) {
    return new StoredFileDocument(
        Id.generate().value(),
        file.fileName(),
        file.contentType(),
        file.content().length,
        origin.propertyId().value(),
        origin.uploadedBy().value(),
        clock.instant(),
        activeStore.name(),
        key,
        null,
        null);
  }

  private FileContentStore store(FileStoreName name) {
    var store = stores.get(name);
    if (store == null) {
      throw new IllegalStateException("File store " + name + " is not configured (storage.s3.*)");
    }
    return store;
  }
}
