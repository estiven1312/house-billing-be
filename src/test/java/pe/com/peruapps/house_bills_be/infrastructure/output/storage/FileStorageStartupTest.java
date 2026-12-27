package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.mongodb.gridfs.ReactiveGridFsOperations;
import pe.com.peruapps.house_bills_be.infrastructure.config.S3StorageConfig;

class FileStorageStartupTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(S3StorageConfig.class, GridFsContentStore.class, FileStorageAdapter.class)
          .withBean(ReactiveStoredFileRepository.class, () -> mock(ReactiveStoredFileRepository.class))
          .withBean(ReactiveGridFsOperations.class, () -> mock(ReactiveGridFsOperations.class))
          .withBean(Clock.class, Clock::systemUTC);

  @Test
  void startsOnGridFsWithoutS3Settings() {
    // given / when
    runner.withPropertyValues("storage.provider=gridfs", "storage.s3.bucket=")
        // then
        .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(S3ContentStore.class));
  }

  @Test
  void refusesS3ProviderWithoutABucket() {
    // given / when
    runner.withPropertyValues("storage.provider=s3", "storage.s3.bucket=")
        // then
        .run(context -> assertThat(context).getFailure()
            .hasStackTraceContaining("File store S3 is not configured"));
  }

  @Test
  void refusesABucketWithoutKeysAndDoesNotPrintTheSecret() {
    // given / when
    runner.withPropertyValues("storage.s3.bucket=b", "storage.s3.endpoint=http://localhost:9",
            "storage.s3.secret-access-key=SECRETMARK")
        // then
        .run(context -> assertThat(context).getFailure()
            .hasStackTraceContaining("storage.s3 needs endpoint")
            .satisfies(failure -> {
              var trace = new StringWriter();
              failure.printStackTrace(new PrintWriter(trace));
              assertThat(trace.toString()).doesNotContain("SECRETMARK");
            }));
  }
}
