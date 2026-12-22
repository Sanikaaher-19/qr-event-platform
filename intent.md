# QR Event Ticketing and Check-in Platform

## Product intent

Build a production-quality platform that lets an administrator publish events, sell or distribute tickets, and validate attendance using a unique QR code for every ticket.

The first release is designed for a single administrator role, attendees, and online venue operations. It uses Razorpay for paid-event payments and supports INR only.

## Users and access

### Admin

- Sign in with email and password.
- Reset a forgotten password.
- Create, edit, publish, cancel, and archive events.
- Configure event and ticket-type details.
- Manage attendees, tickets, payments, refunds, and check-ins.
- Open a QR scanner from the dashboard and scan tickets at the venue.
- View event statistics and export attendee data.
- Resend tickets and perform permitted manual attendance actions.
- All administrative actions must be recorded in an audit history with admin identity, timestamp, and reason where applicable.

### Attendee

- Create an account with a unique email address.
- Verify the email address before completing registration and receiving tickets.
- Register for free events or purchase tickets for paid events.
- Provide attendee name and email for each ticket in an order.
- Access tickets from the attendee account and from email.

## Event management

An event contains:

- Name
- Description
- Date
- Time
- Event-specific timezone
- Venue
- Overall capacity
- Free or paid classification
- Public event link

Event states:

- **Draft:** Not publicly available for registration.
- **Published:** Public event link is active and registration or ticket purchase is available through the event's local calendar date.
- **Completed:** The event's local calendar date has passed. New registrations and checkout orders are closed; existing tickets remain available for attendee access and check-in history.
- **Canceled:** New registration or purchase is disabled. Existing attendees are notified. Paid tickets are automatically refunded through Razorpay and invalidated.
- **Archived:** Retained for historical records and reporting; no new registration or purchase is possible.

The event date is inclusive in its IANA timezone. Registration closes at midnight at the start of the following local date. A paid checkout already started before closing may finish only while its existing 15-minute hold remains valid.

Changes to published event date, time, or venue must notify registered attendees. The platform must preserve the event and ticket history needed for reporting and audit purposes.

## Ticketing

- A paid event may contain multiple ticket types, each with its own name, price, and capacity.
- A free event may also use ticket types, with a price of INR 0.
- One buyer may purchase multiple tickets in a single order.
- Every ticket in an order is a separate ticket with a different, unique QR code.
- Attendee details are collected separately for each ticket.
- Ticket transfers are not supported in the first release.
- Registration closes when the relevant event or ticket-type capacity is reached.
- There is no waitlist or intentional overselling.
- Capacity is based on confirmed tickets.
- Tickets for paid events are issued only after successful payment.
- Failed, expired, refunded, or canceled payments must not produce a valid ticket.
- Admins handle refund requests; attendees cannot initiate refunds themselves.
- An admin-processed refund invalidates the affected ticket immediately.

## Payment

- Integrate Razorpay.
- Currency is INR.
- Track at least pending, successful, failed, expired, refunded, and chargeback-related payment outcomes as applicable to the provider integration.
- Payment confirmation must be verified server-side before issuing tickets.
- Payment and ticket state changes must be idempotent so retries cannot create duplicate tickets or charges.

## Ticket delivery

After successful registration or payment:

- Send a confirmation email containing a secure mobile ticket link and a PDF ticket attachment.
- Make the ticket available in the attendee account.
- Allow an admin to resend the ticket email.
- The ticket view must clearly identify the event, ticket holder, ticket type, and QR code.

Confirmation and reminder emails are required. Reminder timing is a product configuration to be finalized before implementation.

## QR check-in

- An authenticated admin opens the scanner from the dashboard.
- The scanner uses the device camera and requires an online connection.
- Each QR code maps to exactly one ticket and must be difficult to guess or forge.
- A valid, paid/confirmed ticket can be checked in once.
- A second scan is rejected and displays the prior check-in time and status.
- Canceled, refunded, invalid, or already checked-in tickets are rejected with a clear reason.
- Admins can perform a manual check-in or permitted override from attendee management.
- Check-in actions and overrides are included in the audit history.

## Admin dashboard and reporting

The dashboard must provide:

- Event list with lifecycle status.
- Registration and ticket sales counts.
- Revenue and payment status summary.
- Capacity and remaining inventory.
- Check-in count and check-in rate.
- Attendee and ticket search/filtering.
- Attendee/payment/ticket management.
- CSV export.
- QR scanner entry point.
- Event statistics for the selected event and useful time/status breakdowns.

## Notifications

At minimum, email notifications are required for:

- Email verification
- Registration or successful payment confirmation
- Ticket delivery and resend
- Event date, time, or venue changes
- Event cancellation and automatic refund outcome
- Pre-event reminder

## Initial scope boundaries

The first release does not include:

- Multiple admin roles or event-scoped permissions
- Guest checkout
- Attendee-defined custom registration questions
- Ticket transfers
- Offline scanning or later synchronization
- Waitlists or overselling
- Multiple currencies or languages
- Attendee-initiated refunds
- Automatic attendee-initiated cancellation

## Core business invariants

1. A ticket is issued only for a confirmed registration or verified successful payment.
2. Every issued ticket has one unique QR code.
3. A QR code can produce at most one successful check-in.
4. Refund, cancellation, or chargeback invalidates the ticket according to the payment state.
5. Event and ticket capacities cannot be exceeded by confirmed tickets.
6. Administrative state changes are traceable through audit history.
7. Payment-provider callbacks and user retries cannot create duplicate orders, tickets, refunds, or check-ins.
