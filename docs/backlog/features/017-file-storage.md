# Feature 17 — file-storage

**As a** property admin or tenant, **I want** the files I upload (invoices, payment proofs, contracts, meter photos) stored safely in one place, **so that** they can be shown later only to the people allowed to see them.

## Acceptance Criteria
- AC1: Given the options (MongoDB GridFS, an S3-compatible bucket such as AWS S3, MinIO or Cloudflare R2, Google Cloud Storage), when the decision is made, then it is recorded as an accepted ADR with cost, limits, backup and local-development setup compared.
- AC2: Given an uploaded file (PDF, JPEG, PNG) within the size limit, when it is stored, then it gets an id, and its type, size, owner property and uploader are recorded.
- AC3: Given a file type that is not allowed or a file over the size limit, when it is uploaded, then it is rejected with 400 and nothing is stored.
- AC4: Given a stored file, when a user allowed to see it requests it, then it is returned (or a short-lived link to it); anyone else is rejected (404).
- AC5: Given a file is replaced or its record deleted, when that happens, then the old file is kept as history (soft delete, feature 14), not erased.
- AC6: Given local development, when the app starts, then the storage works without a cloud account (GridFS, or MinIO in Docker).

## Technical notes
- Application port `FileStoragePort` (store, read, link, softDelete), adapter chosen by the ADR; reused by features 3, 8, 12, 16. Supersedes the storage section (F1/F2) of ADR 0003.
- Bucket option: private bucket, short-lived pre-signed URLs, file metadata in MongoDB; GridFS option: no extra service, but files count against the database size and backups.
- Size limit proposed 10 MB; content type checked from the file bytes, not only the name.

## Out of scope
Virus scanning; image resizing or thumbnails.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR for file storage accepted; `docs/flows/file-storage.md`
