package pe.com.peruapps.house_bills_be.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import pe.com.peruapps.house_bills_be.infrastructure.output.storage.FileStoreName;
import pe.com.peruapps.house_bills_be.infrastructure.output.storage.S3ContentStore;

class FileStoragePropertiesTest {

  @EnableConfigurationProperties(FileStorageProperties.class)
  static class Properties {}

  private final ApplicationContextRunner context =
      new ApplicationContextRunner().withUserConfiguration(Properties.class, S3StorageConfig.class);

  @Test
  void gridFsIsTheDefaultAndNoS3ClientIsCreatedWithoutABucket() {
    context.withPropertyValues("storage.s3.bucket=").run(
        started -> {
          assertEquals(FileStoreName.GRIDFS, started.getBean(FileStorageProperties.class).provider());
          assertFalse(started.containsBean("s3ContentStore"));
        });
  }

  @Test
  void aBucketCreatesTheS3Store() {
    context
        .withPropertyValues(
            "storage.provider=s3", "storage.s3.endpoint=https://account.r2.cloudflarestorage.com",
            "storage.s3.bucket=house-bills", "storage.s3.access-key-id=id", "storage.s3.secret-access-key=secret")
        .run(started -> assertEquals(1, started.getBeansOfType(S3ContentStore.class).size()));
  }

  @Test
  void aBucketWithoutCredentialsIsRejectedAndTheSecretIsNeverPrinted() {
    // when / then
    assertThrows(IllegalArgumentException.class,
        () -> new FileStorageProperties.S3("https://account.r2.cloudflarestorage.com", "auto", "bucket", "id", " "));
    var s3 = new FileStorageProperties.S3("https://account.r2.cloudflarestorage.com", null, "bucket", "id", "top-secret");
    assertFalse(s3.toString().contains("top-secret"));
    assertEquals("auto", s3.region());
  }
}
