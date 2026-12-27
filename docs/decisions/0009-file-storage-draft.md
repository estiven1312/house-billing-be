# 0009. File storage: Cloudflare R2 behind a port

**Status:** Draft
**Date:** 2026-12-26
**Related:** `odd/tasks/billing-invoices-access.md` (S1, T2), backlog feature 17, supersedes section 3 of ADR 0003

## Context

- User (2026-12-26): "r2 from cloudflare. but it could change so clean architecture should fit in this."
- Payment proofs are already stored through `FileStoragePort` with a MongoDB GridFS adapter, chosen as temporary. Invoices, contracts and meter photos come next.
- Files hold personal data, so they are private: the backend checks who may read a file and returns its bytes.
- Local development must work without a cloud account (feature 17 AC6).

## Options

| | GridFS | Cloudflare R2 | AWS S3 | MinIO (own server) | Google Cloud Storage |
|---|---|---|---|---|---|
| Cost | part of the database size and its backups | $0.0185 per GB-month from 2027-01-01, first 10 GB-month free, no egress charge | storage and egress charged (not checked) | our own server and disks | storage and egress charged (not checked) |
| Limits | 16 MB documents split in chunks | 4.995 GiB per single upload, key up to 1,024 bytes | not checked | own disks | not checked |
| Backup | with the database | 11 nines of designed durability; **no bucket versioning** | versioning available | ours to run | versioning available |
| Local development | the MongoDB already running | needs an account | needs an account or an emulator | a container | needs an account or an emulator |
| API | MongoDB driver | S3-compatible | S3 | S3-compatible | its own, with S3 interoperability |

R2 facts checked on 2026-12-26: [pricing](https://developers.cloudflare.com/r2/pricing/), [limits](https://developers.cloudflare.com/r2/platform/limits/), [durability](https://developers.cloudflare.com/r2/reference/durability/), [S3 compatibility](https://developers.cloudflare.com/r2/api/s3/api/), [AWS SDK for Java](https://developers.cloudflare.com/r2/examples/aws/aws-sdk-java/). Those pages do not say whether objects are encrypted at rest.

## Decision

**Cloudflare R2, reached through the S3 API** (user's choice), with these rules:

1. The domain and the use cases only know `FileStoragePort`. Nothing outside `infrastructure/output/storage` names R2, S3 or GridFS.
2. The adapter speaks plain S3 and gets endpoint, region, bucket and keys from configuration. Moving to AWS S3 or MinIO means copying the objects and changing configuration; another kind of provider is one new class.
3. File metadata (name, type, size, property, uploader, dates) lives in MongoDB, in `stored_files`. The bucket only holds bytes under a random key, so no personal data is in object names.
4. Each metadata document names the store that holds the bytes. After a change between GridFS and S3, old files are still read from where they are. Two S3-compatible buckets share the name `S3`, so moving between them needs a copy.
5. GridFS stays as the default store, for local development and for proofs already stored.
6. Bytes go through the backend, not through pre-signed links, so every download passes the ownership check.
7. R2 has no versioning, so an object is never overwritten or deleted: replacing a file writes a new one and marks the old one as deleted (feature 14).

Rejected: GridFS for production (files grow the database and its backups), MinIO (a server to run).

## Consequences

- New dependency: AWS SDK for Java v2 (`s3`, asynchronous client).
- Production needs a bucket and an API token limited to it, given through environment variables.
- A crash between writing the bytes and the metadata leaves an unreferenced object; it costs storage and exposes nothing.
- Files up to 10 MB are held in memory while they are sent, as today.

## Open questions

1. Is pre-signed download worth it later, if traffic through the backend grows?
