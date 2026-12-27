# 0002. Login attempt events published asynchronously for later analysis

**Status:** Draft
**Date:** 2026-12-25
**Related:** `odd/tasks/login-auth.md` (S16, T11), ADR 0001 (findings 3–5 of its adversarial review), `docs/flows/authentication.md`

## Context

- User request (2026-12-25): "create a collection of historical login_attemps, where you can save metadata such as geografical position (lat and long coordinates), time if trhey are available)".
- User request (2026-12-25): "for the history, add the use of kafka or rabbit (an async) to store in another db or microservice the result of login_attemps. The main purpose of this is to evaluate in a future version with AI the ilegitimate attempts depending on a user :)".
- **Scope conflict:** on 2026-12-20 the user decided "Kafka is out of scope" and the `infrastructure/output/kafka` folder, README and CLAUDE.md mentions were removed. This request reopens it, for login events only. Accepting this ADR updates that scope decision.
- The purpose is a **per-user history for a future AI model** that tells legitimate from illegitimate attempts. That means: events keyed by user, kept long enough to train and re-score, replayable when the model changes.
- Constraints: lockout stays in `login_attempts` (ADR 0001) and must not depend on the broker; security mechanics stay out of the domain (an application port, `LoginEventPublisherPort`); latitude, longitude, IP and email are personal data (Peru, Ley 29733).
- This API only **produces** the events. The consumer (another database or microservice, and the AI) is out of this repository.

## Options

### Broker

#### K. Kafka

- Topic `auth.login-attempts`, key `userId` (or the pseudonymous email key when the user is unknown), so one user's events stay ordered in one partition.
- **Pros:** the log is kept (retention by time/size), so the AI side can replay the whole history when the model or features change; per-key ordering fits "depending on a user"; the standard input for stream processing and ML feature pipelines.
- **Cons:** heavier to run (a broker in KRaft mode even for local/dev); new dependency (`spring-kafka` / reactor-kafka); reverses the 2026-12-20 scope decision.

#### R. RabbitMQ

- Exchange `auth`, routing key `login.attempt`, a durable queue owned by the consumer.
- **Pros:** lighter to run; simple; good for "deliver this to one service".
- **Cons:** a message is removed once consumed: no replay for retraining unless the consumer stores everything itself; per-user ordering is not guaranteed with several consumers; RabbitMQ Streams adds replay but is a less common setup.

### Delivery from this API (independent of the broker)

#### P1. Publish directly after the login outcome (fire-and-forget)

- **Pros:** least code.
- **Cons:** a broker outage or a restart loses events silently; the review's finding 4 (complete vs lossy) applies unchanged.

#### P2. Transactional outbox in MongoDB + relay (recommended)

- The login writes the event to a `login_events_outbox` collection (one insert, same MongoDB); a relay publishes pending rows to the broker and marks them sent; a TTL removes sent rows.
- **Pros:** the broker can be down without losing events or slowing the login beyond one insert; at-least-once delivery (the consumer de-duplicates by `eventId`); the outbox also works as the local buffer the review asked for.
- **Cons:** one more collection and a relay (`@Scheduled` or a change stream); at-least-once means duplicates.

## Proposed event (version 1)

| Field | Notes |
|---|---|
| `eventId` | UUID, for de-duplication |
| `schemaVersion` | `1` |
| `occurredAt` | server clock |
| `userId` | `null` when the email is unknown |
| `emailKey` | keyed hash (HMAC) of the normalized email, never the raw email (review finding 5) |
| `outcome` | `SUCCESS`, `INVALID_CREDENTIALS`, `UNKNOWN_EMAIL`, `LOCKED`, `ACCOUNT_INACTIVE` |
| `ip`, `userAgent` | from the HTTP request |
| `clientTime` | optional, from the request, marked client-reported |
| `location` | optional `{latitude, longitude}` from the request, marked client-reported, never used for security decisions |

## Decision

Decided on 2026-12-26 by Claude on the user's instruction ("what happen here, let me know and decide now"). Stays a draft until the user has seen the adversarial review and accepts it.

**Postponed.** No feature being built needs a login history or a broker, and running Kafka or RabbitMQ has a cost from the first day. The lockout of ADR 0001 is unaffected. Reopen it when the analysis of login attempts is scheduled; the outbox (P2) stays the preferred delivery, and the open questions stay open.

## Consequences (to fill once decided)

- Reverses the 2026-12-20 "no Kafka" scope decision if K is chosen (README, CLAUDE.md, agents).
- New application port `LoginEventPublisherPort`; the login use case reports each outcome to it.
- Login body accepts optional `location` and `clientTime`.
- Local/dev setup needs the broker (docker compose).
- `docs/flows/authentication.md` gets an events section.

## Open questions

1. Broker: Kafka (replay for retraining) or RabbitMQ (lighter, no replay)?
2. Delivery: outbox (P2) or direct publish (P1)?
3. Retention on the broker and in the consumer: a privacy limit is still needed (finding 5), even if the purpose is training.
4. Is precise location needed for the AI, or is IP-based region enough?

## Input from the ADR 0001 adversarial review

| # | Concern | Severity | How it maps here |
|---|---|---|---|
| 3 | History can start without its TTL index (`SecurityIndexInitializer` is async and only logs errors). | high | With P2 the only local store is the outbox; its TTL removes sent rows only. The long-term store and its retention move to the consumer. |
| 4 | History promises complete capture and lossy delivery at once. | medium | P1 is lossy and must say so; P2 gives at-least-once without delaying login beyond one insert. |
| 5 | 180 days of identifiable data beyond the stated need. | medium | The need is now stated (AI scoring per user). Still: `emailKey` instead of raw email, location optional and client-reported, retention to be set (open question 3). |
