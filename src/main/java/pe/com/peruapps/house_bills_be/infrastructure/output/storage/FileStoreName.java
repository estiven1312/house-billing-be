package pe.com.peruapps.house_bills_be.infrastructure.output.storage;

/** Where the bytes of a file live. Stored by name with each file: do not rename. */
public enum FileStoreName {
  GRIDFS,
  /** Any S3-compatible bucket; Cloudflare R2 today (ADR 0009). */
  S3
}
