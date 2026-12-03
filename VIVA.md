# EventHive — Viva Preparation Guide (Nandi)

**Purpose:** Plain-English notes so Nandi can explain how EventHive works, what each file does, and what is already implemented vs. planned.

*(For "Why this tech and why not alternatives?" cross-questions, see [TECHNOLOGY_DECISION_REGISTER.md](file:///c:/Users/as/Downloads/eventhive-main/TECHNOLOGY_DECISION_REGISTER.md).)*

---

## 1. 60-Second Project Introduction

> "EventHive is a College Event Management Portal built with **Java**, **Spring Boot**, **Spring Data JPA**, **MySQL**, and plain **HTML, CSS, and JavaScript**. Users sign up as Students or Club Organizers, verify a 6-digit OTP (sent via `JavaMailSender` when test SMTP is configured, or shown in a clearly labelled Simulated Local OTP Mode), and log in via server-side `HttpSession`. Organizers submit events (`PENDING` until an Admin approves them). Students browse approved events, check remaining seats, register for free open events or pay for paid events via **Razorpay Test Mode** (`razorpay-java` SDK + HMAC signature verification, or Simulated Local Test Payment Mode), receive a unique **ZXing QR ticket**, and cancel before check-in/event start. Admins scan QR tickets at entry (`html5-qrcode` webcam/file scanner + manual fallback), approve/reject events, and inspect live MySQL-backed **Chart.js** analytics. All three roles also receive database-backed **in-app notifications** polled every 30 seconds, and every page offers a truthful **EventHive FAQ Help** widget backed by MySQL `faqs`."

---

## 2. Core Viva Questions & Answers (Current Codebase)

### Q1. How do login, `HttpSession`, and role checks work?
1. `auth.js` submits `POST /api/users/login` -> `UserService.loginUser()` verifies email + BCrypt password hash.
2. `UserController.loginUser()` checks `user.isVerified()` (`403` if unverified, prompting OTP verification).
3. If verified, `UserController` stores `userId` and `userRole` in server-side `HttpSession` (`JSESSIONID` cookie).
4. Protected endpoints check `HttpSession` and verify the user's database role (`401` if logged out, `403` if wrong role or non-owner).

### Q2. How does OTP verification work in EventHive?
1. On signup (`POST /api/users/register`), `UserService` saves the user with `verified = false` and calls `OtpService.generateAndDeliverOtp(user)`.
2. `OtpService` uses `SecureRandom` to create a 6-digit OTP, hashes it with `BCryptPasswordEncoder` (`otpHash`), sets `expiresAt = now + 10 minutes`, `attemptCount = 0`, and saves it in `otp_verifications`.
3. Delivery is truthful: if `spring.mail.host` is configured, `JavaMailSender` emails it (`SMTP_TEST`); otherwise, the app does not crash and displays it in **Simulated Local OTP Mode** (`SIMULATED_LOCAL`) on `verify-otp.html`.
4. When the student submits the code (`POST /api/otp/verify`), `OtpService.verifyOtp()` checks expiry, checks `attemptCount < 5`, and calls `passwordEncoder.matches(...)`. Wrong guesses increment `attemptCount`; a match sets `verifiedAt` (preventing reuse) and updates `users.verified = true`.

### Q3. Why do you hash the OTP and limit attempts instead of storing plain text?
- Hashing the OTP with BCrypt (`otp_hash`) ensures nobody inspecting the MySQL table can read an active verification code.
- Limiting wrong guesses to 5 (`attemptCount >= 5`) stops someone from brute-forcing a 6-digit code (`000000`–`999999`), and expiring it after 10 minutes prevents old codes from staying valid indefinitely.

### Q4. Why did `OtpService.verifyOtp` NOT wrap the failed-attempt increment in `@Transactional` rollback?
- If a `@Transactional` method increments `attemptCount` and then throws a `RuntimeException`, Spring rolls back the database update — resetting `attemptCount` back to `0`! Saving `record` directly without rolling back ensures wrong attempts are actually counted in MySQL.

### Q5. How do you prevent duplicate registrations AND overbooking on the last seat?
- **Duplicate prevention:** `RegistrationService` checks `findByStudent_IdAndEvent_Id(...)` for friendly errors, AND `Registration.java` enforces `@UniqueConstraint(name = "uk_student_event", columnNames = {"student_id", "event_id"})` in MySQL. Cancelled rows are reactivated rather than duplicated.
- **Overbooking protection:** `RegistrationService.registerStudent()` runs inside `@Transactional` and calls `EventRepository.findByIdForUpdate()` (`@Lock(LockModeType.PESSIMISTIC_WRITE)` -> MySQL `SELECT ... FOR UPDATE`), so two concurrent requests wait in line and cannot both claim the final seat.

### Q6. How do `events` and `users` connect, and why `@JsonIgnore` + `BigDecimal` + `@Transient`?
- `@ManyToOne` + `@JoinColumn(name = "organizer_id")` links `events` to `users.id`; `@JsonIgnore` hides `User` credentials from public event JSON.
- `BigDecimal` (`DECIMAL(10,2)`) avoids floating-point rounding bugs for money.
- `@Transient` on `getStatus()` and `getAvailableSeats()` computes live time status and open seats without storing stale values in MySQL.

### Q7. How does paid event registration & Razorpay Test Mode work safely?
1. On `POST /api/payments/create-order`, `PaymentService` locks the `Event` row (`PESSIMISTIC_WRITE`), checks student role, approval, deadline, paid fee `> 0`, duplicates, and seats, saves a `Registration` with `status = "PENDING_PAYMENT"`, and reads `event.getFee()` on the server (never trusting a price from JavaScript).
2. If Razorpay test keys (`rzp_test_...`) and secret are set in `application-local.properties`, `RazorpayClient` creates a real Razorpay Test Order (`mode = "RAZORPAY_TEST"`, blocking any `rzp_live_` key). If keys are unset locally, the app starts normally and creates a local order (`mode = "SIMULATED_LOCAL"`).
3. On completion (`POST /api/payments/verify`), the browser sends `razorpayOrderId`, `razorpayPaymentId`, and `razorpaySignature` (or `"SIMULATED_LOCAL"` in simulated mode). **Only** after Java verifies the HMAC-SHA256 signature with `Utils.verifyPaymentSignature(options, razorpayKeySecret)` (for `RAZORPAY_TEST`) and re-locks the event to confirm capacity does `PaymentService` mark `payments.status = "SUCCESS"` and `registrations.status = "CONFIRMED"`.
4. If the user dismisses or fails checkout (`POST /api/payments/fail`), `payments.status` becomes `"FAILED"` and `registrations.status` remains `"PENDING_PAYMENT"` — the seat is **not** confirmed or counted toward capacity.

### Q8. How do QR ticket generation and single-use Admin check-in work?
1. Whenever a registration becomes `CONFIRMED` (free signup or verified paid test payment), `TicketService.issueTicketForRegistration()` creates a `Ticket` row in `tickets` with an unguessable random code (`EH-` + 16 uppercase hex characters from `UUID.randomUUID()`, default status `"ISSUED"`).
2. When the owner student requests `GET /api/tickets/{registrationId}/qr`, Java verifies `HttpSession` ownership (`403` for other students), checks `CONFIRMED` status, and uses **ZXing** (`QRCodeWriter` + `MatrixToImageWriter`) to encode **only** the `ticketCode` (never passwords or personal data) into a `260x260` PNG image without saving image files in MySQL.
3. On `admin-dashboard.html`, Admins can scan via **html5-qrcode** (webcam camera or uploaded PNG image) or type the code manually, calling `POST /api/tickets/check-in`.
4. `TicketService.checkInTicket()` locks the `tickets` row (`PESSIMISTIC_WRITE`) and returns one of 4 clear states:
   - `VALID` (`200`): marks `CHECKED_IN` + `checked_in_at` once.
   - `ALREADY_CHECKED_IN` (`409`): rejects duplicate entry and keeps the original `checked_in_at`.
   - `WRONG_EVENT` (`400`): rejects when the scanned ticket belongs to a different event than the selected gate event.
   - `INVALID` (`404`/`400`): rejects unknown or cancelled ticket codes.
   And if a ticket is `CHECKED_IN`, the student cannot cancel that registration afterwards.

### Q9. How do in-app notifications work, and why database + polling instead of WebSocket?
1. Whenever key events occur in Java — student registration/cancellation (`RegistrationService`), paid test payment verification (`PaymentService`), admin QR check-in (`TicketService`), or organizer event submission / admin approval/rejection (`EventController`) — `NotificationService` saves a row in `notifications` (`user_id` FK, `type`, `message`, `is_read = false`, `created_at`).
2. Dashboards poll `GET /api/notifications/my` on load and every 30 seconds (`setInterval`), and allow owners to click **Mark Read** (`PATCH /api/notifications/{id}/read`, strictly enforcing `user_id` ownership) or **Mark All Read**.
3. We chose MySQL storage + 30-second HTTP polling instead of WebSockets (`STOMP`/SockJS) so persistent unread alerts are saved even while offline, the codebase stays simple without extra WebSocket brokers, and the UI truthfully labels alerts as in-app database alerts (not external SMS/email push).

### Q10. How does the FAQ Help Chatbot work without inventing wrong answers?
1. All portal help articles (`question`, `answer`, `keywords`, `category`) are stored in the MySQL `faqs` table (pre-seeded on startup if empty via `FaqService.seedDefaultFaqsIfEmpty`).
2. When a user sends a question to `POST /api/faqs/ask`, `FaqService.answerQuestion()` extracts meaningful tokens (ignoring stopwords and shared words like `"event"`), scores keyword matches (`+4`), question words (`+2`), and categories (`+1`), and returns a stored answer only when the score is at least `3` (`answeredFrom = "FAQ_DATABASE"`).
3. If no stored FAQ matches and `gemini.api.key` is **not** set locally, Java does **not** guess — it returns `answeredFrom = "NO_MATCH"` with an honest "not found in stored FAQ database" message and clickable starter questions.
4. Only if `gemini.api.key` is configured on the backend does `FaqService` call Google AI Studio via `java.net.http.HttpClient` with the stored FAQs as strict context (`answeredFrom = "GOOGLE_AI_STUDIO"`), keeping any API key strictly server-side.

### Q11. How are Admin Dashboard totals and `Chart.js` graphs calculated?
1. All numbers come directly from MySQL queries — zero hardcoded chart arrays or display numbers.
2. `AdminController.getAdminOverview` (`GET /api/admin/overview`) and `getAdminAnalytics` (`GET /api/admin/analytics`) query `UserRepository` (`countByRole`), `EventRepository` (`countEventsGroupedByCategory` JPQL `GROUP BY`), `RegistrationRepository` (`countByStatusIgnoreCase("CONFIRMED")` + per-event confirmed counts), and `TicketRepository` (`countByStatusIgnoreCase("CHECKED_IN")`).
3. In `dashboard.js`, `renderAdminAnalyticsCharts()` calls `.destroy()` on old chart instances before drawing a Bar chart (**Confirmed Registrations by Event**) and Doughnut chart (**Events by Category**) using locally bundled `chart.umd.min.js` (`4.4.1`).

---

## 3. File-by-File Walkthrough (Current Stage)

### Backend Files (Java + MySQL)
| File | Role | Key Methods / Annotations | Database Table |
|---|---|---|---|
| [EventhiveApplication.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/EventhiveApplication.java) | Entry point & optional local admin seed | `@SpringBootApplication`, `CommandLineRunner` | `users` |
| [User.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/User.java) & [UserRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/UserRepository.java) | User entity & queries | `email` unique, `verified`, `findByEmail`, `existsByEmail`, `countByRole` | `users` |
| [UserService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/UserService.java) & [UserController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/UserController.java) | Signup, verified login & sessions | `BCryptPasswordEncoder`, `HttpSession`, `403` when `!verified` | `users` |
| [OtpVerification.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/OtpVerification.java) & [OtpVerificationRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/OtpVerificationRepository.java) | OTP table & latest-pending query | `otpHash`, `expiresAt`, `verifiedAt`, `attemptCount`, `findTopByUser_IdAndVerifiedAtIsNullOrderByIdDesc` | `otp_verifications` |
| [OtpService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/OtpService.java) & [OtpController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/OtpController.java) | OTP generation, delivery & check | `SecureRandom`, `Optional<JavaMailSender>`, `/api/otp/verify`, `/api/otp/resend` | `otp_verifications`, `users` |
| [Event.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/Event.java), [EventRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/EventRepository.java), [EventService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/EventService.java), [EventController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/EventController.java) | Event CRUD, approval & row lock | `findByIdForUpdate`, `validateEvent`, `deleteEvent` guard, `PATCH /{id}/status` | `events` |
| [Registration.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/Registration.java), [RegistrationRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/RegistrationRepository.java), [RegistrationService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/RegistrationService.java), [RegistrationController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/RegistrationController.java) | Student registration & roster | `uk_student_event`, `@Transactional` row-lock, cancel & participants | `registrations`, `payments` |
| [Payment.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/Payment.java), [PaymentRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/PaymentRepository.java), [PaymentService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/PaymentService.java), [PaymentController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/PaymentController.java) | Paid test checkout & verification | `RazorpayClient`, `Utils.verifyPaymentSignature`, `createOrder`, `verifyPayment`, `failPayment` | `payments`, `registrations`, `events` |
| [Ticket.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/Ticket.java), [TicketRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/TicketRepository.java), [TicketService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/TicketService.java), [TicketController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/TicketController.java) | QR ticket issue, PNG & check-in | `QRCodeWriter`, `MatrixToImageWriter`, `findByTicketCodeForUpdate`, `checkInTicket` | `tickets`, `registrations` |
| [Notification.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/Notification.java), [NotificationRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/NotificationRepository.java), [NotificationService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/NotificationService.java), [NotificationController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/NotificationController.java) | In-app alerts & read tracking | `notifyUser`, `notifyAdmins`, `/api/notifications/my`, `/read`, `/read-all` | `notifications`, `users` |
| [Faq.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/entity/Faq.java), [FaqRepository.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/repository/FaqRepository.java), [FaqService.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/service/FaqService.java), [FaqController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/FaqController.java) | Stored FAQ matching & optional AI | `answerQuestion`, `scoreFaq`, `seedDefaultFaqsIfEmpty`, `/api/faqs/ask` | `faqs` |
| [AdminController.java](file:///c:/Users/as/Downloads/eventhive-main/src/main/java/com/eventhive/eventhive/controller/AdminController.java) | Admin overview, events & analytics | `getAdminOverview`, `getAdminAnalytics`, `getAllEventsForAdmin` | `users`, `events`, `registrations`, `tickets` |

### Frontend Files (`src/main/resources/static/`)
- Public: [index.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/index.html), [events.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/events.html), [event-details.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/event-details.html) + `main.js`, `events.js`, `event-details.js`.
- Auth & OTP: [login.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/login.html), [signup.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/signup.html), [verify-otp.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/verify-otp.html) + `auth.js`.
- Dashboards: [student-dashboard.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/student-dashboard.html), [organizer-dashboard.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/organizer-dashboard.html), [admin-dashboard.html](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/static/admin-dashboard.html) + `dashboard.js`.

---

## 4. Current Demo Checklist (Step 5f — Full Feature Set Complete)

1. Start `MySQL80` and `.\mvnw.cmd spring-boot:run` -> open http://localhost:8080/index.html.
2. Click **FAQ Help** in the bottom-right -> test a known FAQ and an unknown question (*"Not Found in Stored FAQs"*).
3. Sign up a Student -> verify OTP on `verify-otp.html` -> log in -> register for a free event (`Christmas Celebration`) and/or paid event (`Farewell` via Razorpay Test Mode).
4. Open `student-dashboard.html` -> view **Notifications** (`unreadNotifBadge`), click **View QR** / download PNG ticket (`EH-...`).
5. Log in as Admin (`admin-dashboard.html`) -> show the 5 real MySQL summary cards (`Students`, `Organizers`, `Total Events`, `Pending Approvals`, `Confirmed Registrations`) + **Chart.js** graphs (**Confirmed Registrations by Event** & **Events by Category**).
6. Check in the student's QR ticket (`VALID`, `ALREADY_CHECKED_IN`, `WRONG_EVENT`, `INVALID`) -> confirm analytics checked-in count and Student notification update live!
7. Compare numbers on screen with `SELECT COUNT(*)` queries in MySQL (`users`, `events`, `registrations`, `tickets`, `payments`, `notifications`, `faqs`).

---

## 5. Update History
- **Steps 0–4:** Git backup, seed SQL, safe config, academic portal UI, safe DOM, `HttpSession` auth, Event CRUD & Admin Approval, Student Registration with row-locking & cancellation.
- **Step 5a:** Added `OtpVerification`, `OtpService` (`SecureRandom`, BCrypt hash, 10-min expiry, 5-attempt limit, optional `JavaMailSender` / Simulated Local OTP fallback), `OtpController`, `verify-otp.html`, and unverified login block.
- **Step 5b:** Added `razorpay-java` (`1.4.10`), `Payment` entity (`payments` table), `PaymentService` (`RazorpayClient`, `Utils.verifyPaymentSignature`, `rzp_live_` block, Simulated Local fallback), `PaymentController` (`/api/payments/create-order`, `/verify`, `/fail`), and test checkout UI on `event-details.js` & `dashboard.js`.
- **Step 5c:** Added ZXing (`3.5.4`), bundled `html5-qrcode` (`2.3.8`), `Ticket` entity (`tickets` table), `TicketService` & `TicketController` (random `EH-...` tokens, on-demand PNG QR, single-use check-in), student QR preview/download (`student-dashboard.html`, `event-details.js`), and Admin QR scanner + manual check-in (`admin-dashboard.html`, `dashboard.js`).
- **Step 5d:** Added `Notification` entity (`notifications` table), `NotificationService` & `NotificationController` (`/api/notifications/my`, `/unread-count`, `/{id}/read`, `/read-all`), automatic workflow triggers, and dashboard Notifications panels with 30-second polling (`dashboard.js`).
- **Step 5e:** Added `Faq` entity (`faqs` table + 8 seeded starter FAQs), `FaqService` (keyword scoring + truthful unknown response + optional server-side Google AI Studio fallback), `FaqController`, and floating **FAQ Help** widget (`main.js` + `style.css`).
- **Step 5f:** Added real MySQL aggregate queries (`countEventsGroupedByCategory`, `countByStatusIgnoreCase`), `GET /api/admin/analytics`, confirmed registrations card + bundled `chart.umd.min.js` (`4.4.1`) Bar & Doughnut charts in `admin-dashboard.html` & `dashboard.js`.
- **Step 6:** Added Student `Roll No`, `Course`, `Batch` and Club Organizer `6-digit Club ID` (`String` preserving leading zeros) across `User`, `signup.html`/`auth.js` (`syncRoleFields` disabling hidden fields cleanly), unverified-email verification link on signup, Organizer Participant roster, Admin Users table, and full end-to-end verification across all 19 static routes & APIs.
