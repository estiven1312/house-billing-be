package pe.com.peruapps.house_bills_be.infrastructure.config;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.com.peruapps.house_bills_be.infrastructure.output.storage.S3ContentStore;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Configuration;

/**
 * The S3-compatible bucket, only when one is configured. It is created even while another provider
 * is active, so files already in the bucket stay readable.
 */
@Configuration
@EnableConfigurationProperties(FileStorageProperties.class)
public class S3StorageConfig {

  private static final String BUCKET_IS_SET = "!'${storage.s3.bucket:}'.isBlank()";
  private static final Duration CALL_TIMEOUT = Duration.ofSeconds(30);

  /** R2 rejects chunked uploads with a signature error, so they are signed as a whole. */
  @Bean
  @ConditionalOnExpression(BUCKET_IS_SET)
  public S3AsyncClient s3Client(FileStorageProperties properties) {
    var s3 = properties.s3();
    return S3AsyncClient.builder()
        .endpointOverride(URI.create(s3.endpoint()))
        .region(Region.of(s3.region()))
        .credentialsProvider(
            StaticCredentialsProvider.create(
                AwsBasicCredentials.create(s3.accessKeyId(), s3.secretAccessKey())))
        .serviceConfiguration(
            S3Configuration.builder()
                .pathStyleAccessEnabled(true)
                .chunkedEncodingEnabled(false)
                .build())
        .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
        .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
        .overrideConfiguration(override -> override.apiCallTimeout(CALL_TIMEOUT))
        .build();
  }

  @Bean
  @ConditionalOnExpression(BUCKET_IS_SET)
  public S3ContentStore s3ContentStore(S3AsyncClient s3Client, FileStorageProperties properties) {
    return new S3ContentStore(s3Client, properties.s3().bucket());
  }
}
