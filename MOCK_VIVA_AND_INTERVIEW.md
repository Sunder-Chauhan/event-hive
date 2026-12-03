# EventHive — Mock Viva & Technical Interview Practice Pack

**Purpose:** A realistic exam and placement interview simulation covering the **entire current EventHive codebase** (Auth + Student/Club Signup + OTP, Event Approvals, Seat Locking, Razorpay Test Mode, ZXing QR Check-In, In-App Notifications, FAQ Chatbot, Chart.js Analytics, Photo/Video Gallery, 3-Slide Hero Slideshow, Contact Form `eventhive@mycollege.ac.in`, and Deployment/Tunneling).

> **How to practice:** Answer **Rounds 1–5** out loud (or write bullet points on paper) **before scrolling down to the Reference Answer Key at the bottom**. Every question maps 1-to-1 (`RF-1`, `VQ-1`, `CQ-1`, `BQ-1`) to the Answer Key at the end.

---

## Round 1: 60-Second Project Introduction (Opening Round)

**Prompt:** *"Introduce your project EventHive in 60 seconds: what problem it solves, who uses it, what tech stack it uses, and what real engineering features are implemented."*

- Target length: 45–60 seconds.
- Self-check before looking at the answer: Did you mention all 3 roles (`STUDENT`, `ORGANIZER` / Club Organizer, `ADMIN`), Java 25 + Spring Boot 4.2.0 + MySQL, and at least 4 implemented backend workflows?

*(Check `Pitch Answer` in the Answer Key at the end.)*

---

## Round 2: Rapid-Fire Concepts & Tech Stack (15–30 sec per question)

- **RF-1.** Which Java version, Spring Boot version, and build tool does EventHive use?
- **RF-2.** How many HTML pages exist in the frontend (`src/main/resources/static/`), and are you using React/Angular or server-side Thymeleaf?
- **RF-3.** How many MySQL tables/entities are in the project right now? Can you name them?
- **RF-4.** How does EventHive handle user authentication after login — JWT tokens or server-side sessions?
- **RF-5.** Why did you use `BigDecimal` instead of `double` for event fees and payment amounts?
- **RF-6.** What does `@Transient` do on `Event.getStatus()` and `Event.getAvailableSeats()`?
- **RF-7.** What does `@JsonIgnore` protect on `Event.organizer`, `GalleryItem.fileName`, and `HeroSlide.fileName`?
- **RF-8.** Which library generates QR ticket PNGs on the backend, and which frontend library scans them on the Admin Dashboard?
- **RF-9.** How are passwords and OTP codes stored in MySQL?
- **RF-10.** Why did opening the GitHub Pages URL (`*.github.io/event-hive/`) show `404 File not found` when your project was pushed to GitHub?

---

## Round 3: Core Project Viva Questions (Examiner Walkthrough)

- **VQ-1. Signup & Role Fields:** Walk through what happens when someone registers as a **Student** versus a **Club Organizer**. What extra fields are validated for each role?
- **VQ-2. Email OTP Verification:** Explain the end-to-end OTP flow (`POST /api/users/register`, `POST /api/otp/verify`, `POST /api/otp/resend`). What happens when test SMTP (`spring.mail.host`) is not configured?
- **VQ-3. Event Approval Workflow:** How do Club Organizers create events, and why don't their events appear immediately on `events.html`? What happens when an organizer edits an already approved event?
- **VQ-4. Seat Booking & Concurrency:** Explain step-by-step how a student registers for a free event (`POST /api/events/{eventId}/registrations`), and how a cancelled registration is handled cleanly.
- **VQ-5. Paid Events & Razorpay Test Mode:** Walk through `/api/payments/create-order`, `/api/payments/verify`, and `/api/payments/fail`. How do you make sure nobody pays fake ₹1 in JavaScript or confirms a seat without valid signature verification?
- **VQ-6. QR Ticket Generation & Single-Use Check-In:** What data is encoded inside a student's QR code, and what 4 possible outcomes can `POST /api/tickets/check-in` return at the event gate?
- **VQ-7. In-App Notifications:** When are notifications created, how do dashboards stay updated, and why did you choose database + polling over WebSockets?
- **VQ-8. FAQ Help Chatbot:** How does `POST /api/faqs/ask` match questions from the database, and what happens if no stored FAQ matches?
- **VQ-9. Admin Analytics & Charts:** How are the KPI counts and the two **Chart.js** graphs on `admin-dashboard.html` populated?
- **VQ-10. Event Gallery (Photos & Videos):** Who can upload gallery media, who can view it, what formats/size limits are allowed, and where can visitors browse uploaded media?
- **VQ-11. Homepage 3-Slide Hero Slideshow:** How do the 3 slideshow banners on `index.html` work, what quick actions sit on top of the images, and how does an Admin update or reset them?
- **VQ-12. Contact Form & Campus Email:** Walk through what happens when a user submits the Contact Form (`#contact`) on `index.html`, and where `eventhive@mycollege.ac.in` is used.
- **VQ-13. Secrets & Local Configuration:** How do you keep MySQL passwords, Admin seed credentials, Razorpay test keys (`rzp_test_...`), and optional Gemini API keys safe when pushing to GitHub?
- **VQ-14. Automated Testing:** What do your automated JUnit / Spring Boot tests verify right now?
- **VQ-15. Public Hosting & Demo Tunneling:** Explain the difference between temporary demo tunneling (`cloudflared tunnel --url http://localhost:8080`) and permanent 24/7 cloud deployment (Docker + Cloud MySQL).

---

## Round 4: Tough Cross-Questions, Edge Cases & Security ("What If...?")

- **CQ-1.** What happens if two students click **Register for Event** at the exact same millisecond when only **1 seat** is left?
- **CQ-2.** Look closely at `OtpService.verifyOtp()` — why does it NOT rely on a single rolling-back `@Transactional` boundary around the failed-attempt increment? What bug would happen if it rolled back when throwing `Invalid OTP`?
- **CQ-3.** Why did you store uploaded Gallery photos/videos and Hero Slide banners on disk (`uploads/gallery/` and `uploads/slides/`) instead of inside MySQL `LONGBLOB` columns? And why return `FileSystemResource` instead of `byte[]` for video playback?
- **CQ-4.** What stops a malicious user from renaming an HTML/JavaScript exploit file to `banner.jpg`, or uploading an `.svg` containing `<script>`, via `/api/gallery/upload` or `/api/slides/1`?
- **CQ-5.** Suppose a Club Organizer creates a `PENDING` event, uploads a photo to it before approval, and another visitor tries to guess `/api/gallery/1/file`. Can the visitor see that photo? What about deleting that event later?
- **CQ-6.** Suppose the Admin uploads a new image for Slide 1 in `admin-dashboard.html`, and a student refreshes `index.html`. How do you avoid the browser displaying the old cached Slide 1 photo?
- **CQ-7.** Why can't a student cancel a registration after `CHECKED_IN`, and what happens if a student tries cancelling after the event start time?
- **CQ-8.** What happens if someone accidentally puts a live Razorpay key (`rzp_live_...`) into `application-local.properties`?
- **CQ-9.** Why did we keep `MediaStorageHelper` as a separate `@Component` instead of writing file upload validation separately inside `GalleryService` and `HeroSlideService`?
- **CQ-10.** If someone submits the Contact Form (`#contactForm`) when `spring.mail.host` is NOT configured locally, does the submission crash or succeed? How does the Admin still see it?

---

## Round 5: Software Engineering & Interview Questions

- **BQ-1.** How is your Java backend structured architecturally, and why separate `Controller`, `Service`, `Repository`, and `Entity` layers?
- **BQ-2.** Why did you choose Spring Data JPA + Hibernate (`ddl-auto=update`) alongside `database/eventhive.sql`?
- **BQ-3.** Tell me about a tricky bug or edge case you faced (for example: Club signup role mismatch, event deletion FK constraint with gallery files, or HTTP video seeking) and how you solved it.
- **BQ-4.** Why did you choose plain HTML/CSS/JavaScript in `src/main/resources/static/` over React/Next.js for this college project?
- **BQ-5.** How did you verify your code works without leaking real credentials or breaking production data?

---

## Pre-Viva Live Demo Checklist

- [ ] MySQL 8.0 running with `eventhive_db` populated.
- [ ] `application-local.properties` configured locally (DB password, seeded admin credentials, Razorpay `rzp_test_...` keys) and **not** tracked by Git.
- [ ] `.\mvnw.cmd test` runs cleanly (`10` passing tests, `0` failures).
- [ ] Spring Boot running on `http://localhost:8080` (plus `cloudflared` window open if presenting via HTTPS tunnel).
- [ ] Know one **Student** demo flow (Signup/OTP or Login -> Events -> Free/Paid Register -> QR PNG download), one **Club Organizer** demo flow (Create Event -> Gallery Photo/Video Upload), and one **Admin** demo flow (Approve Event -> Slideshow Upload -> QR Check-In -> Chart.js Analytics -> Contact Inquiries).

---
---

# Reference Answer Key (Check After Attempting!)

## Round 1: Pitch Answer

- **Pitch Answer:**
  > "EventHive is a full-stack College Event Management Portal built with **Java 25**, **Spring Boot 4.2.0**, **Spring Data JPA / Hibernate**, **MySQL 8**, and **HTML, CSS, and plain JavaScript**. It solves scattered campus event notices, manual registration sheets, and paper entry passes across three roles: **Students**, **Club Organizers**, and **Administrators**.
  >
  > Users register with role-specific validation—Roll No, Course, and Batch for Students, and a 6-digit Club ID for Club Organizers—verify a BCrypt-hashed 6-digit **OTP**, and authenticate via server-side `HttpSession`. Organizers submit events that wait in `PENDING` state until an Admin approves them, and both Clubs and Admins can upload event photos and videos to the **Event Gallery** (supporting byte-range MP4 video streaming). Students browse approved events, filter upcoming schedules, register with **pessimistic database row locking** (`SELECT ... FOR UPDATE`) to prevent overbooking, pay for paid events via **Razorpay Test Mode** with backend HMAC-SHA256 signature verification, and download a **ZXing QR ticket**. Admins manage a **3-slide homepage slideshow**, moderate **Contact Form** inquiries sent to `eventhive@mycollege.ac.in`, scan QR passes using `html5-qrcode` for single-use entry check-in, and view live **Chart.js** MySQL analytics alongside 30-second **in-app notifications** and a truthful **FAQ Help** drawer."

---

## Round 2: Rapid-Fire Answers (`RF-1` to `RF-10`)

- **RF-1.** **Java 25** (`<java.version>25</java.version>`), **Spring Boot 4.2.0** (`spring-boot-starter-parent`), built with **Maven** (`mvnw` / `mvnw.cmd`) as documented in [pom.xml](file:///c:/Users/as/Downloads/eventhive-main/pom.xml).
- **RF-2.** **10 static HTML pages** in `src/main/resources/static/` (`index.html`, `events.html`, `event-details.html`, `gallery.html`, `login.html`, `signup.html`, `verify-otp.html`, `student-dashboard.html`, `organizer-dashboard.html`, `admin-dashboard.html`). It uses plain **HTML, CSS, and vanilla JavaScript** with `fetch()` calls to REST controllers—no React/Angular or Thymeleaf templates.
- **RF-3.** **11 entities / MySQL tables** (`11` JPA repositories): `users`, `events`, `registrations`, `otp_verifications`, `payments`, `tickets`, `notifications`, `faqs`, `gallery_items`, `hero_slides`, and `contact_messages`.
- **RF-4.** Server-side **`HttpSession`** (`JSESSIONID` HTTP cookie). On login, `UserController.loginUser()` stores `userId` and `userRole` in `HttpSession`, and every protected API controller fetches the `User` from MySQL on each request to enforce live role and ownership checks.
- **RF-5.** `double`/`float` use binary floating-point representation that causes rounding errors (e.g., `0.1 + 0.2 != 0.3`), whereas **`BigDecimal`** (`DECIMAL(10, 2)`) represents exact decimal currency values before converting to integer paise (`* 100`) for Razorpay.
- **RF-6.** `@Transient` tells JPA/Hibernate **not** to map a field or getter to a MySQL column. Instead, `Event.getStatus()` computes `"Upcoming"`, `"Ongoing"`, or `"Completed"` dynamically against `LocalDateTime.now()`, and `getAvailableSeats()` computes `capacity - registeredCount` dynamically so database values never go stale.
- **RF-7.** `@JsonIgnore` prevents Jackson from serializing sensitive or internal fields into API JSON responses:
  - On `Event.organizer`: hides organizer password hash/email/internal `User` object (exposing only safe `organizerId` and `organizerName`).
  - On `GalleryItem.fileName` and `HeroSlide.fileName`: hides internal server disk filenames (exposing only public API media URLs like `/api/gallery/{id}/file` and `/api/slides/{slot}/image?v=...`).
- **RF-8.** Backend PNG QR generation uses **Google ZXing** (`com.google.zxing:core` & `javase` `3.5.4`); frontend webcam and image QR scanning on `admin-dashboard.html` uses bundled **html5-qrcode** (`assets/js/vendor/html5-qrcode.min.js`).
- **RF-9.** Both passwords (`UserService`) and OTP codes (`OtpService`) are hashed with **`BCryptPasswordEncoder`** before saving into MySQL (`users.password`, `otp_verifications.otp_hash`). Plain-text passwords and OTPs are never stored in MySQL.
- **RF-10.** GitHub Pages only hosts **static files** (`HTML/CSS/JS`) and cannot compile/run a Java 25 Spring Boot server or connect to MySQL (`404` because `index.html` lives inside `src/main/resources/static/` and `/api/...` routes require Spring Boot + MySQL). Hosting EventHive publicly requires running the Spring Boot backend + MySQL (Docker + Cloud MySQL) or exposing the local running app via an HTTPS tunnel such as **Cloudflare Quick Tunnel**.

---

## Round 3: Core Project Viva Answers (`VQ-1` to `VQ-15`)

- **VQ-1. Signup & Role Fields:**
  - Frontend (`signup.html`, `auth.js`) dynamically toggles required inputs by role, and backend (`UserController.registerUser`, `UserService.registerUser`) validates strictly:
    - **Student (`STUDENT`):** `rollNo`, `course`, and `batch` are all required and trimmed; `clubId` is cleared (`null`).
    - **Club Organizer (`ORGANIZER` — also accepts `"CLUB"` mapped cleanly to `"ORGANIZER"` in `UserController`):** `clubId` must match regex `\d{6}` (exact 6 digits); `rollNo`/`course`/`batch` are cleared (`null`).
    - **Admin (`ADMIN`):** Blocked from public `/api/users/register` (`Set.of("STUDENT", "ORGANIZER")`); local admin is seeded only via `EventhiveApplication` startup `CommandLineRunner` using `app.admin.email` and `app.admin.password`.
  - All emails are trimmed & lowercased, passwords must be at least 6 characters, `verified` starts `false`, and existing unverified re-registrations return `requiresVerification: true` so the user can continue OTP verification.

- **VQ-2. Email OTP Verification:**
  - `POST /api/users/register` calls `OtpService.generateAndDeliverOtp(user)`, which invalidates any prior unverified OTP, generates a 6-digit code via `SecureRandom`, saves a BCrypt `otpHash` with a **10-minute expiry** and `attemptCount = 0` in `otp_verifications`.
  - If `spring.mail.host` is configured, `JavaMailSender` sends a test email (`SMTP_TEST`); if not configured locally, EventHive truthfully enters **Simulated Local OTP Mode** (`SIMULATED_LOCAL`) and displays the generated code on `verify-otp.html` so local testing works without external SMTP failure.
  - `POST /api/otp/verify` checks expiry, enforces `MAX_ATTEMPTS = 5`, verifies with `passwordEncoder.matches()`, sets `verifiedAt`, and marks `users.verified = true`. `POST /api/otp/resend` generates a fresh code and expires the old one.

- **VQ-3. Event Approval Workflow:**
  - In `EventController.createEvent()` (`POST /api/events`), an Admin-created event starts `"APPROVED"`, whereas a Club Organizer event starts `"PENDING"` and triggers `notificationService.notifyAdmins("EVENT_SUBMISSION", ...)` so Admins see it immediately.
  - `events.html` calls `GET /api/events`, which returns only `APPROVED` events, keeping unapproved drafts hidden from students.
  - When a Club Organizer edits an event (`PUT /api/events/{id}`), `EventController` resets `approvalStatus` back to `"PENDING"` so an Admin must re-review edited details before public display (`PATCH /api/events/{id}/status`).

- **VQ-4. Seat Booking & Concurrency:**
  - Inside `@Transactional RegistrationService.registerStudent()`:
    1. Verifies role is `STUDENT`.
    2. Acquires a pessimistic database lock on the event (`EventRepository.findByIdForUpdate()` -> `SELECT ... FOR UPDATE`).
    3. Checks `approvalStatus == "APPROVED"`, event has not ended, `registrationDeadline` has not passed, and event is not paid.
    4. Checks `findByStudent_IdAndEvent_Id(...)` so already `CONFIRMED` students get a friendly error, and enforces `confirmedCount < capacity`.
    5. If the student previously cancelled (`status == "CANCELLED"`), it **reuses that existing row** instead of inserting a duplicate, honoring the `@UniqueConstraint(name = "uk_student_event", columnNames = {"student_id", "event_id"})` constraint!
    6. Issues a QR `Ticket` and creates in-app `Notification` records for both the Student and the Event Organizer.

- **VQ-5. Paid Events & Razorpay Test Mode:**
  - `POST /api/payments/create-order`: `PaymentService.createOrder()` locks the event row (`PESSIMISTIC_WRITE`), validates student/approval/deadline/paid fee `> 0`/seats, reads `event.getFee()` **directly from MySQL** (converted to paise via `BigDecimal`), saves `Registration(status = "PENDING_PAYMENT")`, and creates a `Payment(status = "CREATED")`. If `razorpay.key-id` / `razorpay.key-secret` are configured (`rzp_test_...`), `RazorpayClient` creates a real Razorpay Test Order (`RAZORPAY_TEST`); otherwise it falls back cleanly to `SIMULATED_LOCAL`.
  - `POST /api/payments/verify`: Checks order ownership, verifies the HMAC-SHA256 `razorpay_signature` via `Utils.verifyPaymentSignature(options, secret)` (or `"SIMULATED_LOCAL"` token in simulated mode), re-locks the event inside `TransactionTemplate` to re-verify remaining capacity, sets `payments.status = "SUCCESS"`, sets `registrations.status = "CONFIRMED"`, issues the QR ticket, and creates notifications.
  - `POST /api/payments/fail`: Marks `payments.status = "FAILED"` while leaving registration unconfirmed (`PENDING_PAYMENT`), consuming zero capacity.

- **VQ-6. QR Ticket Generation & Single-Use Check-In:**
  - `TicketService` generates an unguessable token (`EH-` + 16 uppercase hex chars from `UUID.randomUUID()`). Only that token—no personal data or secrets—is encoded into a `260x260` PNG by ZXing `QRCodeWriter` when the confirmed owner (or Admin) calls `GET /api/tickets/{registrationId}/qr`.
  - Admins scan via `html5-qrcode` (camera or PNG upload) or manual entry (`POST /api/tickets/check-in`), which locks the ticket row (`TicketRepository.findByTicketCodeForUpdate()`) and returns:
    1. `VALID` (`200`): transitions `ISSUED -> CHECKED_IN`, records `checkedInAt`, notifies the student.
    2. `ALREADY_CHECKED_IN` (`409 Conflict`): blocks reuse and displays original `checkedInAt`.
    3. `WRONG_EVENT` (`400`): when an Admin selects a specific gate event filter that doesn't match the ticket's event.
    4. `INVALID` (`404` / `400`): unknown ticket code, cancelled registration, or unapproved event.

- **VQ-7. In-App Notifications:**
  - `NotificationService` writes rows to `notifications` (`user_id`, `type`, `message`, `is_read`, `created_at`) during registration, cancellation, paid verification, QR check-in, event submission/approval, and contact inquiries.
  - Dashboards call `GET /api/notifications/my` on load and every **30 seconds** (`setInterval` in `dashboard.js`) and support `PATCH /api/notifications/{id}/read` (owner-verified) and `PATCH /api/notifications/read-all`.
  - Database + 30s polling persists unread alerts across offline periods/restarts without requiring WebSocket broker complexity, and the UI clearly labels them as in-app database alerts.

- **VQ-8. FAQ Help Chatbot:**
  - Starter FAQs are pre-seeded in MySQL (`faqs`) on startup if empty. `POST /api/faqs/ask` strips common stopwords, scores token overlap across `keywords` (`+4`), `question` (`+2`), and `category` (`+1`), and returns a stored answer if `bestScore >= 3` (`FAQ_DATABASE`).
  - If score `< 3`, it checks `gemini.api.key`; only when explicitly configured on the backend does it call Google AI Studio via `java.net.http.HttpClient` with stored FAQs as strict context (`GOOGLE_AI_STUDIO`). Otherwise it truthfully returns `NO_MATCH` with suggested questions—never hallucinating fake policies.

- **VQ-9. Admin Analytics & Charts:**
  - `GET /api/admin/overview` and `GET /api/admin/analytics` compute all numbers directly from MySQL queries (`countByRole`, `countEventsGroupedByCategory` JPQL `GROUP BY`, confirmed registration counts, and checked-in ticket counts).
  - In `dashboard.js`, `renderAdminAnalyticsCharts()` destroys previous instances and renders a Bar chart (*Confirmed Registrations by Event*) and Doughnut chart (*Events by Category*) via locally bundled `chart.umd.min.js`.

- **VQ-10. Event Gallery (Photos & Videos):**
  - Both **Club Organizers** (for their own events via `organizer-dashboard.html`) and **Admins** (for any campus event via `admin-dashboard.html`) can upload photos (`JPG/JPEG/PNG/GIF/WEBP`) and videos (`MP4/WEBM/OGG/MOV`) up to `50 MB` per file via `POST /api/gallery/upload` (`multipart/form-data`), with optional captions and multi-file preview.
  - Students and visitors browse approved-event media on `gallery.html` (with search, event filter, Photos/Videos tabs, and a keyboard-accessible Lightbox modal) as well as directly inside each event's page (`event-details.html?id=...`). Clubs and Admins can delete items via `DELETE /api/gallery/{id}`.

- **VQ-11. Homepage 3-Slide Hero Slideshow:**
  - `index.html` renders a 3-slide carousel (`#heroSlideshow`) hydrated from `GET /api/slides` (`HeroSlideService`, `hero_slides` table) with built-in gradient banners before custom images are uploaded.
  - Every slide overlays **`Browse Events`**, **`Sign Up`**, **`Check Event Schedules`**, **`Upcoming Events`**, and **`Gallery`** actions cleanly over a dark readability scrim.
  - Admins manage Slide 1, Slide 2, and Slide 3 headlines, subtitles, and banner images inside `admin-dashboard.html` (`POST /api/slides/{1..3}`, `DELETE /api/slides/{1..3}` to reset to default).

- **VQ-12. Contact Form & Campus Email:**
  - `#contact` on `index.html` provides a Name, Email, Subject, and Message form (`POST /api/contact`) alongside the campus email **`eventhive@mycollege.ac.in`** (also updated in all page footers).
  - `ContactService` validates inputs, saves inquiries to MySQL `contact_messages` (`status = "NEW"`), notifies Admins in-app, sends an optional SMTP copy if `spring.mail.host` is configured, and surfaces all inquiries in the Admin Dashboard **Contact Inquiries** table (`GET /api/contact`, `PATCH /api/contact/{id}/status`, `DELETE /api/contact/{id}`).

- **VQ-13. Secrets & Local Configuration:**
  - [application.properties](file:///c:/Users/as/Downloads/eventhive-main/src/main/resources/application.properties) keeps placeholders (`${DB_PASSWORD:}`) and imports `optional:file:./application-local.properties`.
  - `.gitignore` excludes `application-local.properties`, `.env`, and `uploads/`, while [application-local.properties.example](file:///c:/Users/as/Downloads/eventhive-main/application-local.properties.example) documents safe template keys without real credentials.

- **VQ-14. Automated Testing:**
  - **7 test classes / 10 test methods** (`.\mvnw.cmd test` -> `BUILD SUCCESS`):
    - `EventhiveApplicationTests`: Spring context & MySQL schema startup check.
    - `RazorpaySignatureSdkTest`: SDK HMAC-SHA256 valid & tampered signature checks.
    - `ZxingQrTicketTest`: QR generation & decode roundtrip verification.
    - `GalleryServiceTest`: photo/video uploads, RBAC, spoofed-script rejection, SVG block, and disk delete cleanup (`@TempDir`).
    - `GalleryControllerTest`: MockMvc multipart upload, `401`/`403`, `Accept-Ranges: bytes` + `206 Partial Content` byte-range video streaming, and delete.
    - `HeroSlideControllerTest`: MockMvc 3-slot defaults, admin-only security, MP4 rejection on photo slides, PNG serve, and reset.
    - `ContactControllerTest`: MockMvc validation (`400`), public submission + `eventhive@mycollege.ac.in`, admin status update (`RESOLVED`), and delete.

- **VQ-15. Public Hosting & Demo Tunneling:**
  - **Temporary Demo Tunnel (`cloudflared tunnel --url http://localhost:8080`):** Exposes your running local laptop server over an encrypted HTTPS `*.trycloudflare.com` URL immediately with zero cloud DB setup (stays active while your laptop, Spring Boot, MySQL, and `cloudflared` stay running).
  - **Permanent 24/7 Cloud Hosting:** Package the Java 25 Spring Boot app in a `Dockerfile` (binding `${PORT:8080}`), deploy to a container host (Render/Railway/Koyeb), connect a managed cloud MySQL DB with `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` env vars, and configure uploaded media storage on persistent disk or object storage.

---

## Round 4: Cross-Question & Edge-Case Answers (`CQ-1` to `CQ-10`)

- **CQ-1.** Both requests call `RegistrationService.registerStudent()` (or `PaymentService.createOrder()`), which runs `@Transactional` and executes `eventRepository.findByIdForUpdate(eventId)` (`@Lock(LockModeType.PESSIMISTIC_WRITE)` -> SQL `SELECT ... FOR UPDATE`). MySQL locks the `events` row for Transaction A; Transaction B blocks until A commits. When B resumes, `countByEvent_IdAndStatusIgnoreCase(...)` sees the seat already taken (`confirmedCount >= capacity`) and throws `IllegalStateException("This event is already full.")`.
- **CQ-2.** By default, throwing a `RuntimeException` inside a `@Transactional` method triggers transaction rollback. If `verifyOtp` rolled back, saving `attemptCount + 1` before throwing `"Invalid OTP"` would be undone, leaving `attemptCount = 0` forever and breaking the 5-attempt brute-force limit. Without wrapping the exception throw in rollback, the incremented `attemptCount` stays committed in MySQL.
- **CQ-3.** Storing `50 MB` videos as MySQL `LONGBLOB`s bloats database backups, exhausts JDBC heap memory, and can hit `max_allowed_packet` errors. Storing UUID files on disk and returning `FileSystemResource` via `ResponseEntity<Resource>` lets Spring MVC's `AbstractMessageConverterMethodProcessor` and `ResourceRegionHttpMessageConverter` stream bytes incrementally and automatically handle `Accept-Ranges: bytes` + HTTP `206 Partial Content` requests for browser video scrubbing (`<video>` seeking).
- **CQ-4.** `MediaStorageHelper` enforces two layers:
  1. **Strict Extension Allowlist:** Only `.jpg`, `.jpeg`, `.png`, `.gif`, `.webp` (and `.mp4`, `.webm`, `.ogg`, `.mov` for gallery) are permitted—`.svg` (which can execute inline `<script>`) and `.html`/`.exe` are rejected immediately.
  2. **Magic-Byte Header Inspection:** Reads initial bytes (`FF D8 FF` for JPEG, `89 50 4E 47...` for PNG, `GIF8`, `RIFF....WEBP`, `ftyp`/`moov` for MP4/MOV, `1A 45 DF A3` for WebM, `OggS` for Ogg), rejecting renamed HTML/scripts, plus serves responses with `X-Content-Type-Options: nosniff` and `Content-Disposition: inline`.
- **CQ-5.**
  - **Public visibility block:** `GalleryController.getGalleryMediaFile()` delegates to `GalleryService.loadMediaResource(id, currentUser)`, which checks whether `event.getApprovalStatus()` is `"APPROVED"`. If not approved, anonymous users and other students/clubs get a `SecurityException` -> HTTP `403 Forbidden`. Only an `ADMIN`, the event owner, or the uploader can view it until approved.
  - **Clean event deletion:** `EventService.deleteEvent(id)` blocks deletion while confirmed registrations exist (`400`), and otherwise deletes `tickets`, `payments`, `registrations`, and calls `galleryService.deleteGalleryItemsForEvent(id)` (deleting `gallery_items` rows and disk files) **before** `eventRepository.deleteById(id)` so MySQL foreign keys (`fk_gallery_event`) never fail.
- **CQ-6.** `HeroSlide.getImageUrl()` appends a version timestamp query parameter derived from `updatedAt`: `/api/slides/{slotNumber}/image?v=<epochMillis>`. Whenever Admin saves a new banner image, `@PreUpdate` updates `updatedAt`, changing `?v=...` so browsers immediately treat it as a fresh URL and bypass stale cache.
- **CQ-7.** `TicketService.deleteUnusedTicketForRegistration()` checks if `ticket.getStatus()` is `"CHECKED_IN"`; if already scanned at entry, it throws `IllegalStateException("Cannot cancel registration after check-in.")`. Likewise `RegistrationService.cancelRegistration()` checks `!LocalDateTime.now().isBefore(event.getStartDateTime())` and blocks cancellation of confirmed seats once the event starts.
- **CQ-8.** `PaymentService.blockLiveKeys()` inspects `razorpayKeyId`; if it starts with `"rzp_live_"`, it refuses to create or verify an order and throws `IllegalStateException("Live Razorpay keys are blocked in this project. Use rzp_test_ keys only.")`, guaranteeing real money can never accidentally be charged during testing.
- **CQ-9.** Extracting `MediaStorageHelper` avoids duplicating 100+ lines of magic-byte inspection, UUID filename generation, normalized path-containment validation (`!resolved.startsWith(rootDir)`), and file deletion across `GalleryService` and `HeroSlideService`—any security improvement in one place immediately protects both features.
- **CQ-10.** It succeeds cleanly. `ContactService.submitInquiry()` always validates and persists the record in MySQL `contact_messages` and calls `notificationService.notifyAdmins(...)` first; `sendOptionalSmtpCopy()` only attempts sending via `JavaMailSender` when `spring.mail.host` is configured (wrapped safely so missing SMTP never breaks form submission). The Admin immediately sees the inquiry in **Notifications** and in the **Contact Inquiries** table on `admin-dashboard.html`.

---

## Round 5: Interview & Design Rationale Answers (`BQ-1` to `BQ-5`)

- **BQ-1. Layered Architecture:**
  - **Controllers** handle HTTP parsing, `HttpSession` auth checks, and HTTP status codes (`200`, `400`, `401`, `403`, `404`, `409`, `413`).
  - **Services** own business rules, `@Transactional` boundaries, locking, signature/file validation, and notifications.
  - **Repositories** abstract SQL/JPQL queries via Spring Data JPA.
  - **Entities** model relational MySQL constraints and JSON boundaries (`@JsonIgnore`). Separating layers makes business rules unit-testable with Mockito (`GalleryServiceTest`) and reusable across controllers.
- **BQ-2. JPA `ddl-auto=update` + `database/eventhive.sql`:** `ddl-auto=update` makes local Spring Boot startup effortless as entities evolve, while maintaining explicit DDL and seed `INSERT`s in [database/eventhive.sql](file:///c:/Users/as/Downloads/eventhive-main/database/eventhive.sql) documents exact foreign keys, unique constraints, and starter sample data for database examiners or clean production imports.
- **BQ-3. Example Technical Challenges Solved:**
  - **Video Seeking + Disk Storage:** Serving videos with `FileSystemResource` gives automatic Spring MVC HTTP `Range` (`206 Partial Content`) support, validated in `GalleryControllerTest`.
  - **Club Registration Resilience:** `UserController.registerUser` normalizes legacy `"CLUB"` role payloads to `"ORGANIZER"` and enforces 6-digit `\d{6}` `clubId` server-side alongside student `rollNo`/`course`/`batch` checks.
  - **Event Deletion Cascade Order:** Updated `EventService.deleteEvent` to remove `gallery_items` and disk files cleanly prior to deleting `events` so FK constraints remain satisfied without leaving orphan files on disk.
- **BQ-4. Plain HTML/CSS/JS over React/Next.js:** Served directly by Spring Boot on a single origin (`localhost:8080`), eliminating Node build toolchains, CORS configuration, and cross-site `SameSite` `JSESSIONID` cookie complications while keeping UI DOM manipulation safe via `textContent` and clean modular JS files (`main.js`, `events.js`, `event-details.js`, `gallery-common.js`, `gallery.js`, `auth.js`, `dashboard.js`).
- **BQ-5. Safe Verification & Hygiene:** Sensitive configuration lives strictly in gitignored `application-local.properties`, synthetic test fixtures run inside `@Transactional` `@SpringBootTest` + `@TempDir` integration tests (`GalleryControllerTest`, `HeroSlideControllerTest`, `ContactControllerTest`) that roll back cleanly, and live tests never commit credentials (`rzp_test_...` / DB passwords) to Git.

