# QR Event Ticketing and Check-in Platform — Technical Specification

## 1. Scope and decisions

This specification implements the approved product intent using only:

- Frontend: React, JavaScript, HTML, CSS
- Backend: Java, Spring Boot, REST
- Database: MongoDB
- Payments: Razorpay (test mode initially, behind a provider abstraction)

The first release has one admin role, attendee accounts, online-only scanning, INR currency, English notifications, and configurable SMTP email delivery. All persisted timestamps are UTC. Each event also stores an IANA timezone (for example, `Asia/Kolkata`) for display, reminders, and reports.

Resolved business rules:

- Event capacity and ticket-type capacity are both enforced.
- Checkout reserves inventory for 15 minutes; expired holds are released.
- The event date is inclusive in its IANA timezone; after that local date ends, treat the event as `COMPLETED`, exclude it from public listings, and reject new registrations and payment-order creation. Enforce the deadline in the atomic inventory reservation as well as the application service.
- A paid checkout created before the event closes may finish only while its existing 15-minute hold is valid; do not strand a captured payment without reconciliation.
- After the first sale, capacity and prices are locked. Descriptive edits remain allowed.
- Admin manual check-in uses search or ticket ID. Corrections require a reason and cannot make canceled/refunded tickets valid.
- Event cancellation automatically refunds eligible paid tickets; failures become admin follow-up items.
- Email ticket links do not expire by time, but are revoked immediately when tickets become invalid.
- A reminder is sent 24 hours before the event.

## 2. System architecture

### Components

1. **React web client**
   - Public event pages and registration/checkout.
   - Attendee account and ticket views.
   - Admin dashboard, event management, attendee management, statistics, and camera scanner.
   - Sends bearer access tokens to REST APIs; never contains payment secrets.

2. **Spring Boot REST API**
   - Authentication and authorization.
   - Event, ticket, attendee, payment, notification, reporting, and check-in use cases.
   - Validates all business rules server-side.
   - Owns QR decoding input validation and atomic check-in.

3. **MongoDB**
   - Primary transactional store.
   - Use MongoDB transactions for multi-document order/payment/ticket operations where deployment supports replica sets.
   - Use atomic conditional updates as the final concurrency guard.

4. **Background worker within Spring Boot**
   - Expires checkout holds.
   - Sends email through the SMTP abstraction.
   - Sends 24-hour reminders.
   - Processes event-cancellation refunds and records failures.
   - Reconciles payment webhook outcomes.

5. **Razorpay**
   - Test API keys initially.
   - Browser checkout is created by the backend; webhook/signature verification is performed by the backend.

6. **SMTP provider**
   - Configurable SMTP interface.
   - Local development may use MailHog; deployment supplies encrypted SMTP credentials.

### Request and trust boundaries

The browser is untrusted. It may request actions but cannot decide price, capacity, ticket validity, payment success, or check-in success. Secrets, signing keys, Razorpay credentials, and SMTP credentials exist only in backend configuration.

## 3. MongoDB database design

### `users`

Stores attendee and admin identities.

- `_id`
- `role`: `ADMIN` or `ATTENDEE`
- `email` (normalized lowercase)
- `passwordHash`
- `emailVerified`
- `status`
- `displayName`
- `createdAt`, `updatedAt`, `lastLoginAt`

Indexes: unique `{ email: 1 }`; `{ role: 1, status: 1 }`.

### `emailVerificationTokens`

- `_id`
- `userId`
- `tokenHash`
- `expiresAt`
- `usedAt`
- `createdAt`

Indexes: unique `{ tokenHash: 1 }`; TTL `{ expiresAt: 1 }`; `{ userId: 1, usedAt: 1 }`.

### `passwordResetTokens`

Same token pattern as verification tokens. Store only a hash, use a TTL index, and mark tokens used.

### `events`

- `_id`
- `slug` (public identifier)
- `name`, `description`, `venue`
- `startAtUtc`, `endAtUtc` (or event end policy field)
- `timezone`
- `capacity`
- `confirmedCount`
- `heldCount`
- `status`: `DRAFT`, `PUBLISHED`, `CANCELED`, `ARCHIVED`
- `hasSales`
- `version`
- `createdAt`, `updatedAt`, `canceledAt`, `archivedAt`

Indexes: unique `{ slug: 1 }`; `{ status: 1, startAtUtc: 1 }`; `{ startAtUtc: 1 }`.

### `ticketTypes`

- `_id`
- `eventId`
- `name`
- `priceMinor` (integer INR paise)
- `capacity`
- `confirmedCount`
- `heldCount`
- `active`
- `createdAt`, `updatedAt`

Indexes: `{ eventId: 1, active: 1 }`; unique `{ eventId: 1, name: 1 }`.

Prices and capacities cannot be changed after `hasSales` is true.

### `orders`

- `_id`
- `orderNumber` (public, unique)
- `buyerUserId`
- `eventId`
- `items`: ticket type, quantity, unit price snapshot, subtotal
- `amountMinor`, `currency`
- `status`: `PENDING`, `PAID`, `FAILED`, `EXPIRED`, `REFUNDED`, `PARTIALLY_REFUNDED`
- `holdExpiresAt`
- `razorpayOrderId`
- `idempotencyKey`
- `createdAt`, `updatedAt`, `paidAt`

Indexes: unique `{ orderNumber: 1 }`; unique sparse `{ razorpayOrderId: 1 }`; unique `{ buyerUserId: 1, idempotencyKey: 1 }`; `{ eventId: 1, status: 1 }`; TTL/worker query on `{ holdExpiresAt: 1, status: 1 }`.

### `tickets`

One document per ticket, including every ticket in a multi-ticket order.

- `_id`
- `ticketNumber` (public reference, unique)
- `orderId`, `eventId`, `ticketTypeId`
- `buyerUserId`
- `attendeeName`, `attendeeEmail`
- `priceMinor`, `currency`
- `status`: `ISSUED`, `CHECKED_IN`, `CANCELED`, `REFUNDED`, `INVALID`
- `qrTokenHash`
- `ticketLinkTokenHash`
- `issuedAt`, `invalidatedAt`
- `checkInAt`, `checkInByAdminId`, `checkInMethod`
- `version`

Indexes: unique `{ ticketNumber: 1 }`; unique `{ qrTokenHash: 1 }`; unique sparse `{ ticketLinkTokenHash: 1 }`; `{ eventId: 1, status: 1 }`; `{ attendeeEmail: 1 }`; `{ orderId: 1 }`.

### `payments`

- `_id`
- `orderId`, `eventId`, `buyerUserId`
- `provider`: `RAZORPAY`
- `providerOrderId`, `providerPaymentId`
- `amountMinor`, `currency`
- `status`
- `signatureVerified`
- `rawEventId` (deduplication key, not sensitive card data)
- `createdAt`, `updatedAt`

Indexes: unique `{ orderId: 1 }`; unique sparse `{ providerPaymentId: 1 }`; unique sparse `{ rawEventId: 1 }`; `{ eventId: 1, status: 1 }`.

Never store card numbers, CVV, bank credentials, or full payment secrets.

### `checkInAttempts`

Append-only operational history.

- `_id`
- `eventId`, `ticketId`
- `adminId`
- `result`: `SUCCESS`, `DUPLICATE`, `INVALID`, `WRONG_EVENT`, `CANCELED`, `REFUNDED`, `NOT_FOUND`
- `reason`
- `scannedAt`
- `requestId`

Indexes: `{ eventId: 1, scannedAt: -1 }`; `{ ticketId: 1, scannedAt: -1 }`.

### `auditLogs`

- `_id`
- `actorUserId`, `actorRole`
- `action`
- `entityType`, `entityId`
- `reason`
- `metadata` (redacted, bounded)
- `createdAt`, `requestId`, `ipHash`

Indexes: `{ entityType: 1, entityId: 1, createdAt: -1 }`; `{ actorUserId: 1, createdAt: -1 }`; `{ createdAt: -1 }`.

### `notificationJobs`

- `_id`
- `type`
- `recipient`
- `userId`, `eventId`, `ticketId`
- `dedupeKey`
- `status`: `PENDING`, `SENDING`, `SENT`, `FAILED`
- `attempts`, `nextAttemptAt`, `lastError`
- `createdAt`, `sentAt`

Indexes: unique `{ dedupeKey: 1 }`; `{ status: 1, nextAttemptAt: 1 }`.

### Relationships

MongoDB references are explicit IDs: event → ticket types, orders, tickets, payments, check-ins; user → orders/tickets/audit logs. Ticket documents retain immutable event and price snapshots so historical tickets remain accurate after descriptive event changes. Do not embed unbounded attendee, ticket, audit, or check-in lists inside events.

### Data excluded from QR codes

The QR code must not contain names, email addresses, payment details, passwords, internal MongoDB documents, or mutable authorization/status data. It contains only a versioned opaque random token (or a URL carrying that token), for example `ticket.v1.<random-token>`. The backend stores only a cryptographic hash of the token and resolves the ticket server-side.

## 4. API requirements

Base path: `/api/v1`. JSON responses use consistent `{ data, error, requestId }` envelopes. Validation errors return field-level details. Protected routes require `Authorization: Bearer <access-token>`.

### Authentication

- `POST /auth/register`
- `POST /auth/verify-email`
- `POST /auth/login`
- `POST /auth/refresh`
- `POST /auth/logout`
- `POST /auth/password/forgot`
- `POST /auth/password/reset`
- `GET /auth/me`

### Public and attendee event operations

- `GET /events/{slug}`
- `POST /events/{eventId}/orders` (attendee; idempotency key required)
- `GET /orders/{orderId}`
- `POST /orders/{orderId}/payment-session`
- `POST /payments/razorpay/confirm`
- `GET /attendee/tickets`
- `GET /tickets/{ticketId}`
- `GET /tickets/link/{token}`

The public event response exposes only published event data and available inventory, never internal counts that enable bypassing capacity or payment controls.

### Razorpay webhooks

- `POST /webhooks/razorpay`

Verify the provider signature, deduplicate provider event IDs, persist the event, and process it idempotently. Do not trust browser payment success alone.

### Admin event and reporting operations

- `GET /admin/events`
- `POST /admin/events`
- `GET /admin/events/{eventId}`
- `PATCH /admin/events/{eventId}`
- `POST /admin/events/{eventId}/publish`
- `POST /admin/events/{eventId}/cancel`
- `POST /admin/events/{eventId}/archive`
- `POST /admin/events/{eventId}/ticket-types`
- `PATCH /admin/ticket-types/{ticketTypeId}`
- `GET /admin/events/{eventId}/attendees`
- `GET /admin/events/{eventId}/statistics`
- `GET /admin/events/{eventId}/attendees/export`
- `POST /admin/tickets/{ticketId}/resend`
- `POST /admin/tickets/{ticketId}/refund`
- `POST /admin/tickets/{ticketId}/manual-check-in`
- `POST /admin/tickets/{ticketId}/check-in-correction`
- `POST /admin/events/{eventId}/scan`
- `GET /admin/audit-logs`

All state-changing admin operations require audit logging and request idempotency where retries are possible.

## 5. Authentication and authorization design

- Hash passwords with a strong adaptive password hash such as BCrypt or Argon2id; never log passwords or reset tokens.
- Normalize emails before uniqueness checks.
- Require verified email before attendee registration completion and ticket issuance.
- Use short-lived signed access JWTs and rotating, revocable refresh tokens stored hashed in a server-side session collection (or equivalent persistence).
- Store refresh tokens in secure, HttpOnly, SameSite cookies where the deployment model permits; never store long-lived tokens in localStorage.
- Enforce `ADMIN` authorization on all `/admin/**` endpoints and ownership checks on attendee resources.
- Rate-limit login, password reset, verification, payment confirmation, ticket-link access, and scan endpoints.
- Revoke refresh sessions on logout, password reset, and suspected compromise.

## 6. QR ticket design

At issuance, generate at least 128 bits of cryptographically secure randomness. Encode a versioned opaque token in the QR payload. Store only `HMAC-SHA-256(serverQrSecret, token)` or an equivalent keyed hash in `qrTokenHash`. Store the email-link token separately, also hashed.

The QR is a bearer credential for lookup, not a source of truth. A decoded token is sent over TLS to the backend. The backend:

1. Validates QR format and version.
2. Hashes the presented token.
3. Looks up the unique ticket by `qrTokenHash`.
4. Loads the ticket, event, and payment/order state.
5. Applies the event and ticket validation rules.

QR contents never determine event, attendee, price, payment status, or check-in state.

## 7. Check-in validation and concurrency flow

The scanner submits `POST /admin/events/{eventId}/scan` with the decoded QR token and a client request ID.

1. Authenticate the admin and authorize access to the scanner.
2. Validate the token format and hash it.
3. Find the ticket by unique `qrTokenHash`. If absent, record `NOT_FOUND`.
4. Compare `ticket.eventId` to the path event ID. Mismatch returns `WRONG_EVENT`.
5. Confirm the ticket is issued/confirmed, the order/payment is valid where applicable, and the event is not canceled. Invalid, refunded, or canceled tickets are rejected.
6. Atomically update only an eligible ticket:
   - filter: `_id = ticketId`, `status = ISSUED`, `checkInAt does not exist`
   - update: `status = CHECKED_IN`, `checkInAt = nowUtc`, `checkInByAdminId`, `checkInMethod`, increment `version`
7. If the atomic update modifies one document, return success and write a `SUCCESS` check-in attempt and audit log.
8. If it modifies zero documents, re-read the ticket:
   - `CHECKED_IN`: return `DUPLICATE` with the original check-in time and admin identity where permitted.
   - invalid status: return its specific rejection reason.
9. Two scanners racing for the same ticket cannot both succeed: MongoDB's conditional atomic update allows only the first matching request to transition `ISSUED` to `CHECKED_IN`. A transaction may group the state change and history insert; the conditional update remains mandatory.
10. Manual check-in uses the same validation service and state transition, with `checkInMethod = MANUAL` and a required reason for corrections.

## 8. Payment and inventory flow

1. Attendee selects ticket types and quantities.
2. Backend re-reads current event/ticket-type prices and capacities; client-submitted prices are ignored.
3. Backend atomically increments `heldCount` on each ticket type and `heldCount` on the event only if both remaining capacities permit the requested quantity.
4. Create a pending order with a 15-minute `holdExpiresAt` and an idempotency key.
5. Create a Razorpay test-mode order using the server-calculated INR amount.
6. Browser completes Razorpay checkout.
7. Backend verifies Razorpay signature and amount/order identity, and accepts webhook events with deduplication.
8. In one transaction, transition payment/order to `PAID`, convert holds to confirmed counts, create exactly one ticket per quantity, generate QR/link tokens, and enqueue deduplicated email jobs.
9. On failure or expiration, release holds and mark the order/payment failed or expired.
10. A scheduled worker finds expired pending orders and releases holds idempotently.
11. Refunds transition payment/order/tickets atomically where possible, invalidate QR and link tokens, decrement confirmed counts, and enqueue outcome email. Chargebacks follow the same invalidation path.

Capacity updates must use conditional atomic increments, not read-then-write logic. Idempotency keys and unique provider IDs prevent duplicate orders, tickets, and payment processing.

## 9. Admin workflow

1. Log in and open the dashboard.
2. Create a draft event and ticket types.
3. Publish after validation of required fields, timezone, date, venue, capacity, and ticket configuration.
4. Monitor registrations, orders, revenue, inventory, payment states, and check-ins.
5. Edit descriptive fields; after sales, price and capacity edits are rejected.
6. Open the scanner, select the event, and scan attendee QR codes.
7. View success, duplicate, wrong-event, invalid, and payment-related outcomes.
8. Search attendees/tickets, resend tickets, export CSV, process refunds, or correct operational check-in errors with a reason.
9. Cancel or archive events. Cancellation triggers notifications and automatic refund processing with failure follow-up.

## 10. Attendee workflow

1. Register with name, unique email, and password.
2. Verify email.
3. Open a published public event link.
4. Choose ticket types and quantities; provide name/email for each ticket.
5. For free events, confirm registration. For paid events, complete Razorpay test checkout.
6. Receive confirmation email with secure mobile link and PDF attachment.
7. View tickets in the account and present the correct QR at the venue.
8. No attendee-initiated refund or transfer is available in the first release.

## 11. Security requirements

- TLS everywhere outside local development; enable secure headers and a strict Content Security Policy.
- Validate and normalize every request; enforce maximum lengths and upload/email/PDF bounds.
- Use parameterized MongoDB queries and reject operator-injection-shaped input.
- Keep Razorpay, JWT, HMAC, SMTP, and database credentials in environment/secret-manager configuration.
- Verify Razorpay webhook signatures and enforce amount, currency, and order matching.
- Use cryptographically secure QR/link tokens, hash them at rest, and rotate server secrets with a migration plan.
- Never put PII, payment data, mutable status, or secrets in QR payloads.
- Protect against replay through one-time check-in state and atomic conditional updates.
- Apply CSRF protection when cookie authentication is used; use strict CORS allowlists.
- Redact tokens, passwords, payment secrets, and sensitive PII from logs. Use request IDs for tracing.
- Rate-limit authentication, ticket links, scans, exports, and email sends; alert on abuse patterns.
- Audit all admin state changes, refunds, manual check-ins, corrections, resends, and event lifecycle actions.
- Restrict CSV exports to authenticated admins, stream bounded results, and avoid formula-injection values.
- Validate PDF/link access against current ticket validity so invalidated tickets cannot be used.
- Back up MongoDB, encrypt backups, define retention, and test restoration.

## 12. Deployment and operations

- Package the Spring Boot API as a container; serve the React production build through a static web server/CDN or the approved hosting layer.
- Use separate development, Razorpay test, staging, and production configurations.
- Require MongoDB replica-set capability for transactional deployments.
- Configure health/readiness endpoints, structured logs, metrics, error tracking, and alerts for payment/webhook failures, email failures, inventory inconsistencies, and check-in errors.
- Run scheduled workers with a distributed lock or idempotent job claims so multiple application instances do not duplicate work.
- Set database connection, request, webhook, and worker timeouts.
- Document environment variables, secret rotation, backup/restore, migration/index creation, and rollback procedures.
- Ensure all indexes are created and verified as part of deployment startup or a controlled release step.

## 13. Non-functional acceptance criteria

- No confirmed capacity can be exceeded under concurrent checkout requests.
- Concurrent scans of one valid ticket yield exactly one successful check-in.
- Replayed payment callbacks do not duplicate tickets or counts.
- Refunded/canceled tickets fail QR validation immediately.
- All protected operations enforce role and ownership checks.
- Events whose local date has passed reject new registration and checkout, including requests that bypass the React UI.
- All user-visible times are rendered in the event timezone while storage and audit ordering remain UTC.
- Core admin and attendee actions return actionable, stable error codes suitable for the React client.
