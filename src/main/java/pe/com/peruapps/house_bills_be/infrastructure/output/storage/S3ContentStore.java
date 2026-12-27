package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.core.BytesWrapper;
import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.core.async.AsyncResponseTransformer;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

/**
 * Bytes in an S3-compatible private bucket. The key is random and the file name stays in MongoDB,
 * so object names carry no personal data.
 */
@RequiredArgsConstructor
public class S3ContentStore implements FileContentStore {

  private final S3AsyncClient client;
  private final String bucket;

  @Override
  public FileStoreName name() {
    return FileStoreName.S3;
  }

  @Override
  public Mono<String> put(StoredFile file) {
    return Mono.defer(
        () -> {
          var key = UUID.randomUUID().toString();
          return Mono.fromFuture(
                  () ->
                      client.putObject(
                          request -> request.bucket(bucket).key(key).contentType(file.contentType()),
                          AsyncRequestBody.fromBytes(file.content())))
              .thenReturn(key);
        });
  }

  @Override
  public Mono<byte[]> get(String key) {
    return Mono.fromFuture(
            () ->
                client.getObject(
                    request -> request.bucket(bucket).key(key), AsyncResponseTransformer.toBytes()))
        .map(BytesWrapper::asByteArray)
        .onErrorResume(NoSuchKeyException.class, _ -> Mono.empty());
  }
}
