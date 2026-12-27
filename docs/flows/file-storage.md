# File storage flow

Status: working (GridFS by default, S3-compatible bucket when configured). Backlog feature 17 (`docs/backlog/features/017-file-storage.md`), [ADR 0009](../decisions/0009-file-storage-draft.md).

Uploaded files go through one port, `FileStoragePort`. Payment proofs use it today; invoices, contracts and meter photos will. The use case that calls the port decides who may store or read a file.

```mermaid
sequenceDiagram
    participant UC as Use case
    participant A as FileStorageAdapter
    participant S as FileContentStore (GridFS or S3)
    participant M as stored_files (MongoDB)

    Note over UC: ownership already checked
    UC->>A: store(file, property + uploader)
    A->>S: put(bytes) in the active store
    S-->>A: key
    A->>M: save(metadata, store name, key)
    A-->>UC: file id
    UC->>A: read(file id)
    A->>M: findById
    alt metadata found
        A->>S: get(key) from the store named in the metadata
    else stored before the metadata existed
        A->>S: read the whole file from GridFS
    end
    A-->>UC: name, type and bytes, or empty
```

## Rules

- **Metadata** (`stored_files`): id, file name, content type, size, property, uploader, upload date, store, key, and who deleted it and when.
- **Types and size** are checked before the port is called (see [tenant-payment.md](tenant-payment.md)): PDF, PNG or JPEG by the file's first bytes, at most 10 MB, else 400 and nothing is stored.
- **Private:** object keys are random and carry no file name. There are no public or pre-signed links; bytes always go through the backend.
- **Nothing is erased:** replacing a file writes a new one and marks the old one as deleted, still readable by id.

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `STORAGE_PROVIDER` | `gridfs` | where new files go: `gridfs` or `s3` |
| `STORAGE_S3_ENDPOINT` | | for R2, `https://<account-id>.r2.cloudflarestorage.com` |
| `STORAGE_S3_REGION` | `auto` | R2 uses `auto` |
| `STORAGE_S3_BUCKET` | | a private bucket; blank means no S3 store |
| `STORAGE_S3_ACCESS_KEY_ID`, `STORAGE_S3_SECRET_ACCESS_KEY` | | an API token limited to that bucket |

A bucket without endpoint or keys, or `STORAGE_PROVIDER=s3` without a bucket, stops the application at startup.

## Changing the provider

- **GridFS to R2 or back:** change `STORAGE_PROVIDER` and keep the S3 settings while files remain in the bucket. Old files are read from the store they were written to.
- **R2 to another S3-compatible bucket:** copy the objects with the same keys, then change the S3 settings. Both are the store `S3`, and only one bucket is configured at a time.
- **Another kind of provider:** one new `FileContentStore` and one new `FileStoreName`.

## Known limitations

- If saving the metadata, or the record that links the file, fails after the bytes were written, unreferenced bytes remain.
- A file is held in memory while it is sent (at most 10 MB).
- Calls to the bucket time out after 30 seconds and answer 500.
