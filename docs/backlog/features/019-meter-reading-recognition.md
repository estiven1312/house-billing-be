# Feature 19 — meter-reading-recognition

**As a** tenant or property admin, **I want** the reading filled in automatically from the meter photo I upload, **so that** entering it is faster and has fewer typing mistakes.

## Acceptance Criteria
- AC1: Given the options (a multimodal AI model with structured output, as in feature 9 / ADR 0003; a cloud OCR service; on-device recognition), when the approach is chosen, then an accepted ADR compares accuracy on real meter photos, cost per photo, latency and privacy.
- AC2: Given the flag `METER_OCR` is on for the property, when I upload a meter photo (feature 16), then recognition starts in the background, the reading field can show a loader and I can type meanwhile; when it finishes, the field is pre-filled with the suggested reading and a confidence, stays editable, and nothing is saved until I send it (user: "it should autocomplete or showing a loader but the user can edit").
- AC3: Given the flag is off, when I upload a meter photo, then it works as in feature 16 and no recognition is called.
- AC4: Given recognition fails, times out or is not confident, when it ends, then the photo is still saved, the result says it could not read the meter, and I type the reading; the upload never fails because of recognition.
- AC5: Given a saved reading, when it is recorded in the history, then it says whether it was read from the photo, typed, or a correction of the suggestion.
- AC6: Given a suggestion, when the reading is sent, then the existing rules still apply: current ≥ previous (400), a verified reading cannot be changed by the tenant (409, feature 16), and COMPLETED periods are read-only (409).

## Technical notes
- `MeterReadingRecognitionPort` with the adapter chosen in the ADR; reuse the AI provider setup of feature 9 where possible.
- Flag `METER_OCR` per property (ADR 0006), exposed next to `AI_EXTRACTION` in `GET /api/v1/me/capabilities`.
- Asynchronous: the photo upload returns a recognition id; the client polls `GET …/reading/recognitions/{id}` (or receives it through a stream) with status `PENDING` / `DONE` / `FAILED`, value and confidence; timeout configurable.
- Photo stored through the shared file storage (feature 17); reading source (`PHOTO` / `TYPED` / `CORRECTED`) stored with the reading (feature 16 history).

## Out of scope
Several meters in one photo; dial (non-digital) meters.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR for meter reading recognition accepted; `docs/flows/meter-reading-recognition.md`
