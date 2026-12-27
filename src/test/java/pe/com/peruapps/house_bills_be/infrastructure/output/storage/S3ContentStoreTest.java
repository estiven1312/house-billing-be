package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.handler.codec.http.HttpHeaders;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.com.peruapps.house_bills_be.domain.vo.StoredFile;
import pe.com.peruapps.house_bills_be.infrastructure.config.FileStorageProperties;
import pe.com.peruapps.house_bills_be.infrastructure.config.S3StorageConfig;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.test.StepVerifier;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.model.S3Exception;

/** Runs the real S3 client over HTTP against an in-process server that keeps objects in memory. */
class S3ContentStoreTest {

  private static final String NO_SUCH_KEY = "<Error><Code>NoSuchKey</Code><Message>missing</Message></Error>";
  private static final String DENIED = "<Error><Code>AccessDenied</Code><Message>denied</Message></Error>";

  private final Map<String, byte[]> objects = new ConcurrentHashMap<>();
  private final Map<String, HttpHeaders> putHeaders = new ConcurrentHashMap<>();
  private boolean denied;
  private DisposableServer server;
  private S3AsyncClient client;
  private S3ContentStore store;

  @BeforeEach
  void setUp() {
    server =
        HttpServer.create()
            .host("127.0.0.1")
            .port(0)
            .handle(
                (request, response) -> {
                  if (denied) {
                    return response.status(403).sendString(Mono.just(DENIED));
                  }
                  if (request.method().name().equals("PUT")) {
                    putHeaders.put(request.uri(), request.requestHeaders().copy());
                    return request.receive().aggregate().asByteArray()
                        .doOnNext(bytes -> objects.put(request.uri(), bytes))
                        .then(response.status(200).send());
                  }
                  var bytes = objects.get(request.uri());
                  return bytes == null
                      ? response.status(404).sendString(Mono.just(NO_SUCH_KEY))
                      : response.status(200).header("Content-Length", String.valueOf(bytes.length)).sendByteArray(Mono.just(bytes));
                })
            .bindNow();
    var s3 = new FileStorageProperties.S3("http://127.0.0.1:" + server.port(), "auto", "house-bills", "key-id", "secret");
    var config = new S3StorageConfig();
    var properties = new FileStorageProperties(FileStoreName.S3, s3);
    client = config.s3Client(properties);
    store = config.s3ContentStore(client, properties);
  }

  @AfterEach
  void tearDown() {
    client.close();
    server.disposeNow();
  }

  @Test
  void aFileIsWrittenUnmodifiedUnderTheBucketAndReadBack() {
    // given
    var content = new byte[300_000];
    new Random(7).nextBytes(content);

    // when
    var key = store.put(new StoredFile("recibo ñ.pdf", "application/pdf", content)).block();

    // then
    var uri = "/house-bills/" + key;
    var headers = putHeaders.get(uri);
    assertAll(
        () -> assertArrayEquals(content, objects.get(uri)),
        () -> assertEquals("application/pdf", headers.get("Content-Type")),
        () -> assertTrue(headers.get("Authorization").contains("/auto/s3/aws4_request")),
        () -> assertFalse(String.valueOf(headers.get("Content-Encoding")).contains("aws-chunked")),
        () -> assertFalse(String.valueOf(headers.get("x-amz-content-sha256")).startsWith("STREAMING")),
        () -> assertArrayEquals(content, store.get(key).block()));
  }

  @Test
  void everyFileGetsItsOwnKeyWithoutItsName() {
    // given
    var file = new StoredFile("dni-12345678.pdf", "application/pdf", new byte[] {1});

    // when
    var first = store.put(file).block();
    var second = store.put(file).block();

    // then
    assertNotEquals(first, second);
    assertFalse(first.contains("dni"));
  }

  @Test
  void aMissingObjectIsEmpty() {
    StepVerifier.create(store.get("missing")).verifyComplete();
  }

  @Test
  void aRefusedRequestIsAnErrorAndNotAMissingFile() {
    // given
    denied = true;

    // when / then
    StepVerifier.create(store.get("any")).verifyError(S3Exception.class);
    StepVerifier.create(store.put(new StoredFile("a.pdf", "application/pdf", new byte[] {1}))).verifyError(S3Exception.class);
  }
}
