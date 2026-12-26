# Feature 8 — bill-invoice-upload

**As a** property admin, **I want** to upload the monthly invoice as a PDF or photo and enter or correct its values, **so that** the bill has its real total, consumption and unit prices before it is split.

## Acceptance Criteria
- AC1: Given an open monthly bill of my property, when I upload a PDF, JPG or PNG up to 10 MB, then the file is stored, linked to the bill (`billFileId`), and the response uses the standard structure with status `MANUAL` when no extractor is enabled.
- AC2: Given a file of another type or over 10 MB, when I upload it, then it is rejected with 400 and nothing is stored.
- AC3: Given a monthly bill, when I save the values (total charge, consumption, unit price per VARIABLE item), then they are stored and the bill becomes FULFILLED.
- AC4: Given a COMPLETED monthly bill, when I upload or edit values, then it is rejected with 409 and nothing changes (closed periods cannot be edited by tenants nor admins).
- AC5: Given a monthly bill, when I read its extraction state, then I get the standard structure: bill id, file id, status, values, and for each value whether it was read or edited.
- AC6: Given a monthly bill of a property I do not administer, when I upload, read or edit, then it is rejected (404).

## Technical notes
- `POST /api/v1/bills/monthly/{billMonthlyId}/invoice` (multipart), `GET` and `PUT /api/v1/bills/monthly/{billMonthlyId}/invoice` (ADMIN).
- `FileStoragePort` (GridFS or S3, ADR 0003 §3); extraction state model per ADR 0003 §4; standard response per §5.
- Covers `odd/tasks/bill-extraction.md` S1, S4, S6, S8.

## Out of scope
Automatic extraction (feature 9).

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR 0003 accepted for file storage and state model
- [ ] `docs/flows/bill-upload.md`
