# Feature-by-Feature Implementation Plan

## Planning approach

Implementation will proceed module by module. Each module is a vertical slice: backend behavior, MongoDB changes, REST APIs, frontend screens, tests, and an explicit completion gate. We will complete and verify one module before starting the next.

The approved requirements in [intent.md](./intent.md), [spec.md](./spec.md), and [CLAUDE.md](./CLAUDE.md) are authoritative. No application code should be written until this plan is approved.

## Module dependency order

```text
M00 Project foundation
  -> M01 Platform API foundation
  -> M02 MongoDB persistence foundation
  -> M03 Authentication and account security
  -> M04 Event and ticket-type management
  -> M05 Public event discovery
  -> M06 Attendee registration and free tickets
  -> M07 Paid checkout and Razorpay test payments
  -> M08 Ticket issuance and delivery
  -> M09 QR scanning and check-in
  -> M10 Attendee management and refunds
  -> M11 Admin dashboard and statistics
  -> M12 Operations, security hardening, and release verification
```

M01 and M02 can proceed in parallel after M00. Every later module depends on the completed contracts and tests of the previous modules.

## Decisions to confirm before implementation

These are implementation decisions not fully specified by the approved business documents:

1. **Admin bootstrap:** recommended: a one-time environment-controlled bootstrap admin; no public admin registration.
2. **Event end time:** recommended: required end date/time, stored as UTC with the event's IANA timezone.
3. **Refresh sessions:** recommended: a dedicated `refreshSessions` collection storing hashed rotating refresh tokens.
4. **Frontend tooling:** choose a React JavaScript bootstrap and test runner without introducing TypeScript or another framework.
5. **MongoDB transactions:** use a replica-set-capable local/test MongoDB because payment, inventory, and ticket issuance require transactional tests.
6. **Cancellation refunds:** recommended: invalidate eligible tickets immediately, attempt refunds automatically, and retry/report failures idempotently.

---

# M00 — Project foundation

## Objective

Create independently runnable React and Spring Boot applications with safe configuration and the approved folder structure.

## Files to create/change

- `frontend/package.json`
- `frontend/public/`
- `frontend/src/App.js`
- `frontend/src/main.js`
- `frontend/src/api/`
- `frontend/src/components/`
- `frontend/src/layouts/`
- `frontend/src/pages/`
- `frontend/src/routes/`
- `frontend/src/hooks/`
- `frontend/src/state/`
- `frontend/src/styles/`
- `frontend/src/utils/`
- `backend/pom.xml`
- `backend/src/main/java/.../`
- `backend/src/main/resources/application.yml`
- Backend test configuration and test directories
- Root and project `.gitignore` files
- `README.md` setup instructions, if needed

## Dependencies

- None.

## Database changes

- No collections.
- Add only placeholder MongoDB configuration.

## APIs

- Establish `/api/v1`.
- Add a minimal health/readiness endpoint if required by deployment.

## Tests

- React root-render smoke test.
- Spring Boot context-load test.
- Frontend build and backend package checks.
- Configuration test proving secrets are supplied externally.

## Risks

- Introducing unapproved tools or languages.
- Committing credentials in configuration.
- Choosing tooling that makes later camera, PDF, or API testing difficult.

## Completion gate

Both applications install, build, and start independently with placeholder configuration.

---

# M01 — Platform API foundation

## Objective

Create common backend behavior used consistently by every feature module.

## Files to create/change

- `backend/src/main/java/.../config/`
- `backend/src/main/java/.../controller/`
- `backend/src/main/java/.../dto/`
- `backend/src/main/java/.../exception/`
- Request-ID filter/interceptor.
- Common response and error DTOs.
- Global validation/exception handler.
- CORS, secure-header, JSON, and UTC configuration.
- Structured logging configuration.

## Dependencies

- M00.

## Database changes

- None.
- Define UTC auditing conventions.

## APIs

- Standard response envelope: `{ data, error, requestId }`.
- Standard field-level validation errors.
- Standard errors for authentication, authorization, not found, conflict, rate limit, and server failure.
- Health/readiness endpoint behavior.

## Tests

- Request-ID propagation.
- Response/error mapping.
- Invalid JSON, invalid IDs, missing fields, oversized values, and invalid enums.
- No stack traces or secrets in responses.
- CORS and security headers.

## Risks

- Inconsistent API contracts.
- Broad exception handling hiding defects.
- Request logging exposing credentials or tokens.

## Completion gate

Every future controller can use the same response, validation, error, request-ID, and logging infrastructure.

---

# M02 — MongoDB persistence foundation

## Objective

Create the domain persistence model, repository boundaries, and indexes required by the approved specification.

## Files to create/change

- `backend/src/main/java/.../model/`
- `backend/src/main/java/.../repository/`
- MongoDB converters/auditing configuration.
- Controlled index initialization/migration code.
- Persistence enums and document mappers.

## Dependencies

- M00 and M01.

## Database changes

Create and verify these collections:

- `users`
- `emailVerificationTokens`
- `passwordResetTokens`
- `events`
- `ticketTypes`
- `orders`
- `tickets`
- `payments`
- `checkInAttempts`
- `auditLogs`
- `notificationJobs`
- `refreshSessions` if approved during M00/M01

Create the unique, TTL, lookup, status, event, attendee, audit, and deduplication indexes specified in [spec.md](./spec.md).

Rules:

- Store UTC timestamps.
- Store money as integer INR paise.
- Store normalized lowercase email.
- Store one document per ticket.
- Keep explicit references rather than unbounded arrays.
- Store hashes for passwords and tokens.
- Do not store payment-card data or sensitive provider secrets.

## APIs

- No user-facing feature endpoints.
- Provide repository contracts for later modules.

## Tests

- Repository integration tests against MongoDB.
- Index existence and uniqueness tests.
- Serialization tests for UTC and integer money.
- Tests proving raw credentials/tokens are not persisted.
- Existing-data startup test proving initialization is non-destructive.

## Risks

- Missing or incorrectly scoped unique indexes.
- Production behavior differing from local auto-index creation.
- Accidental embedded unbounded data.

## Completion gate

Required persistence documents and indexes are reproducible and repository tests pass.

---

# M03 — Authentication and account security

## Objective

Deliver verified attendee accounts and protected single-admin access.

## Files to create/change

- `backend/.../security/`
- `backend/.../controller/AuthController`
- `backend/.../service/AuthService`
- Authentication DTOs, repositories, token services, and mappers.
- Password hashing configuration.
- Admin-bootstrap mechanism.
- `frontend/src/api/auth.js`
- Central auth state, route guards, login, registration, verification, logout, forgot-password, and reset-password pages/components.

## Dependencies

- M01 and M02.
- Confirm admin bootstrap and refresh-session decisions.
- Email transport is a later module; use a fake/local adapter for this module's tests.

## Database changes

- Persist `users`.
- Persist hashed verification and reset tokens with expiry and used state.
- Persist hashed rotating refresh sessions if approved.
- Write security-related `auditLogs` where required.

## APIs

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/verify-email`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`
- `POST /api/v1/auth/password/forgot`
- `POST /api/v1/auth/password/reset`
- `GET /api/v1/auth/me`

## Tests

- Unique normalized email registration.
- Verification success, expiry, replay, and invalid token.
- Login success/failure, unverified/disabled account, and rate limits.
- Access expiry, refresh rotation, logout, password-reset revocation.
- Admin-only authorization and attendee ownership checks.
- No user enumeration in reset flows.
- No raw passwords/tokens in database or logs.
- Frontend route guards and no long-lived tokens in `localStorage`.

## Risks

- Admin self-registration.
- Email verification bypass.
- Long-lived token leakage.
- Incomplete refresh-session revocation.

## Completion gate

Admin and attendee authentication works through protected APIs and the React client, with tested role/ownership boundaries.

---

# M04 — Event and ticket-type management

## Objective

Allow an admin to configure, publish, cancel, and archive events and ticket types.

## Files to create/change

- Event/ticket-type documents, DTOs, repositories, services, controllers, and mappers.
- Lifecycle transition policy.
- Slug normalization/generation service.
- Event editor, ticket-type editor, status controls, and admin navigation.
- `frontend/src/api/adminEvents.js`
- Admin event pages/components/hooks.

## Dependencies

- M02 and M03.

## Database changes

- Persist `events` with `DRAFT`, `PUBLISHED`, `CANCELED`, and `ARCHIVED`.
- Persist `ticketTypes` with prices, capacities, active state, and counters.
- Initialize `confirmedCount`, `heldCount`, `hasSales`, and `version`.
- Write audit entries for all admin mutations.

## APIs

- `GET /api/v1/admin/events`
- `POST /api/v1/admin/events`
- `GET /api/v1/admin/events/{eventId}`
- `PATCH /api/v1/admin/events/{eventId}`
- `POST /api/v1/admin/events/{eventId}/publish`
- `POST /api/v1/admin/events/{eventId}/cancel`
- `POST /api/v1/admin/events/{eventId}/archive`
- `POST /api/v1/admin/events/{eventId}/ticket-types`
- `PATCH /api/v1/admin/ticket-types/{ticketTypeId}`

## Tests

- Required-field and event-timezone validation.
- Slug uniqueness.
- Event capacity and ticket-type capacity validation.
- Lifecycle transition matrix.
- Publish rejection for invalid/incomplete configuration.
- Descriptive edits after publication.
- Price/capacity lock when `hasSales` is true.
- Admin authorization, optimistic conflict handling, and audit records.
- React editor, status, loading, error, and confirmation states.

## Risks

- Publishing inconsistent capacities.
- Allowing prices/capacities to change after sales.
- Unsafe or colliding public slugs.
- Triggering incomplete cancellation/refund behavior.

## Completion gate

An admin can create and publish a valid event with ticket types. Cancellation/archive state is recorded, while payment/refund side effects remain owned by later modules.

---

# M05 — Public event discovery

## Objective

Expose and render only safe data for published public events.

## Files to create/change

- Public event DTOs, mapper, controller, and service.
- `frontend/src/api/publicEvents.js`
- Public event route/page, event summary, ticket-type availability, and unavailable states.
- Timezone formatting utilities.

## Dependencies

- M04.

## Database changes

- Read-only access to published `events` and active `ticketTypes`.
- No new collections.

## APIs

- `GET /api/v1/events/{slug}`

Return public event details, event-timezone display data, active ticket types, and safe availability. Never expose secrets, payment data, or unnecessary internal counters.

## Tests

- Published event by slug.
- Draft/canceled/archived/unavailable behavior.
- Inactive ticket types excluded.
- PII/token/payment/internal-data exclusion.
- UTC-to-event-timezone rendering.
- XSS-safe React rendering.

## Risks

- Treating displayed availability as a booking guarantee.
- Public caching of canceled events.
- Unsafe rich-text rendering.

## Completion gate

Visitors can view a published event, but no order or ticket can be created from this module.

---

# M06 — Attendee registration and free tickets

## Objective

Allow a verified attendee to register for free events, reserve/enforce capacity, and receive a ticket-ready order record.

## Files to create/change

- Order and free-registration DTOs, services, repositories, controllers, and transaction helpers.
- Capacity/hold service interfaces that later paid checkout will reuse.
- Ticket-issuance service contract, without QR/email implementation if those belong to M08.
- Attendee registration form and order confirmation screens.
- `frontend/src/api/orders.js`

## Dependencies

- M03, M04, and M05.
- M02 transaction-capable MongoDB.

## Database changes

- Create `orders` with status and idempotency fields.
- Create free-registration order records.
- Atomically update event and ticket-type confirmed counts.
- Create one ticket per requested quantity only after successful free registration.
- Write audit/notification job records as defined by the implementation boundary.

## APIs

- `POST /api/v1/events/{eventId}/orders` for free registration.
- `GET /api/v1/orders/{orderId}`.
- `GET /api/v1/attendee/tickets` if ticket records are already issued.

Attendee details are submitted for every ticket. Server-calculated ticket type, capacity, quantity, and price are authoritative.

## Tests

- Verified attendee registration.
- Multiple tickets with separate attendee details.
- Event and ticket-type capacity enforcement.
- Concurrent registration cannot oversell.
- Idempotent repeated order request.
- Unpublished/canceled/full event rejection.
- Ownership protection on order/ticket reads.

## Risks

- Creating tickets before all invariants are committed.
- Capacity race conditions.
- Duplicated ticket issuance on retries.
- Coupling free registration too tightly to payment-only assumptions.

## Completion gate

A verified attendee can register multiple free tickets atomically without exceeding either capacity limit, and retries do not duplicate records.

---

# M07 — Paid checkout and Razorpay test payments

## Objective

Add 15-minute inventory holds and verified Razorpay test-mode payment processing.

## Files to create/change

- Payment provider interface and Razorpay test implementation.
- Order/payment services, webhook controller, signature verifier, and idempotency handlers.
- Hold-expiry scheduler/worker.
- Payment DTOs and provider mappers.
- Checkout/payment UI and Razorpay client integration without secrets.

## Dependencies

- M02, M03, M04, M05, and M06 capacity/order contracts.
- Razorpay test credentials supplied only through environment configuration.

## Database changes

- Persist `payments`.
- Add Razorpay provider IDs and webhook-event deduplication.
- Create pending orders with `holdExpiresAt`.
- Atomically increment/decrement `heldCount`.
- Convert holds to confirmed counts only after verified payment.

## APIs

- `POST /api/v1/orders/{orderId}/payment-session`
- `POST /api/v1/payments/razorpay/confirm`
- `POST /api/v1/webhooks/razorpay`
- Existing order retrieval endpoints expose safe payment state.

## Tests

- Server-side amount/currency/order validation.
- Fifteen-minute hold creation and idempotent expiry release.
- Razorpay signature success/failure.
- Browser-confirmation and webhook race/retry handling.
- Failed, expired, duplicate, and mismatched payment events.
- Successful payment creates exactly the requested ticket quantity.
- Concurrent checkout cannot oversell.
- Provider fake tests; no real Razorpay calls.

## Risks

- Trusting browser payment success.
- Duplicate webhook ticket issuance.
- Holds not released after failure.
- Provider test behavior differing from production.

## Completion gate

Free and paid orders have correct capacity behavior, Razorpay test payments are verified server-side, and payment retries are idempotent.

---

# M08 — Ticket issuance, QR credentials, and delivery

## Objective

Issue secure per-ticket QR credentials, secure mobile links, PDF tickets, account access, and email delivery.

## Files to create/change

- Ticket document/service/controller/DTO updates.
- Cryptographic token generator and keyed-hash service.
- Ticket-link validation service.
- QR rendering and PDF generation service.
- SMTP abstraction, MailHog/local adapter, notification templates, and notification worker.
- `frontend/src/api/tickets.js`
- Attendee ticket list/detail/mobile ticket views.
- Admin resend-ticket action.

## Dependencies

- M06 and M07 ticket issuance contracts.
- M03 authentication.
- Configurable SMTP and PDF/QR library selection within the approved stack.

## Database changes

- Persist one `tickets` document per ticket.
- Store unique `ticketNumber`, `qrTokenHash`, and `ticketLinkTokenHash`.
- Store immutable event/ticket/attendee/price snapshots.
- Persist deduplicated `notificationJobs`.
- Revoke hashes or mark tickets invalid on cancellation/refund paths.

## APIs

- `GET /api/v1/attendee/tickets`
- `GET /api/v1/tickets/{ticketId}`
- `GET /api/v1/tickets/link/{token}`
- `POST /api/v1/admin/tickets/{ticketId}/resend`

## Tests

- Multi-ticket order creates unique QR/link credentials.
- QR payload contains only versioned opaque token data.
- No PII/payment/status in QR.
- Hashes, not raw tokens, are persisted.
- Ticket ownership and secure link access.
- Invalidated ticket links fail immediately.
- PDF/QR output tests.
- SMTP fake/MailHog delivery, retry, dedupe, and resend tests.
- 24-hour reminder scheduling test.

## Risks

- Token leakage in logs, URLs, PDFs, or analytics.
- Duplicate emails or ticket generation.
- Invalidated tickets remaining accessible.
- PDF/QR libraries adding unapproved dependencies or unsafe content.

## Completion gate

Every confirmed ticket has a distinct secure QR and ticket link, is available in the attendee account, and is delivered through a deduplicated email/PDF workflow.

---

# M09 — QR scanning and check-in

## Objective

Allow an authenticated admin to scan tickets online and guarantee exactly one successful check-in under concurrency.

## Files to create/change

- Check-in service, controller, DTOs, repository atomic-update methods, and result enums.
- QR token decoder/validator.
- Check-in attempt and audit mappers.
- Admin scanner page, camera lifecycle hook, scan result components, and manual scan input.
- `frontend/src/api/checkIn.js`

## Dependencies

- M03, M04, and M08.
- MongoDB atomic updates and transaction support from M02.

## Database changes

- Persist append-only `checkInAttempts`.
- Update `tickets` atomically from `ISSUED` to `CHECKED_IN`.
- Record `checkInAt`, admin ID, method, and version.
- Persist audit logs for successful scans and manual corrections.

## APIs

- `POST /api/v1/admin/events/{eventId}/scan`
- `POST /api/v1/admin/tickets/{ticketId}/manual-check-in`
- `POST /api/v1/admin/tickets/{ticketId}/check-in-correction`

## Validation flow

1. Authenticate and authorize the admin.
2. Validate QR format/version and hash the token.
3. Find the ticket by unique `qrTokenHash`.
4. Reject not-found tokens.
5. Verify the ticket `eventId` equals the selected event ID.
6. Verify ticket/order/payment/event status.
7. Atomically update only an `ISSUED` ticket with no `checkInAt`.
8. Return success only when one document is modified.
9. On zero modifications, re-read and return duplicate details or the specific invalid reason.
10. Record every attempt with request ID and timestamp.

Two scanners racing for one ticket cannot both succeed because only one atomic conditional update can match the `ISSUED` state.

## Tests

- Valid, malformed, forged, unknown, wrong-event, unpaid, canceled, refunded, and invalid QR values.
- First scan success and exact UTC check-in timestamp.
- Duplicate response includes prior check-in time.
- Two concurrent scans produce exactly one success.
- Manual search/ID check-in.
- Correction requires a reason and cannot re-enable canceled/refunded tickets.
- Camera start/stop/unmount behavior.
- Admin-only scanner access.

## Risks

- Non-atomic read-then-write check-in.
- Accepting a QR from another event.
- Allowing manual override to bypass ticket validity.
- Camera permissions and repeated scan events causing duplicate API calls.

## Completion gate

The scanner validates ticket identity, event ownership, payment/status, and duplicate state, with exactly one successful check-in under concurrency.

---

# M10 — Attendee management, refunds, and cancellation processing

## Objective

Give admins attendee/ticket/payment management and complete invalidation/refund behavior.

## Files to create/change

- Admin attendee/payment/ticket query services and controllers.
- Refund provider interface and Razorpay refund implementation.
- Cancellation refund worker, retry policy, and failure follow-up model.
- Search/filter/pagination/export-safe query code.
- Admin attendee management and refund UI.
- Notification templates for changes, cancellation, and refund outcomes.

## Dependencies

- M04, M07, M08, and M09.

## Database changes

- Update order/payment/ticket states for refunds, chargebacks, cancellation, and partial refunds.
- Invalidate QR/link credentials immediately.
- Adjust confirmed counters idempotently.
- Persist refund failure state and notification jobs.
- Keep `auditLogs` append-only.

## APIs

- `GET /api/v1/admin/events/{eventId}/attendees`
- `POST /api/v1/admin/tickets/{ticketId}/refund`
- Existing cancellation endpoint completes automatic refund processing.
- Existing resend/manual check-in endpoints integrate with management views.

## Tests

- Admin search/filter/pagination and ownership scope.
- Manual refund and idempotent retry.
- Event cancellation disables registration.
- Automatic refunds and failure follow-up.
- Immediate QR/link invalidation.
- Chargeback invalidation.
- Date/time/venue change notifications.
- Audit records include actor, timestamp, action, and reason.
- No attendee-initiated refund or transfer path.

## Risks

- Refunding twice.
- Counters becoming inconsistent after partial failure.
- Invalidated tickets remaining check-in eligible.
- Exposing excessive attendee PII in admin responses/exports.

## Completion gate

Admin-managed refunds, cancellation, invalidation, attendee search, and audit history are consistent and idempotent.

---

# M11 — Admin dashboard and event statistics

## Objective

Complete the operational dashboard with event statistics, attendee exports, payment summaries, and check-in monitoring.

## Files to create/change

- Statistics aggregation service/repository queries.
- CSV export service with formula-injection protection and bounded streaming.
- Admin dashboard widgets/pages and filters.
- `frontend/src/api/statistics.js`
- `frontend/src/api/adminAttendees.js`

## Dependencies

- M04, M07, M09, and M10.

## Database changes

- Read aggregations from events, ticket types, orders, payments, tickets, check-in attempts, and audit logs.
- No denormalized statistics collection unless a performance decision is approved and consistency rules are documented.

## APIs

- `GET /api/v1/admin/events/{eventId}/statistics`
- `GET /api/v1/admin/events/{eventId}/attendees/export`
- `GET /api/v1/admin/audit-logs`

Metrics include registrations/sales, revenue, payment status, capacity remaining, check-in count/rate, and useful status/time breakdowns.

## Tests

- Aggregation accuracy across free, paid, refunded, canceled, and checked-in tickets.
- Check-in rate and remaining capacity.
- Pagination/filter bounds.
- CSV escaping, formula-injection prevention, and export authorization.
- Dashboard loading/error/empty states.

## Risks

- Counting held, failed, refunded, or canceled records incorrectly.
- Slow unbounded aggregation/export queries.
- PII leakage through CSV.

## Completion gate

An admin can monitor the complete event lifecycle and export bounded, authorized attendee data with accurate metrics.

---

# M12 — Operations, security hardening, and release verification

## Objective

Verify the full platform against the approved specification and prepare it for controlled deployment.

## Files to create/change

- Deployment/container configuration approved by the repository setup.
- Environment variable documentation.
- Health/readiness, metrics, structured logging, and alert configuration.
- Backup/restore runbook.
- Integration and end-to-end fixtures.
- `README.md` operational setup and rollback instructions.

## Dependencies

- M00 through M11.

## Database changes

- Verify all required indexes and TTL indexes in a clean and existing database.
- Verify replica-set transaction behavior.
- Verify backup encryption, retention, and restoration.

## APIs

- Full API contract verification under `/api/v1`.
- Security checks for every protected route.
- Webhook retry and idempotency verification.

## Tests

- Full backend unit/integration/API suite.
- Full frontend build/test suite.
- End-to-end path:
  - admin bootstrap/login
  - create/configure/publish event
  - attendee registration/verification
  - free registration and paid Razorpay test checkout
  - ticket email/account access
  - QR scan and duplicate rejection
  - refund/cancellation invalidation
  - statistics/export
- Concurrent checkout and concurrent scan tests.
- Security regression tests for injection, rate limits, token leakage, CORS/CSRF, authorization, and public data exposure.
- Failure tests for webhook, refund, SMTP, worker, and database retry behavior.

## Risks

- Unit tests passing while MongoDB concurrency differs in deployment.
- Environment-specific cookie, CORS, timezone, SMTP, or JWT errors.
- Background workers duplicating jobs across instances.
- Production credentials or test mode being misconfigured.

## Completion gate

All approved flows are verified end-to-end, security and concurrency invariants hold, operations are documented, and the deployment can be monitored and restored.

---

## Module completion rules

Before moving to the next module:

1. The module's backend, database, API, frontend, and tests are complete.
2. Its completion gate passes.
3. Existing tests and builds remain green.
4. No secrets, generated output, or real attendee/payment data are committed.
5. Database indexes and migrations are reproducible and non-destructive.
6. Deferred features are not exposed through partial or unverified UI/API paths.
7. Any required change to [intent.md](./intent.md), [spec.md](./spec.md), or [CLAUDE.md](./CLAUDE.md) is approved before implementation.

## Never change without approval

- Approved technology stack and module order.
- Single-admin role model and verified attendee accounts.
- No guest checkout, transfers, waitlist, overselling, offline scanning, or attendee-initiated refunds.
- Event plus ticket-type capacity enforcement.
- Fifteen-minute payment holds.
- Price/capacity lock after first sale.
- One unique QR credential per ticket.
- Server-side QR resolution and exclusion of PII/payment/status from QR data.
- Atomic one-success check-in behavior and duplicate rejection.
- Immediate invalidation after refund, cancellation, or chargeback.
- UTC persistence plus event-specific IANA timezone handling.
- Required MongoDB collections/indexes and append-only audit/check-in histories.
- API base path, authentication boundaries, webhook verification, and idempotency.
- Password/token hashing, secret handling, logging redaction, backups, and monitoring requirements.
