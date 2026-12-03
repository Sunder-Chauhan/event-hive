# EventHive — Project Report

**Project Type:** BSc Full-Stack College Project
**Stack:** Java, Spring Boot (`4.2.0`), Spring Data JPA / Hibernate, MySQL (`8.0`), HTML5, CSS3, Plain JavaScript
**Current Status:** Step 6 Complete (Full Feature Set + Student Academic Fields & 6-Digit Club ID Verified Live)

---

## 1. Project Overview

**EventHive** is a web-based College Event Management System built to connect a browser interface to a Java Spring Boot backend and a relational MySQL database.

### Target User Roles
1. **Student** *(signup + OTP verification, login, dashboard notifications, browsing, free & paid test registration, ZXing QR tickets, and cancellation active)* — creates and verifies an account, browses approved campus events, checks seat availability, registers for free open events or completes test payment for paid events, views/downloads QR tickets, tracks in-app notifications, and cancels before check-in or event start.
2. **Club Organizer** *(signup + OTP verification, login, dashboard notifications, event CRUD, and participant roster active)* — creates events (`PENDING` admin review), edits/deletes own events, views booked vs. total capacity, views registered student participants, and receives approval/registration alerts.
3. **Administrator** *(local login, admin dashboard notifications, user overview, event approval/rejection/deletion, QR ticket check-in, and live Chart.js analytics active)* — oversees users, approves or rejects pending events, checks in QR tickets, receives submission alerts, and views live MySQL-backed analytics.

---

## 2. System Architecture

EventHive runs as a single Spring Boot application serving static HTML/CSS/JS files from `src/main/resources/static/` and JSON REST APIs under `/api/**`, backed by MySQL (`eventhive_db`). Authentication uses server-side `HttpSession`, and Java validates all event, OTP, and registration rules before updating MySQL.

```text
Browser (HTML + CSS + Plain JS fetch())
        |
        v  (Session Cookie JSESSIONID)
Spring Boot Controllers (@RestController + HttpSession role & ownership checks)
        |
        v
Service Layer (Validation, Row-Locking, BCrypt Password/OTP Hashing, Optional JavaMailSender)
        |
        v
Spring Data JPA Repositories (Derived queries & foreign-key joins)
        |
        v
MySQL Database (eventhive_db)
```

### Current Repository Structure
- `pom.xml` — Maven dependencies (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-security-crypto`, `spring-boot-starter-mail`, `razorpay-java`, `com.google.zxing:core` & `javase`, `mysql-connector-j`).
- `database/eventhive.sql` — MySQL schema definition (`users`, `events`, `registrations`, `otp_verifications`, `payments`, `tickets`, `notifications`, `faqs`) and sample seed script.
- `application-local.properties.example` — Template for local MySQL, optional demo admin credentials, optional test SMTP config, optional Razorpay Test Mode keys, and optional `gemini.api.key` (`application-local.properties` is gitignored).
- `src/main/java/com/eventhive/eventhive/`
  - `EventhiveApplication.java` — Spring Boot entry point + optional local admin & starter FAQ initializer.
  - `entity/` — `Event.java`, `User.java`, `Registration.java`, `OtpVerification.java`, `Payment.java`, `Ticket.java`, `Notification.java`, `Faq.java`
  - `repository/` — `EventRepository.java`, `UserRepository.java`, `RegistrationRepository.java`, `OtpVerificationRepository.java`, `PaymentRepository.java`, `TicketRepository.java`, `NotificationRepository.java`, `FaqRepository.java`
  - `service/` — `EventService.java`, `UserService.java`, `RegistrationService.java`, `OtpService.java`, `PaymentService.java`, `TicketService.java`, `NotificationService.java`, `FaqService.java`
  - `controller/` — `EventController.java`, `UserController.java`, `AdminController.java`, `RegistrationController.java`, `OtpController.java`, `PaymentController.java`, `TicketController.java`, `NotificationController.java`, `FaqController.java`
- `src/main/resources/static/`
  - Public: `index.html`, `events.html`, `event-details.html`
  - Auth: `login.html`, `signup.html`, `verify-otp.html`
  - Dashboards: `student-dashboard.html`, `organizer-dashboard.html`, `admin-dashboard.html`
  - Assets: `assets/css/` (`style.css`, `events.css`, `portal.css`), `assets/js/` (`main.js`, `events.js`, `event-details.js`, `auth.js`, `dashboard.js`, `vendor/html5-qrcode.min.js`, `vendor/chart.umd.min.js`)

---

## 3. Database Schema

### Currently Active Tables (`eventhive_db`)

#### `users`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique user ID |
| `full_name` | `VARCHAR(255)` | Nullable | User display name |
| `email` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Normalized lowercase login email |
| `password` | `VARCHAR(255)` | `NOT NULL` | BCrypt hashed password |
| `role` | `VARCHAR(255)` | Nullable | `STUDENT`, `ORGANIZER`, or `ADMIN` |
| `roll_no`, `course`, `batch` | `VARCHAR(50)`, `VARCHAR(100)`, `VARCHAR(50)` | Nullable at DB level | Required on Java & JS signup for `STUDENT` accounts |
| `club_id` | `VARCHAR(10)` | Nullable at DB level | Required exact 6-digit ID (`^\d{6}$`, preserving leading zeros) for `ORGANIZER` accounts |
| `verified` | `BIT(1)` | `NOT NULL` | Set to `false` on new signup until OTP verified (`true` for seeded admin) |
| `created_at` | `DATETIME(6)` | Nullable | Auto-set via `@PrePersist` on insert |

#### `otp_verifications`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique OTP record ID |
| `user_id` | `BIGINT` | `NOT NULL`, `FOREIGN KEY` -> `users(id)` | Account being verified |
| `otp_hash` | `VARCHAR(255)` | `NOT NULL` | BCrypt hash of 6-digit `SecureRandom` OTP |
| `expires_at` | `DATETIME(6)` | `NOT NULL` | Expires 10 minutes after generation |
| `verified_at` | `DATETIME(6)` | Nullable | Set when verified so OTP cannot be reused |
| `attempt_count` | `INT` | `NOT NULL` | Wrong guesses tracked up to max `5` |
| `created_at` | `DATETIME(6)` | Nullable | Auto-set via `@PrePersist` |

#### `events`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique event ID |
| `event_name`, `description`, `category`, `venue` | `VARCHAR` | Nullable | Core event info |
| `start_date_time`, `end_date_time`, `registration_deadline` | `DATETIME(6)` | Nullable | Schedule & deadline |
| `capacity` | `INT` | Nullable | Maximum seats (`>= 1`) |
| `paid`, `fee` | `BIT(1)`, `DECIMAL(10,2)` | `paid NOT NULL` | Free (`0`) or Paid (`1`) with `BigDecimal` fee |
| `approval_status` | `VARCHAR(255)` | Nullable | `PENDING`, `APPROVED`, or `REJECTED` |
| `organizer_name`, `organizer_id` | `VARCHAR(255)`, `BIGINT` | `FK` -> `users(id)` | Owner organizer |
| `created_at` | `DATETIME(6)` | Nullable | Auto-set via `@PrePersist` |

#### `registrations`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique registration ID |
| `student_id`, `event_id` | `BIGINT`, `BIGINT` | `NOT NULL`, `FK` -> `users(id)`, `events(id)` | `UNIQUE (uk_student_event)` |
| `registration_date`, `status` | `DATETIME(6)`, `VARCHAR(255)` | `status NOT NULL` | `PENDING_PAYMENT`, `CONFIRMED`, or `CANCELLED` |

#### `payments`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique payment attempt ID |
| `registration_id` | `BIGINT` | `NOT NULL`, `FOREIGN KEY` -> `registrations(id)` | Registration being paid |
| `provider_order_id` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Razorpay order ID (`order_...`) or simulated local ID (`order_sim_...`) |
| `provider_payment_id` | `VARCHAR(255)` | Nullable | Payment reference populated after verification |
| `amount` | `DECIMAL(10, 2)` | `NOT NULL` | Computed from `Event.getFee()` on server |
| `status` | `VARCHAR(255)` | `NOT NULL` | `CREATED`, `SUCCESS`, or `FAILED` |
| `payment_mode` | `VARCHAR(50)` | `NOT NULL` | `RAZORPAY_TEST` or `SIMULATED_LOCAL` |
| `created_at` | `DATETIME(6)` | Nullable | Auto-set via `@PrePersist` |

#### `tickets`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique ticket row ID |
| `registration_id` | `BIGINT` | `NOT NULL`, `UNIQUE`, `FOREIGN KEY` -> `registrations(id)` | One ticket per confirmed registration |
| `ticket_code` | `VARCHAR(255)` | `NOT NULL`, `UNIQUE` | Random unguessable token (`EH-...`) |
| `status` | `VARCHAR(255)` | `NOT NULL` | `ISSUED` or `CHECKED_IN` |
| `checked_in_at` | `DATETIME(6)` | Nullable | Recorded timestamp on first valid gate scan |
| `created_at` | `DATETIME(6)` | Nullable | Auto-set via `@PrePersist` |

#### `notifications`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique notification ID |
| `user_id` | `BIGINT` | `NOT NULL`, `FOREIGN KEY` -> `users(id)` | Recipient account |
| `message` | `VARCHAR(500)` | `NOT NULL` | Plain notification summary |
| `type` | `VARCHAR(50)` | `NOT NULL` | `REGISTRATION`, `PAYMENT`, `TICKET_CHECKIN`, `EVENT_SUBMISSION`, `EVENT_APPROVAL` |
| `is_read` | `BIT(1)` | `NOT NULL` | `false` (`0`) unread until marked read by owner |
| `created_at` | `DATETIME(6)` | Nullable | Auto-set via `@PrePersist` |

#### `faqs`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY`, `AUTO_INCREMENT` | Unique FAQ entry ID |
| `question` | `VARCHAR(500)` | `NOT NULL` | Help question |
| `answer` | `VARCHAR(1000)` | `NOT NULL` | Stored EventHive answer |
| `keywords` | `VARCHAR(500)` | Nullable | Comma-separated keywords for matching |
| `category` | `VARCHAR(100)` | Nullable | Topic category (Accounts, QR, Payments, etc.) |

### Planned Tables (Step 5f)
- None (Step 5f analytics uses SQL aggregates over existing tables).

---

## 4. Existing API Endpoints

| Method | Endpoint | Controller | Access | Purpose |
|---|---|---|---|---|
| `GET` | `/api/events`, `/api/events/{id}` | `EventController` | Public (if `APPROVED`) | List approved events / event detail with seat counts |
| `GET` | `/api/events/my` | `EventController` | `ORGANIZER` / `ADMIN` | List events created by current user |
| `POST`, `PUT`, `DELETE` | `/api/events/**` | `EventController` | Owner `ORGANIZER` / `ADMIN` | Create, edit, delete events (blocked if confirmed regs exist) |
| `PATCH` | `/api/events/{id}/status` | `EventController` | `ADMIN` only | Approve or reject events |
| `POST` | `/api/events/{id}/registrations` | `RegistrationController` | `STUDENT` only | Register with locking, deadline, duplicate & seat checks |
| `GET` | `/api/registrations/my` | `RegistrationController` | `STUDENT` only | List student's registrations |
| `DELETE` | `/api/registrations/{id}` | `RegistrationController` | Owner `STUDENT` only | Cancel registration (blocked after check-in; deletes unused ticket if confirmed) |
| `GET` | `/api/tickets/{registrationId}/qr` | `TicketController` | Owner `STUDENT` / `ADMIN` | Generate PNG QR encoding only `ticket_code` |
| `POST` | `/api/tickets/check-in` | `TicketController` | `ADMIN` only | Validate ticket (`VALID`, `ALREADY_CHECKED_IN`, `WRONG_EVENT`, `INVALID`) |
| `GET` | `/api/tickets/event-summary/{eventId}` | `TicketController` | `ADMIN` only | Return live `checkedInCount` and `confirmedCount` for event |
| `GET` | `/api/notifications/my`, `/api/notifications/unread-count` | `NotificationController` | Authenticated | Fetch recent notifications & unread count for logged-in user |
| `PATCH` | `/api/notifications/{id}/read`, `/api/notifications/read-all` | `NotificationController` | Owner only | Mark one or all notifications read |
| `GET` | `/api/faqs` | `FaqController` | Public | List stored FAQs and AI fallback status |
| `POST` | `/api/faqs/ask` | `FaqController` | Public | Match question against `faqs` table (or optional Google AI fallback) |
| `POST`, `DELETE` | `/api/faqs`, `/api/faqs/{id}` | `FaqController` | `ADMIN` only | Add or remove stored FAQ items |
| `POST` | `/api/payments/create-order` | `PaymentController` | `STUDENT` only | Create Razorpay Test Order or Simulated Local test order (`PENDING_PAYMENT`) |
| `POST` | `/api/payments/verify` | `PaymentController` | Owner `STUDENT` only | Verify Razorpay HMAC signature / simulated order & confirm registration |
| `POST` | `/api/payments/fail` | `PaymentController` | Owner `STUDENT` only | Mark test payment `FAILED` without confirming registration |
| `GET` | `/api/events/{id}/registrations` | `RegistrationController` | Owner `ORGANIZER` / `ADMIN` | View registered participant roster |
| `POST` | `/api/users/register` | `UserController` | Public | Register `STUDENT`/`ORGANIZER` (`verified=false`) + trigger OTP |
| `POST` | `/api/otp/verify`, `/api/otp/resend` | `OtpController` | Public | Verify 6-digit OTP or issue a new OTP |
| `POST` | `/api/users/login` | `UserController` | Verified users | Verify BCrypt password + `verified` status (`403` if unverified) -> `HttpSession` |
| `GET`, `POST` | `/api/users/me`, `/api/users/logout` | `UserController` | Session / Any | Read session user / invalidate session |
| `GET` | `/api/admin/overview`, `/api/admin/events`, `/api/admin/analytics` | `AdminController` | `ADMIN` only | Live counts (`users`, `events`, `registrations`, `tickets`), users table, all events, and Chart.js aggregates |

---

## 5. Development Log

### Baseline & Steps 0–4
- Git backup (`backup/original-baseline`), safe local config (`application-local.properties`), seeded sample data (`database/eventhive.sql`), full academic portal UI redesign, safe DOM rendering, `HttpSession` auth & role dashboards, full Event CRUD + Admin Approval Queue, and Student Registration with `PESSIMISTIC_WRITE` row locking & Organizer Participant Rosters.

### Step 5a — Email OTP Verification Sandbox
- **Integration Mode & Truth Label:**
  - When `spring.mail.host` is configured in `application-local.properties` / environment variables, `OtpService` sends a real test email via `JavaMailSender` (`deliveryMode = "SMTP_TEST"`).
  - When SMTP credentials are not configured, the application starts normally without crashing and runs in **Simulated Local OTP Mode** (`deliveryMode = "SIMULATED_LOCAL"`), showing the clearly labelled demo code on `verify-otp.html` without logging OTPs in server logs.
- **Backend & DB changes:**
  - Added `spring-boot-starter-mail` to `pom.xml` and `otp_verifications` schema to `database/eventhive.sql`.
  - Created `OtpVerification.java`, `OtpVerificationRepository.java`, `OtpService.java` (`SecureRandom` 6-digit code, BCrypt `otpHash`, 10-minute `expiresAt`, max 5 `attemptCount`, single-use `verifiedAt`), and `OtpController.java` (`/api/otp/verify`, `/api/otp/resend`).
  - Updated `UserService.registerUser` to mark new signups `verified = false`, `UserController.registerUser` to generate/deliver OTP, and `UserController.loginUser` to block unverified accounts with `403 Forbidden` (`requiresVerification: true`).
- **Frontend changes:**
  - Created `verify-otp.html`, updated `login.html` (direct link to `verify-otp.html` when unverified), and updated `auth.js` for signup -> OTP verification -> verified login flow + Resend OTP.
- **Verification:**
  - `.\mvnw.cmd test` passed; Hibernate created `otp_verifications` with FK to `users`.
  - `node --check` passed on `auth.js`; zero non-ASCII characters in `static/`.
  - Live tests passed: `GET /verify-otp.html` (`200`), new signup `SIMULATED_LOCAL` (`200`), unverified login blocked (`403`), 5 wrong OTP guesses decrementing attempts and locking (`400`), resend invalidating old OTP (`400` on old code), expired OTP rejected (`400`), valid OTP accepted (`200`, `$2a$10$` BCrypt hash + `verified_at` recorded), and verified login succeeding (`200`).

### Step 5b — Razorpay Test Mode for Paid Events
- **Integration Mode & Truth Label:**
  - When `razorpay.key-id` (`rzp_test_...`) and `razorpay.key-secret` are configured in `application-local.properties` / environment variables, `PaymentService` creates real Razorpay Test Orders via `RazorpayClient` (`mode = "RAZORPAY_TEST"`, blocking any `rzp_live_` keys) and verifies returned HMAC-SHA256 signatures using `Utils.verifyPaymentSignature(...)`.
  - When Razorpay keys are unset locally, the application starts normally without crashing and runs in **Simulated Local Test Payment Mode** (`mode = "SIMULATED_LOCAL"`), showing a clearly labelled sandbox confirmation/failure panel on `event-details.html` with no card/UPI PIN inputs.
- **Backend & DB changes:**
  - Added `com.razorpay:razorpay-java` (`1.4.10`) to `pom.xml`, documented optional `razorpay.key-id`/`key-secret` in `application-local.properties.example`, and added `payments` DDL to `database/eventhive.sql`.
  - Created `Payment.java`, `PaymentRepository.java`, `PaymentService.java` (server-side price from `Event.getFee()`, `PESSIMISTIC_WRITE` row lock on order creation & confirmation, `Utils.verifyPaymentSignature`, idempotent verification, failure recording without rollback), and `PaymentController.java`.
  - Updated `EventService.deleteEvent` to delete child `payments` rows cleanly when deleting an unconfirmed event, `RegistrationService` to allow cancelling `PENDING_PAYMENT` attempts, and `RegistrationController.getMyRegistrations` to include latest payment status/mode/order details.
- **Frontend changes:**
  - Updated `event-details.js`, `events.css`, and `dashboard.js` (`My Registrations` table + safe `textContent` payment status and retry/cancel actions).
- **Verification:**
  - `.\mvnw.cmd test` ran `2` tests (`EventhiveApplicationTests`, `RazorpaySignatureSdkTest` checking valid & tampered HMAC-SHA256 via `Utils.verifyPaymentSignature`): `Failures: 0, Errors: 0` (`BUILD SUCCESS`).
  - `node --check` passed on `event-details.js` & `dashboard.js`; zero non-ASCII characters in `static/`.
  - Live HTTP + MySQL tests on `Farewell` (`fee = 150.00`, `paid = true`) passed in **both** modes:
    - `SIMULATED_LOCAL`: unauthenticated `401`, admin `403`, free endpoint rejected for paid event `400`, `create-order` created `PENDING_PAYMENT` + `CREATED` (`eventCount` remained `0`), `/fail` updated Payment to `FAILED` while keeping registration `PENDING_PAYMENT`, invalid token rejected `400`, valid verify marked Payment `SUCCESS` & Registration `CONFIRMED` (`registeredCount` -> `1`), and duplicate order / double verify were rejected (`400`).
    - `RAZORPAY_TEST` (using local `rzp_test_...` credentials stored in gitignored `application-local.properties`): `create-order` returned `200` with a real Razorpay Test Order ID (`order_...`, `15000` paise) without exposing `keySecret`; both `SIMULATED_LOCAL` bypass attempts and tampered signatures on a `RAZORPAY_TEST` order were rejected (`400`); authentic HMAC-SHA256 signature verification succeeded (`200`, `CONFIRMED`, and auto-issued QR ticket).

### Step 5c — QR Tickets & Admin Check-In
- **Backend & DB changes:**
  - Added `com.google.zxing:core` and `com.google.zxing:javase` (`3.5.4`) to `pom.xml` and added `tickets` table DDL (`registration_id UNIQUE`, `ticket_code UNIQUE`, `fk_tickets_registration`) to `database/eventhive.sql`.
  - Created `Ticket.java`, `TicketRepository.java` (including `@Lock(LockModeType.PESSIMISTIC_WRITE)` `findByTicketCodeForUpdate`), `TicketService.java` (random `EH-...` token issuance on confirmation, on-demand `260x260` ZXing PNG generation containing only `ticketCode`, single-use gate validation distinguishing `VALID`, `ALREADY_CHECKED_IN`, `WRONG_EVENT`, and `INVALID`), and `TicketController.java`.
  - Connected `RegistrationService` & `PaymentService` so confirmed registrations issue tickets automatically, cancellations before check-in remove unused tickets (while blocking post-check-in cancellation), and `EventService.deleteEvent` cleans child ticket rows.
- **Frontend changes:**
  - Bundled `html5-qrcode.min.js` (`2.3.8`) locally under `src/main/resources/static/assets/js/vendor/`.
  - Updated `student-dashboard.html`, `event-details.js`, `portal.css`, `main.js`, and `dashboard.js` to display ticket codes/statuses (`ISSUED` vs `CHECKED_IN`), QR preview panels, and PNG downloads.
  - Updated `admin-dashboard.html` and `dashboard.js` with **QR Ticket Check-In**: Gate Event selector + live attendance summary, `Html5QrcodeScanner` (webcam or PNG image upload), manual ticket code form fallback, and color-coded status cards (`VALID`, `ALREADY_CHECKED_IN`, `WRONG_EVENT`, `INVALID`).
- **Verification:**
  - `.\mvnw.cmd test` ran `3` tests (`EventhiveApplicationTests`, `RazorpaySignatureSdkTest`, `ZxingQrTicketTest` encoding and decoding a PNG ticket token): `Failures: 0, Errors: 0` (`BUILD SUCCESS`).
  - `node --check` passed on `main.js`, `event-details.js`, & `dashboard.js`; zero non-ASCII characters in authored `static/` files.
  - Live HTTP + MySQL verification passed: bundled `html5-qrcode.min.js` served (`200`), both free (`Christmas Celebration`) and paid (`Farewell`) confirmed registrations issued `EH-...` tickets, owner QR PNG returned valid `image/png` (`89504E47`, `200`) while another student got `403` and unauthenticated got `401`, student check-in got `403`, Admin check-in returned `INVALID` (`404`), `WRONG_EVENT` (`400`), `VALID` (`200`, `CHECKED_IN` + `checked_in_at` saved), and duplicate `ALREADY_CHECKED_IN` (`409`), post-check-in cancel was blocked (`400`), and unscanned paid cancel (`200`) removed the unused `tickets` row cleanly.

### Step 5d — In-App Notifications
- **Integration Mode & Truth Label:**
  - Uses **Database Notifications with 30-Second Polling** (no external SMS/email push or WebSockets). Every alert is labelled clearly on all dashboards as in-app database alerts stored in MySQL.
- **Backend & DB changes:**
  - Added `notifications` table DDL to `database/eventhive.sql` and `findByRoleIgnoreCase` to `UserRepository.java`.
  - Created `Notification.java`, `NotificationRepository.java` (`findTop20ByUser_IdOrderByCreatedAtDescIdDesc`, `countByUser_IdAndReadFalse`), `NotificationService.java`, and `NotificationController.java` (`GET /api/notifications/my`, `/unread-count`, `PATCH /{id}/read`, `/read-all` with owner `403` guard).
  - Wired real workflow triggers across `RegistrationService`, `PaymentService`, `TicketService`, and `EventController`.
- **Frontend changes:**
  - Added the **Notifications** panel (`#notificationsPanel`, `#unreadNotifBadge`, **Mark All Read**, individual **Mark Read** buttons) to `student-dashboard.html`, `organizer-dashboard.html`, and `admin-dashboard.html`, styled in `portal.css` and polled every 30s in `dashboard.js`.
- **Verification:**
  - `.\mvnw.cmd test` ran `3` tests (`Failures: 0, Errors: 0`, `BUILD SUCCESS`); Hibernate created `notifications` with FK `FK9y21adhxn0ayjhfocscqox7bh` to `users`.
  - `node --check` passed on `dashboard.js`; zero non-ASCII characters in authored `static/` files.
  - Live HTTP + MySQL test passed on `http://localhost:8080`: unauthenticated endpoints returned `401`, Organizer event submit notified Admin (`unread 0 -> 1`), Admin approval notified Organizer (`EVENT_APPROVAL`, `unread = 1`), Student registration notified both Student (`unread = 1`) & Organizer (`EVENT_APPROVAL` + `REGISTRATION`, `unread = 2`), Admin QR check-in notified Student (`TICKET_CHECKIN`, `unread = 2`), cross-user mark-read rejected with `403`, and owner mark-one (`unread = 1`) + mark-all (`unread = 0`, `MySQL SUM(is_read) = 2`) persisted cleanly. Temporary test records were cleaned up afterwards.

### Step 5e — FAQ Help Chatbot
- **Integration Mode & Truth Label:**
  - Runs as a **Stored FAQ Knowledge Base** chatbot (`answeredFrom = "FAQ_DATABASE"`) matching queries against MySQL `faqs`. When a question is not in `faqs` and `gemini.api.key` is unset, it returns `NO_MATCH` without inventing dates, fees, or rules.
  - When optional `gemini.api.key` is configured in gitignored backend properties, Java calls Google AI Studio API via `java.net.http.HttpClient` using stored FAQs as strict context (`answeredFrom = "GOOGLE_AI_STUDIO"`).
- **Backend & DB changes:**
  - Added `faqs` table DDL + 8 starter FAQs in `database/eventhive.sql`, and documented optional `gemini.api.key` in `application-local.properties.example`.
  - Created `Faq.java`, `FaqRepository.java`, `FaqService.java` (stopword/shared-word filtering, keyword/question scoring, truthful `NO_MATCH`, `seedDefaultFaqsIfEmpty`, optional Google AI Studio fallback), `FaqController.java`, and updated `EventhiveApplication.java` to seed starter FAQs on startup when empty.
- **Frontend changes:**
  - Added a floating **FAQ Help** drawer (`initFaqHelpWidget` in `main.js` + responsive styles in `style.css`) available across public and dashboard pages with clickable starter question chips and truthful answer source labels.
- **Verification:**
  - `.\mvnw.cmd test` ran `3` tests (`Failures: 0, Errors: 0`, `BUILD SUCCESS`); Hibernate created `faqs` and seeded 8 starter FAQs.
  - `node --check` passed on `main.js`; zero non-ASCII characters in authored `static/` files.
  - Live HTTP verification passed on `http://localhost:8080`: `GET /api/faqs` returned `8` FAQs (`aiFallback = false`), known OTP/QR/payment questions returned `FAQ_DATABASE`, unknown questions (`"What is the campus cafeteria menu today?"` and `"What is the wifi password for an event?"`) returned `NO_MATCH` without hallucination, blank question returned `400`, and Admin create/delete verified `401`/`200` cleanly.

### Step 5f — Admin Analytics (`Chart.js`)
- **Backend & DB changes:**
  - Added real MySQL aggregate queries to `EventRepository.java` (`countEventsGroupedByCategory`), `RegistrationRepository.java` (`countByStatusIgnoreCase`), and `TicketRepository.java` (`countByStatusIgnoreCase`).
  - Updated `AdminController.java`: added `confirmedRegistrationCount` and `checkedInCount` to `/api/admin/overview`, and added `GET /api/admin/analytics` returning `eventsByCategory`, `registrationsByEvent`, `confirmedRegistrationCount`, and `checkedInCount` strictly from MySQL (`401`/`403` guarded for `ADMIN` only).
- **Frontend changes:**
  - Bundled `chart.umd.min.js` (`4.4.1`) locally under `src/main/resources/static/assets/js/vendor/`.
  - Updated `admin-dashboard.html`, `portal.css`, and `dashboard.js` with a 5-card overview row (**Confirmed Registrations** added) and **Campus Analytics Overview** featuring a responsive Bar chart (**Confirmed Registrations by Event**) and Doughnut chart (**Events by Category**), cleanly calling `.destroy()` before redrawing.
- **Verification:**
  - `.\mvnw.cmd test` ran `3` tests (`Failures: 0, Errors: 0`, `BUILD SUCCESS`).
  - `node --check` passed on `dashboard.js`; zero non-ASCII characters in authored `static/` files.
  - Live HTTP + MySQL verification passed on `http://localhost:8080`: `chart.umd.min.js` returned `200`, unauthenticated (`401`) and student (`403`) requests to `/api/admin/analytics` were blocked, live registration + admin QR check-in incremented `confirmedRegistrationCount` (`2 -> 3`), `checkedInCount` (`0 -> 1`), and `Christmas Celebration` confirmed count (`0 -> 1`), matching direct MySQL `COUNT(*)` (`3` students, `6` events, `3` confirmed registrations, `1` checked-in ticket). Temporary test records were cleaned up afterwards.

### Step 6 — Student Academic Fields, 6-Digit Club ID, Signup Fix & End-to-End Integration Verification
- **Backend & DB changes:**
  - Updated `users` schema (`database/eventhive.sql`) and `User.java` with nullable columns `roll_no` (`50`), `course` (`100`), `batch` (`50`), and `club_id` (`10`, stored as `String` so leading zeros like `045812` stay intact).
  - Updated `UserService.registerUser` to require `rollNo`, `course`, and `batch` for `STUDENT`, require exact 6 digits (`^\d{6}$`) for `ORGANIZER` (`clubId`), handle unverified duplicate emails clearly via `UnverifiedEmailExistsException` (returning `requiresVerification: true` + `verify-otp.html` link), and safely allow `"CLUB"` -> `"ORGANIZER"` normalization in `UserController`.
  - Updated `/api/users/*`, `/api/admin/overview`, and `/api/events/{id}/registrations` to return Student academic details and Club ID cleanly using null-safe `HashMap` payloads.
- **Frontend changes:**
  - Updated `signup.html` and `auth.js` (`syncRoleFields`) so switching `Account Role` dynamically toggles visibility, `.disabled`, and `.required` flags between Student fields (`Roll No`, `Course`, `Batch`) and Club Organizer `Club ID (6 Digits)` (preventing hidden required-field validation blocks and showing a direct `verify-otp.html` link for pending unverified emails).
  - Updated `student-dashboard.html`, `organizer-dashboard.html`, `admin-dashboard.html`, and `dashboard.js` to display profile details, Student Roll No/Course/Batch in Organizer Participants tables, and Details (`Roll` / `Club ID`) in Admin Users.
- **Verification:**
  - `.\mvnw.cmd test` ran `3` tests (`Failures: 0, Errors: 0`, `BUILD SUCCESS`); Hibernate altered `users` cleanly.
  - `node --check` passed on `auth.js` & `dashboard.js`; zero non-ASCII in authored `static/`.
  - Live HTTP + MySQL integration verified across all 19 HTML/CSS/JS/vendor routes (`200 OK`): invalid student/club validation (`400`), valid Club `045812` & Student `24BSC101` signup -> OTP -> login -> Event submit -> Admin approval -> Roster showing `24BSC101 | BSc Computer Science | Batch 2024-2027` -> QR check-in (`VALID`) -> Notifications (`unreadCount = 2`) -> Admin Analytics (`checkedInCount = 1`).
  - *(Note: Automated Chrome UI attachment could not connect because Chrome remote debugging (`chrome://inspect/#remote-debugging`) is not enabled on this host; all HTTP/API/DB flows were verified live against `http://localhost:8080` and MySQL, and temporary test records were cleaned up.)*
