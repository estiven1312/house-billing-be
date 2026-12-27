package pe.com.peruapps.house_bills_be.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import pe.com.peruapps.house_bills_be.infrastructure.output.storage.FileStoreName;

/** File storage settings under the {@code storage} prefix; new files go to {@code provider}. */
@ConfigurationProperties(prefix = "storage")
public record FileStorageProperties(FileStoreName provider, S3 s3) {

  public FileStorageProperties {
    provider = provider == null ? FileStoreName.GRIDFS : provider;
  }

  /** An S3-compatible bucket. Not used while {@code bucket} is blank. */
  public record S3(
      String endpoint, String region, String bucket, String accessKeyId, String secretAccessKey) {

    public S3 {
      region = isBlank(region) ? "auto" : region;
      if (!isBlank(bucket)
          && (isBlank(endpoint) || isBlank(accessKeyId) || isBlank(secretAccessKey))) {
        throw new IllegalArgumentException(
            "storage.s3 needs endpoint, access-key-id and secret-access-key when a bucket is set");
      }
    }

    private static boolean isBlank(String value) {
      return value == null || value.isBlank();
    }

    @Override
    public String toString() {
      return "S3[endpoint=" + endpoint + ", region=" + region + ", bucket=" + bucket + ", credentials=****]";
    }
  }
}
