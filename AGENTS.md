# QR Event Ticketing and Check-in Platform

## Project overview

This project is a production-quality QR-based event ticketing and venue check-in platform.

The platform supports:

- A single administrator role with event, attendee, payment, ticket, reporting, and check-in management.
- Verified attendee accounts and public links for published events.
- Free registrations and paid ticket purchases.
- Multiple ticket types, separate attendee details per ticket, and multiple tickets per order.
- One unique QR credential per issued ticket.
- Online admin scanning with duplicate-check-in prevention.
- Razorpay INR test-mode payments behind a provider abstraction.
- Secure mobile ticket links, PDF ticket email attachments, account ticket access, reminders, and configurable SMTP.

The approved product and technical requirements are documented in [intent.md](./intent.md) and [spec.md](./spec.md). Those documents are authoritative.

## Technology stack

Use only the approved stack:

- Frontend: React, JavaScript, HTML, CSS.
- Backend: Java with Spring Boot.
- Communication: JSON REST APIs.
- Database: MongoDB.
- Payments: Razorpay, initially in test mode.
- Email: configurable SMTP provider; MailHog is suitable for local development.

Do not introduce TypeScript, another frontend framework, a server-rendered frontend, another backend language/framework, SQL, or another payment/database platform without explicit approval.

## Target folder structure

Keep frontend and backend independently buildable:

```text
/
  frontend/
    package.json
    public/
    src/
      api/
      components/
      layouts/
      pages/
      routes/
      hooks/
      state/
      styles/
      utils/
      App.js
      main.js
  backend/
    pom.xml
    src/
      main/
        java/.../
          config/
          controller/
          dto/
          exception/
          model/
          repository/
          security/
          service/
          integration/
          scheduler/
        resources/
          application.yml
      test/
        java/.../
  README.md
  AGENTS.md
  intent.md
  spec.md
```

Use feature-oriented packages when a feature spans multiple layers, but retain clear boundaries between controllers, services, repositories, integrations, and security. Do not place business logic in React components or Spring controllers.

## Coding conventions

### General

- Prefer small, explicit functions and meaningful names.
- Keep changes focused; do not refactor unrelated code.
- Follow existing formatter, linter, and project configuration.
- Do not add dependencies when the platform or standard library is sufficient.
- Never commit secrets, local credentials, generated build output, or real attendee/payment data.
- Use UTC for persisted timestamps and an IANA timezone on every event for user-facing display and scheduling.
- Use integer INR paise for monetary values; never use floating-point money arithmetic.
- Return stable, documented error codes rather than exposing exception messages or stack traces.
- Validate at every trust boundary, including request bodies, path parameters, query filters, webhook payloads, and decoded QR values.

### Java/Spring Boot

- Controllers handle HTTP concerns only and delegate to services.
- Services own business rules and transaction boundaries.
- Repositories contain persistence queries only.
- Use DTOs for API input/output; do not expose MongoDB documents directly.
- Use explicit enums for lifecycle and payment states.
- Use constructor injection.
- Centralize validation and exception-to-response mapping.
- Use structured logging with request IDs; never log passwords, bearer tokens, QR tokens, reset tokens, payment signatures, or secrets.
- Use idempotency keys and provider event IDs for retryable operations.
- Use MongoDB transactions for multi-document state changes where supported, with atomic conditional updates as the concurrency safeguard.

### React/JavaScript

- Keep components presentational where possible; put API and state transitions in hooks/services.
- Keep API calls in `src/api/`, not scattered through page components.
- Treat all server responses as untrusted and render escaped text.
- Keep authentication state centralized and clear it on logout or refresh-token failure.
- Disable duplicate submissions while a request is pending, but never rely on this UI behavior for correctness.
- Show actionable server error codes/messages without leaking internal details.
- Keep camera/scanner lifecycle cleanup reliable when pages unmount.
- Do not place Razorpay secrets, JWT signing material, SMTP credentials, or QR signing secrets in frontend code.

## Architecture rules

- The browser is untrusted. The backend is the source of truth for prices, capacities, payment status, ticket validity, event ownership, and check-in.
- The React client communicates with the Spring Boot API through `/api/v1`.
- The backend owns Razorpay order creation, payment verification, webhook handling, ticket issuance, QR resolution, and check-in transitions.
- Background jobs must be idempotent and safe when multiple application instances run.
- Use deduplicated notification jobs for ticket delivery, reminders, change notices, cancellation notices, and refund outcomes.
- Use request IDs across API responses, logs, check-in attempts, audit records, and relevant jobs.
- Public event endpoints expose only published, public information and available inventory.
- Keep integrations behind interfaces so Razorpay test mode, email providers, and future providers can be replaced without changing domain rules.

## Database rules

Required MongoDB collections:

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

Rules:

- Preserve the references and unique/indexed fields specified in [spec.md](./spec.md).
- Do not embed unbounded ticket, attendee, audit, check-in, or notification arrays in event documents.
- Store one ticket document per ticket, even when one order contains several tickets.
- Store immutable event, attendee, ticket-type, and price snapshots needed for historical tickets.
- Normalize attendee/admin email addresses to lowercase before uniqueness checks.
- Store password, QR, ticket-link, verification, and reset credentials only as secure hashes where specified.
- Store no card number, CVV, bank credential, or full payment secret.
- Store monetary amounts as integer paise and currency as `INR`.
- Use unique indexes for email, event slug, ticket number, QR token hash, order number, provider identifiers, and notification dedupe keys.
- Use TTL indexes only for expirable token data; expire checkout holds through an idempotent worker rather than relying solely on TTL deletion.
- Use atomic conditional increments for holds and confirmed capacity. Never implement capacity as an unchecked read-then-write sequence.
- Keep `checkInAttempts` append-only. Keep `auditLogs` append-only and redact/bound metadata.

QR data must contain only a versioned opaque random token or URL carrying that token. It must never contain PII, payment data, mutable status, internal database IDs, passwords, or authorization data.

## API rules

- Base path: `/api/v1`.
- Use JSON and the common response shape `{ data, error, requestId }`.
- Use field-level validation errors for invalid input.
- Use consistent HTTP status codes and stable machine-readable error codes.
- Require `Authorization: Bearer <access-token>` for protected routes.
- Require an idempotency key for order creation and other operations that can be retried.
- Verify ownership for attendee resources and require `ADMIN` for all `/admin/**` routes.
- Never trust client-provided prices, capacity, payment success, event status, ticket status, or attendee ownership.
- Public event reads must not expose secret tokens or sensitive operational data.
- Webhook endpoints must verify Razorpay signatures, validate provider order/amount/currency identity, deduplicate provider event IDs, and return safe responses.
- Paginate attendee, audit, attempt, event, and export-related queries. Bound filters, sort fields, page sizes, and export sizes.
- Return duplicate check-in responses with the prior check-in time and permitted prior-admin information.
- Include request IDs in responses and logs, but do not expose stack traces.

## Authentication rules

- Use email/password authentication with email verification and password reset.
- Enforce one normalized account per email address.
- Hash passwords with a strong adaptive hash such as BCrypt or Argon2id.
- Use short-lived signed access tokens and rotating, revocable refresh tokens stored hashed server-side.
- Prefer secure, HttpOnly, SameSite cookies for refresh tokens where deployment permits; never store long-lived tokens in `localStorage`.
- Revoke refresh sessions on logout, password reset, and suspected compromise.
- Enforce `ADMIN` authorization on admin routes and ownership checks on attendee routes.
- Rate-limit login, registration, email verification, password reset, ticket-link access, payment confirmation, and scanner endpoints.
- Do not reveal whether an email exists in password-reset responses.
- Never log credentials, raw reset/verification tokens, access tokens, refresh tokens, or QR/link tokens.

## QR and check-in rules

- Generate every QR token with a cryptographically secure random source and at least 128 bits of entropy.
- Store only a keyed cryptographic hash of the QR token.
- Resolve the token server-side; QR contents are not authoritative.
- For a scan, authenticate the admin, validate token format, hash it, find the ticket, verify the event ID matches, verify payment/order and ticket status, and reject canceled/refunded/invalid tickets.
- Check in with an atomic update filtered by ticket ID, `status = ISSUED`, and no existing `checkInAt`.
- Only the request that modifies one eligible document succeeds.
- If the atomic update changes zero documents, re-read and return duplicate details or the specific invalid status.
- Record every scan attempt, including failures, and audit successful scans and manual corrections.
- A correction may fix an operational mistake only; it may not re-enable a canceled or refunded ticket and requires a reason.

## Payment rules

- Use Razorpay test mode initially, but preserve a provider abstraction suitable for production.
- Calculate totals and inventory from current server-side ticket-type data.
- Reserve inventory for 15 minutes using atomic event and ticket-type hold counters.
- Issue tickets only after verified successful payment.
- Verify Razorpay signatures server-side and process webhooks idempotently.
- On successful payment, atomically convert holds to confirmed counts and create exactly one ticket per purchased quantity.
- Release holds on failure or expiry.
- Refund/cancel/chargeback processing invalidates tickets immediately and revokes ticket links.
- Event cancellation automatically attempts refunds for eligible paid tickets; persist failures for admin follow-up.
- Never store card data, CVV, bank credentials, or provider secrets.

## Testing requirements

Tests are required for every business rule and changed behavior. At minimum, cover:

- Registration, email verification, login, refresh, logout, and password reset.
- Role authorization and attendee ownership checks.
- Draft/published/canceled/archived event transitions.
- Published-event edit restrictions, including locked capacity/prices after sales.
- Event and ticket-type capacity under concurrent checkout.
- Fifteen-minute hold creation, expiry, and idempotent release.
- Free registration and paid Razorpay success/failure/webhook retry paths.
- Exact ticket quantity and unique QR generation for multi-ticket orders.
- Refund, cancellation, chargeback, and immediate ticket invalidation.
- QR not-found, wrong-event, unpaid, canceled, refunded, invalid, valid, and duplicate scans.
- Two concurrent scans of one ticket producing exactly one successful check-in.
- Manual check-in and reasoned operational correction.
- Notification deduplication, retry behavior, and 24-hour reminder scheduling.
- UTC persistence and event-timezone display/scheduling.
- API validation, stable error responses, pagination, and bounded CSV exports.

Use unit tests for domain services, integration tests for Spring/MongoDB behavior, and API tests for authorization and response contracts. Use provider fakes/mocks for Razorpay and SMTP; do not call real payment or email services in automated tests.

## Security rules

- Use TLS outside local development, secure headers, strict CORS allowlists, and CSP.
- Apply CSRF protection when cookie authentication is used.
- Sanitize and bound all input; reject MongoDB operator injection and unsafe sort/filter fields.
- Keep all secrets in environment variables or a secret manager.
- Rotate JWT, QR HMAC, Razorpay, SMTP, and database credentials through controlled operations.
- Redact secrets and sensitive PII from logs, errors, audit metadata, and analytics.
- Protect ticket links and QR credentials from brute force through high entropy, hashing, rate limits, and monitoring.
- Re-check current ticket validity whenever a ticket link is opened or a QR is scanned.
- Restrict admin exports and audit views; avoid spreadsheet formula injection in CSV values.
- Encrypt backups, define retention, and test restoration.
- Monitor webhook failures, refund failures, email failures, capacity inconsistencies, authentication abuse, and abnormal scan patterns.

## Commands

The repository may not yet contain implementation manifests. Once the target structure is created, use these commands from the repository root:

### Frontend

```powershell
cd frontend
npm install
npm run dev
npm run build
npm test
```

Use the exact scripts declared in `frontend/package.json`; do not invent replacement tooling.

### Backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
.\mvnw.cmd package
```

If the Maven wrapper is not present, use the repository-approved Maven command after confirming the project setup. Do not add a build tool solely to make a command available.

### Local services

Run MongoDB as a replica set when transaction behavior is being tested. Run MailHog or the configured SMTP development service only through documented local configuration. Use Razorpay test credentials only; never place credentials in source files.

## Things that must never change without approval

- The approved technology stack: React/JavaScript/HTML/CSS, Java/Spring Boot, REST, and MongoDB.
- The product scope and role model: one admin role, verified attendee accounts, no guest checkout, transfers, waitlist, overselling, offline scanning, or attendee-initiated refunds.
- Razorpay INR test-mode integration boundary.
- The dual event and ticket-type capacity invariant.
- Fifteen-minute checkout reservation behavior.
- Price and capacity locking after the first sale.
- The rule that every purchased ticket is a separate ticket with a unique QR code.
- QR payload restrictions and server-side ticket resolution.
- Atomic single-success check-in behavior and duplicate rejection.
- Immediate invalidation of refunded, canceled, chargeback, or otherwise invalid tickets.
- Email-link revocation on ticket invalidation.
- UTC persistence plus event-specific IANA timezone handling.
- Required audit history for administrative actions.
- Required collections, references, unique indexes, and security-sensitive field handling.
- API base path, authentication boundaries, webhook verification, and idempotency requirements.
- Password hashing, token storage, secret management, and logging redaction rules.
- Security controls, backup expectations, or operational monitoring requirements.

Any proposed change to these items must first update [intent.md](./intent.md) and/or [spec.md](./spec.md), explain migration and compatibility impact, and receive explicit approval before implementation.
