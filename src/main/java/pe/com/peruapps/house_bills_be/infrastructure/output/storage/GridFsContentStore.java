package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import com.mongodb.client.gridfs.model.GridFSFile;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.ReactiveGridFsOperations;
import org.springframework.stereotype.Component;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Bytes in MongoDB GridFS (bucket {@code spring.data.mongodb.gridfs.bucket}): the default store,
 * which needs no cloud account.
 */
@Component
@RequiredArgsConstructor
public class GridFsContentStore implements FileContentStore {

  private static final String CONTENT_TYPE_KEY = "_contentType";
  private static final String UNKNOWN_TYPE = "application/octet-stream";

  private final ReactiveGridFsOperations gridFs;

  @Override
  public FileStoreName name() {
    return FileStoreName.GRIDFS;
  }

  @Override
  public Mono<String> put(StoredFile file) {
    Flux<DataBuffer> content = Flux.just(DefaultDataBufferFactory.sharedInstance.wrap(file.content()));
    return gridFs.store(content, file.fileName(), file.contentType()).map(ObjectId::toHexString);
  }

  @Override
  public Mono<byte[]> get(String key) {
    return read(key).map(StoredFile::content);
  }

  /** The whole file: proofs stored before {@code stored_files} have their metadata only here. */
  public Mono<StoredFile> read(String fileId) {
    if (!ObjectId.isValid(fileId)) {
      return Mono.empty();
    }
    return gridFs
        .findOne(Query.query(Criteria.where("_id").is(new ObjectId(fileId))))
        .flatMap(this::toStoredFile);
  }

  private Mono<StoredFile> toStoredFile(GridFSFile file) {
    String contentType =
        file.getMetadata() == null
            ? UNKNOWN_TYPE
            : file.getMetadata().getString(CONTENT_TYPE_KEY) == null
                ? UNKNOWN_TYPE
                : file.getMetadata().getString(CONTENT_TYPE_KEY);
    return gridFs
        .getResource(file)
        .flatMap(resource -> DataBufferUtils.join(resource.getDownloadStream()))
        .map(
            buffer -> {
              byte[] bytes = new byte[buffer.readableByteCount()];
              buffer.read(bytes);
              DataBufferUtils.release(buffer);
              return new StoredFile(file.getFilename(), contentType, bytes);
            });
  }
}
