# EventHive — Database Design

This is a simple suggested schema. Inspect the existing SQL schema and JPA entities before making changes. Reuse working tables where possible and do not create duplicate tables for the same information.

## Core tables

### `users`
- `id` — primary key
- `name`
- `email` — unique
- `password_hash`
- `role` — STUDENT, ORGANIZER or ADMIN
- `verified` — account verification status
- `created_at`

### `events`
- `id` — primary key
- `title`
- `description`
- `category`
- `event_date`
- `event_time`
- `venue`
- `capacity`
- `registration_deadline`
- `is_paid`
- `fee`
- `status` — PENDING, APPROVED or REJECTED
- `organizer_id` — foreign key to `users.id`
- `created_at`

### `registrations`
- `id` — primary key
- `student_id` — foreign key to `users.id`
- `event_id` — foreign key to `events.id`
- `registration_date`
- `status` — PENDING_PAYMENT, CONFIRMED or CANCELLED

Add a unique constraint on `(student_id, event_id)` to prevent duplicate registrations.

## Supporting tables when those modules are implemented

### `payments`
- `id`
- `registration_id`
- `provider_order_id`
- `provider_payment_id`
- `amount`
- `status` — CREATED, SUCCESS or FAILED
- `created_at`

### `tickets`
- `id`
- `registration_id` — unique relationship
- `ticket_code` — unique, unguessable identifier
- `status` — ISSUED or CHECKED_IN
- `checked_in_at`

### `notifications`
- `id`
- `user_id`
- `message`
- `type`
- `is_read`
- `created_at`

### `faqs`
- `id`
- `question`
- `answer`
- `keywords` (optional)
- `category`

### `otp_verifications` (only if OTP is managed by the application)
- `id`
- `user_id` or email reference
- `otp_hash`
- `expires_at`
- `verified_at`
- `attempt_count`

## Relationships

- One organizer can create many events.
- One event can have many registrations.
- One student can have many registrations.
- The many-to-many relationship between students and events is represented by `registrations`.
- One confirmed registration can have one ticket.
- One registration can have payment records for its test checkout attempts.
- One user can have many notifications.

## Database rules

- Use primary keys and foreign keys.
- Use unique email addresses.
- Prevent duplicate event registrations in both Java logic and the database.
- Store password hashes, not plain passwords.
- Store money as `DECIMAL`, not floating-point types.
- Use appropriate date/time columns.
- Do not store QR images in the database; store a unique ticket reference and generate the QR image when needed.
- Do not store card details or UPI PINs.
- Keep SQL scripts and sample data in a documented folder.

Do not add every optional table at the beginning. Create a supporting table when its feature is ready to be implemented.
