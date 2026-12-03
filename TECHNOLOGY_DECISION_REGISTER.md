# EventHive — Technology Decision Register (English + Hinglish)

**Purpose:** Honest reference of every major technology, library, database, architecture, and implementation choice in the **actual EventHive codebase** (`pom.xml`, `src/`, `database/eventhive.sql`, `application.properties`). Built for difficult external examiner cross-questions using simple language.

> **Important Rule:** Only cite features that actually exist in the repository today. Modules like Student Registration (`Step 4`), Email OTP, Razorpay Test Mode, QR Tickets, Notifications, FAQ Chatbot, and Chart.js (`Step 5`) are **Planned** and not yet in `pom.xml` or `src/`.

---

## Quick Status Check (Implemented vs. Planned)

| Area | Actual Status in Codebase | Proof |
|---|---|---|
| Frontend (`HTML`, `CSS`, `Plain JS`) | **Implemented** | `src/main/resources/static/*.html`, `assets/css/`, `assets/js/` |
| Spring Boot Web + Monolith + REST JSON | **Implemented** | `pom.xml`, `EventhiveApplication.java`, `controller/*.java` |
| MySQL + Spring Data JPA / Hibernate | **Implemented** | `application.properties`, `entity/*.java`, `repository/*.java` |
| BCrypt Password Hashing + `HttpSession` Auth | **Implemented** | `UserService.java`, `UserController.java`, `AdminController.java` |
| Event CRUD + Admin Approval (`PENDING`/`APPROVED`/`REJECTED`) | **Implemented** | `Event.java`, `EventService.java`, `EventController.java` |
| Student Registration, Cancellation & Seat Row-Locking | **Implemented** | `Registration.java`, `RegistrationService.java`, `RegistrationController.java`, `EventRepository.findByIdForUpdate` |
| Email OTP Verification (`JavaMailSender` / Simulated Local Mode) | **Implemented (Sandbox/Simulated)** | `OtpVerification.java`, `OtpService.java`, `OtpController.java`, `verify-otp.html`, `pom.xml` (`spring-boot-starter-mail`) |
| Razorpay Test, QR/ZXing, Notifications, FAQ, Chart.js | **Planned (Step 5b–5f)** | Not yet present in `pom.xml` or `src/` |

---

## 1. Plain HTML5, Custom CSS3 & Vanilla JavaScript (vs. React / Angular / Bootstrap)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | Plain HTML5 pages, custom CSS3 with `:root` variables, and plain JavaScript (`fetch()` + DOM APIs) running directly in the browser.<br>*Hinglish:* Browser mein page structure ke liye HTML5, design ke liye custom CSS3, aur backend se JSON laane ke liye plain JavaScript (`fetch()`) use hota hai. |
| **2. Why selected for EventHive** | EventHive is a BSc college portal with standard pages (home, event list, details, login, signup, 3 dashboards). Plain HTML/CSS/JS has zero build steps (`npm`/`webpack`), loads directly from Spring Boot's `static/` folder, and Nandi can explain every line directly. |
| **3. Alternatives available** | React, Angular, Vue (SPA frameworks); Thymeleaf / JSP (server-side templates); Bootstrap / Tailwind (CSS frameworks). |
| **4. Why not those alternatives** | React/Angular add Node tooling, JSX, and complex state management that aren't needed here. Bootstrap/Tailwind add external dependencies and extra class syntax when custom CSS variables already keep 8 pages consistent. |
| **5. Advantages & Disadvantages** | **Advantage:** Fast to run, no build step, easy for a beginner to read and debug in browser DevTools.<br>**Disadvantage:** Repeating shared navbar/footer HTML across multiple `.html` files requires updating each file manually (unlike React components or Thymeleaf fragments). |
| **6. When we'd switch** | If the app grew to 25+ interactive screens with complex shared client state (e.g., live chat, drag-and-drop schedules), we would switch to React or Vue, or use Thymeleaf fragments to avoid repeating HTML headers. |
| **7. Proof in code** | `src/main/resources/static/index.html`, `events.html`, `event-details.html`, `login.html`, `signup.html`, `student-dashboard.html`, `organizer-dashboard.html`, `admin-dashboard.html`; `assets/css/style.css`, `events.css`, `portal.css`; `assets/js/main.js`, `events.js`, `event-details.js`, `auth.js`, `dashboard.js`. |

---

## 2. Safe DOM (`document.createElement` + `textContent`) & Inline SVGs (vs. `innerHTML` / Icon Libraries)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | JavaScript builds event cards and table rows using `document.createElement(...)` and `.textContent = ...`, and icons use small inline `<svg>` tags instead of emojis or icon fonts.<br>*Hinglish:* API se aaye text ko `innerHTML` se daalne ki jagah `textContent` se set karte hain, aur emojis ki jagah chhote inline SVG icons use karte hain. |
| **2. Why selected for EventHive** | Prevents Cross-Site Scripting (XSS) if someone saves `<script>` or HTML inside an event title/description, and ensures clean icons without loading FontAwesome or external CDNs. |
| **3. Alternatives available** | Template string `innerHTML` injection; React JSX auto-escaping; external icon libraries (FontAwesome, Bootstrap Icons). |
| **4. Why not those alternatives** | Raw `innerHTML` with API data is an XSS vulnerability. External icon libraries add extra CDN dependencies for just 5–6 simple icons. |
| **5. Advantages & Disadvantages** | **Advantage:** Safe from XSS, zero external font/icon network failures.<br>**Disadvantage:** Slightly more verbose JS code (`createElement` + `appendChild`) than a single template string. |
| **6. When we'd switch** | If the UI required 50+ icons or rich dynamic templates, we would use a local SVG sprite or a lightweight templating/component library. |
| **7. Proof in code** | `main.js` (`createCategoryIcon`, `createEventCard`), `events.js` (`applyFilters`), `event-details.js` (`createDetailItem`, `loadEventDetails`), `dashboard.js` (`renderAdminEvents`, `loadOrganizerDashboard`). |

---

## 3. Java + Spring Boot (`4.2.0`) with Maven Wrapper (vs. Plain Servlets/JSP / Node.js / PHP)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | Java backend using Spring Boot (`spring-boot-starter-webmvc`, embedded Tomcat on port `8080`) and Maven (`pom.xml` + `mvnw.cmd`) to build and run the server.<br>*Hinglish:* Backend Java aur Spring Boot par chalta hai, jo embedded Tomcat server aur Maven dependency management deta hai. |
| **2. Why selected for EventHive** | The BSc syllabus/project requirement uses Java. Spring Boot removes manual Tomcat installation and XML servlet wiring so we can focus on business logic (`UserService`, `EventService`) and REST APIs. |
| **3. Alternatives available** | Java Servlets & JSP; Jakarta EE; Node.js (Express); PHP (Laravel). |
| **4. Why not those alternatives** | Plain Servlets/JSP require manual `web.xml`/request parsing, manual JDBC pooling, and separate Tomcat setup. Node.js/PHP would not demonstrate Java OOP and Spring backend skills. |
| **5. Advantages & Disadvantages** | **Advantage:** Embedded server (`.\mvnw.cmd spring-boot:run`), automatic JSON conversion, dependency injection, easy JPA integration.<br>**Disadvantage:** Uses more memory/startup time than PHP or lightweight Node scripts, and annotations (`@RestController`, `@Entity`) can feel like "magic" if not understood. |
| **6. When we'd switch** | For a pure HTTP fundamentals lab exercise without frameworks, plain Servlets would fit better; for a JS-only team, Node/Express would fit better. |
| **7. Proof in code** | `pom.xml` (`spring-boot-starter-parent` `4.2.0`, `spring-boot-starter-webmvc`), `mvnw.cmd`, `src/main/java/com/eventhive/eventhive/EventhiveApplication.java` (`@SpringBootApplication`). |

---

## 4. Single Monolithic App + REST JSON APIs (vs. Microservices / Server-Rendered Thymeleaf)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | One Spring Boot application serving static pages and JSON REST APIs (`@RestController`) under `/api/**` from a single process.<br>*Hinglish:* Ek hi Spring Boot app ke andar user auth, events aur admin modules chalte hain aur `/api/**` routes JSON data bhejte hain. |
| **2. Why selected for EventHive** | Easy to run on a single laptop (`http://localhost:8080`), debug in one log window, and connect to one MySQL database. REST JSON cleanly separates UI from backend rules. |
| **3. Alternatives available** | Microservices architecture (separate User Service, Event Service, Admin Service); Thymeleaf server-side HTML rendering. |
| **4. Why not those alternatives** | Microservices require API gateways, service discovery, and inter-service auth — overkill for a 1-student college project. Moving everything to Thymeleaf would rewrite existing working `fetch()` + static HTML pages unnecessarily. |
| **5. Advantages & Disadvantages** | **Advantage:** Simple deployment, single database transaction boundary, and any future mobile app can reuse the same `/api/**` JSON endpoints.<br>**Disadvantage:** Everything scales together as one JAR; if one module crashes the JVM, the whole app stops. |
| **6. When we'd switch** | If separate engineering teams needed to deploy and scale user auth independently from high-traffic ticketing at massive campus/multi-university scale, microservices would make sense. |
| **7. Proof in code** | `EventController.java` (`@RequestMapping("/api/events")`), `UserController.java` (`@RequestMapping("/api/users")`), `AdminController.java` (`@RequestMapping("/api/admin")`). |

---

## 5. Layered Package Structure: Controller -> Service -> Repository -> Entity

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | Code is split into 4 clear folders: `controller` (HTTP & sessions), `service` (business checks & hashing), `repository` (DB queries), `entity` (DB table classes).<br>*Hinglish:* Code ko 4 parts mein baanta hai taaki HTTP handling, business rules, aur database code mix na ho. |
| **2. Why selected for EventHive** | Keeps controllers short and readable; makes it easy for Nandi to point to exact responsibilities during viva without overengineered DTO mappers or interface factories. |
| **3. Alternatives available** | Putting all logic and SQL directly inside Controllers (fat controllers); or adding complex hexagonal architecture / DTO-mapper layers. |
| **4. Why not those alternatives** | Fat controllers become messy when validation + BCrypt + role rules grow. Extra interfaces/factories add boilerplate with zero benefit at BSc scale. |
| **5. Advantages & Disadvantages** | **Advantage:** Clean separation of concerns, reusable `UserService`/`EventService` across multiple controllers (`AdminController` reuses `UserService` & `EventService`).<br>**Disadvantage:** Simple operations pass through 2–3 files (`Controller -> Service -> Repository`), which feels slightly extra for tiny 1-line reads. |
| **6. When we'd switch** | If the app stayed tiny (1 table, 2 endpoints), direct Controller -> Repository would suffice; if an enterprise team had complex external API contracts, dedicated DTO/mapper layers would help. |
| **7. Proof in code** | `controller/EventController.java`, `service/EventService.java`, `repository/EventRepository.java`, `entity/Event.java`; plus `User*` and `AdminController.java`. |

---

## 6. MySQL (`8.0`) Relational Database (vs. MongoDB / SQLite / PostgreSQL)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | MySQL 8.0 relational database (`eventhive_db`) connected via `mysql-connector-j` using tables, primary keys, unique constraints, and foreign keys.<br>*Hinglish:* Data tables, rows, primary key aur foreign key ke form mein MySQL mein store hota hai. |
| **2. Why selected for EventHive** | EventHive data is strictly relational (`users` create `events` via `organizer_id` foreign key; future `registrations` will link `users` and `events`). MySQL is also standard in BSc labs and easy to inspect in MySQL CLI / Workbench. |
| **3. Alternatives available** | MongoDB (NoSQL document DB); SQLite (embedded file DB); PostgreSQL (relational DB). |
| **4. Why not those alternatives** | MongoDB lacks native relational foreign-key enforcement across collections. SQLite is a single file and not client-server like a real multi-user web DB. PostgreSQL is equally strong, but MySQL was already configured in `pom.xml` and installed on the system. |
| **5. Advantages & Disadvantages** | **Advantage:** Strong ACID transactions, `UNIQUE` constraints (`users.email`), `FOREIGN KEY` integrity (`fk_events_organizer`), familiar SQL.<br>**Disadvantage:** Requires running a separate MySQL server (`MySQL80` on port `3306`) and schema changes need careful migration. |
| **6. When we'd switch** | MongoDB if storing unstructured/changing event metadata; SQLite for a quick offline single-user desktop prototype; PostgreSQL if advanced SQL features/JSONB indexing were needed. |
| **7. Proof in code** | `pom.xml` (`mysql-connector-j`), `application.properties` (`jdbc:mysql://localhost:3306/eventhive_db`), `database/eventhive.sql` (`fk_events_organizer`), `User.java` (`@Column(unique = true)`), `Event.java` (`@JoinColumn(name = "organizer_id")`). |

---

## 7. Spring Data JPA + Hibernate ORM (vs. Plain JDBC / Native SQL)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `spring-boot-starter-data-jpa` maps Java `@Entity` classes (`User`, `Event`) to MySQL tables and generates CRUD/derived SQL queries automatically via `JpaRepository`.<br>*Hinglish:* JPA/Hibernate Java objects ko MySQL rows mein badalta hai aur `save()`, `findById()`, `findByEmail()` jaise methods bina manual SQL likhe chala deta hai. |
| **2. Why selected for EventHive** | Eliminates repetitive `Connection`, `PreparedStatement`, and `ResultSet` boilerplate for standard CRUD and derived lookups like `findByOrganizer_IdOrderByCreatedAtDesc`. |
| **3. Alternatives available** | Plain JDBC (`JdbcTemplate` or `DriverManager`); MyBatis (SQL mapper). |
| **4. Why not those alternatives** | Plain JDBC requires manual connection handling and manual row-to-object mapping on every query, making code much longer and more error-prone for beginners. |
| **5. Advantages & Disadvantages** | **Advantage:** Short, readable repository interfaces; automatic SQL parameterization (prevents SQL injection); `ddl-auto=update` keeps dev tables synced.<br>**Disadvantage:** Hides generated SQL (`PathElementException` happened earlier on `organizerId` vs `Organizer_Id`!), and complex multi-table analytics can be trickier in JPQL than raw SQL. |
| **6. When we'd switch** | For complex reporting/analytics queries with heavy `GROUP BY`/joins or fine-tuned bulk updates, `@Query(..., nativeQuery = true)` or `JdbcTemplate` is better. Also in production, `ddl-auto=update` would be replaced by Flyway/Liquibase migrations. |
| **7. Proof in code** | `pom.xml` (`spring-boot-starter-data-jpa`), `EventRepository.java` (`findByApprovalStatusIgnoreCaseOrderByStartDateTimeAsc`, `findByOrganizer_IdOrderByCreatedAtDesc`), `UserRepository.java` (`findByEmail`, `existsByEmail`, `countByRole`). |

---

## 8. Password Security: `BCryptPasswordEncoder` (vs. Plain Text / Base64 / SHA-256)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `BCryptPasswordEncoder` from `spring-security-crypto` hashes passwords with a random salt before saving, and verifies login using `matches(raw, hash)`.<br>*Hinglish:* Password ko plain text ya reversible encryption mein nahi, balki BCrypt se one-way salted hash banakar store karte hain. |
| **2. Why selected for EventHive** | Built right into `spring-security-crypto` (no custom crypto code needed), salted automatically (same password gives two different hashes), and intentionally slow to resist brute-force cracking. |
| **3. Alternatives available** | Plain text; Base64 encoding; SHA-256; Argon2. |
| **4. Why not those alternatives** | Plain text and Base64 expose passwords immediately. Fast hashes like plain SHA-256 without per-user salt and work factor can be cracked quickly with rainbow tables/GPUs. |
| **5. Advantages & Disadvantages** | **Advantage:** Industry-standard password safety with just 2 lines (`encode` and `matches`).<br>**Disadvantage:** Slightly slower CPU computation per login (intentional for security), and hashed passwords cannot be "recovered" (only reset). |
| **6. When we'd switch** | For ultra-high-security systems requiring memory-hard hashing, we could switch to `Argon2PasswordEncoder` (also available in `spring-security-crypto`). |
| **7. Proof in code** | `pom.xml` (`spring-security-crypto`), `UserService.java` lines 16–20 (`new BCryptPasswordEncoder()`), line 44 (`passwordEncoder.encode(...)`), line 60 (`passwordEncoder.matches(...)`). |

---

## 9. Server-Side `HttpSession` + DB Role Checks (vs. JWT Tokens / Full Spring Security Filter Chain)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | On login, `UserController` saves `userId` and `userRole` in server-side `HttpSession` (browser receives `JSESSIONID` cookie). Protected controllers read `userId` from session and verify the user's role in MySQL.<br>*Hinglish:* Login hone par server apni memory (`HttpSession`) mein user ki ID save rakhta hai, aur har protected API MySQL se user ka role verify karti hai. |
| **2. Why selected for EventHive** | Frontend and backend run on the same origin (`localhost:8080`). `HttpSession` is built into Tomcat/Spring Web, supports instant server-side `session.invalidate()` on logout, and is easy for a BSc student to trace without complex JWT signing or Spring Security `SecurityFilterChain` configs. |
| **3. Alternatives available** | JWT (JSON Web Tokens) in `localStorage`/headers; Full Spring Security (`@PreAuthorize`, `UserDetailsService`); trusting a role sent from JS. |
| **4. Why not those alternatives** | Trusting a browser role is completely insecure. JWT cannot be easily revoked on logout without a blacklist and adds token expiry/key management complexity not needed for a single web server. |
| **5. Advantages & Disadvantages** | **Advantage:** Instant logout (`session.invalidate()`), no tokens exposed in JS `localStorage`, fresh role check from DB on every protected call.<br>**Disadvantage:** Session lives in one server's memory (if we scaled to 5 servers behind a load balancer without sticky sessions or Redis, sessions wouldn't share automatically), and manual session checks are repeated across controllers (`EventController`, `AdminController`). |
| **6. When we'd switch** | If we added a separate mobile app (`Android`/`Flutter`) or multiple backend servers, we would switch to stateless JWT / OAuth2 or Spring Security + Redis sessions, or centralize auth with Spring Security filters / an interceptor as endpoints grow. |
| **7. Proof in code** | `UserController.java` (`loginUser`, `getCurrentUser`, `logoutUser`), `AdminController.java` (`checkAdmin`), `EventController.java` (`getSessionUser`, ownership checks on `PUT`/`DELETE`), `dashboard.js` (`initDashboard`). |

---

## 10. Event Design Choices: `BigDecimal` Fee, `@Transient` Status & `PENDING` Approval

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `Event.java` stores entry `fee` as `BigDecimal` (`DECIMAL(10,2)`), keeps `approvalStatus` (`PENDING`/`APPROVED`/`REJECTED`) in MySQL, and computes time status (`Upcoming`/`Ongoing`/`Completed`) dynamically via `@Transient getStatus()`.<br>*Hinglish:* Paise ke liye `BigDecimal`, admin approval DB mein (`PENDING`/`APPROVED`/`REJECTED`), aur time ke hisaab se `Upcoming`/`Ongoing`/`Completed` runtime par `@Transient` se calculate hota hai. |
| **2. Why selected for EventHive** | `BigDecimal` avoids floating-point rounding bugs; `@Transient` avoids stale status columns in MySQL (no cron job needed to flip `"Upcoming"` to `"Ongoing"`); `PENDING` default + resetting organizer edits to `PENDING` ensures an Admin reviews every public event. |
| **3. Alternatives available** | `double`/`float` for fee; storing `Upcoming`/`Ongoing`/`Completed` in MySQL; allowing organizers to publish directly without approval. |
| **4. Why not those alternatives** | `double` causes precision errors for money. Storing time-based status in DB becomes wrong the minute an event starts unless a background job updates it. Unmoderated publishing lets any organizer put unapproved content on the campus homepage. |
| **5. Advantages & Disadvantages** | **Advantage:** Accurate currency, always-accurate event status, strong moderation control.<br>**Disadvantage:** Because `status` is `@Transient` (not a DB column), we cannot filter `"Upcoming"` directly in a simple SQL `WHERE status = 'Upcoming'` query — we filter by `start_date_time`/`end_date_time` or in JS/Java. |
| **6. When we'd switch** | For 100,000+ events where paging/filtering in SQL is required, we would query by `startDateTime > NOW()` directly in JPQL/SQL rather than filtering `@Transient` status in memory. |
| **7. Proof in code** | `Event.java` (`BigDecimal fee`, `approvalStatus`, `@Transient getStatus()`), `EventService.java` (`validateEvent`, `getApprovedEvents`), `EventController.java` (`createEvent`, `updateEvent`, `updateApprovalStatus`). |

---

## 11. Validation & Secret Config Strategy

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | **Validation:** HTML attributes (`required`, `min="1"`) + JS checks (`auth.js`, `dashboard.js`) + Java checks (`UserService.registerUser`, `EventService.validateEvent`) + DB constraints (`email UNIQUE`, `organizer_id FK`).<br>**Secrets:** `application.properties` reads `${DB_PASSWORD:}` and gitignored `application-local.properties`. |
| **2. Why selected for EventHive** | Three layers of validation give fast UI feedback while guaranteeing invalid data cannot bypass JS via Postman/curl. Externalizing passwords keeps Git safe. |
| **3. Alternatives available** | Frontend-only JS validation; Bean Validation (`@Valid`, `@NotBlank`) annotations everywhere; hardcoding DB passwords in `application.properties`. |
| **4. Why not those alternatives** | Frontend-only checks can be bypassed in 5 seconds. Hardcoding passwords leaks credentials in Git. (`spring-boot-starter-validation` is in `pom.xml`, though explicit `if` validation in `EventService`/`UserService` is currently used because cross-field rules like `endDateTime > startDateTime` are clearer in plain `if` blocks for beginners.) |
| **5. Advantages & Disadvantages** | **Advantage:** Honest, easy-to-trace validation and zero committed secrets.<br>**Disadvantage:** Cross-field `if` checks are manual instead of declarative `@NotBlank` annotations, and `RuntimeException` messages must be carefully caught in controllers so `500` errors don't leak. |
| **6. When we'd switch** | As models grow, adding `@NotBlank`/`@Email` + `@Valid` + `@ControllerAdvice` global exception handling reduces repetitive `try/catch` blocks; in cloud hosting, secrets move to environment variables or a Secrets Manager. |
| **7. Proof in code** | `UserService.java`, `EventService.java`, `src/main/resources/application.properties`, `.gitignore`, `application-local.properties.example`. |

---

## 12. Student Registration Integrity: `@UniqueConstraint` + `@Transactional` + `PESSIMISTIC_WRITE` Row Lock

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `Registration.java` uses a database `@UniqueConstraint` on `(student_id, event_id)`, and `RegistrationService.registerStudent` locks the event row inside `@Transactional` via `EventRepository.findByIdForUpdate` (`SELECT ... FOR UPDATE`).<br>*Hinglish:* Duplicate rokne ke liye `(student_id, event_id)` par DB unique constraint aur last seat overbooking rokne ke liye `@Transactional` + `PESSIMISTIC_WRITE` row lock use kiya hai. |
| **2. Why selected for EventHive** | A plain Java `count < capacity` check without locking can overbook if two students click Register at the exact same millisecond, and a Java-only duplicate check can race without a DB unique constraint. |
| **3. Alternatives available** | Java-only `if` checks; `synchronized` Java method; Optimistic locking (`@Version`); storing an `available_seats` counter column updated via atomic SQL `UPDATE`. |
| **4. Why not those alternatives** | Java-only checks fail under concurrent requests. `synchronized` only locks inside one JVM. Optimistic locking retries can throw errors under contention. An atomic counter column duplicates derived state. |
| **5. Advantages & Disadvantages** | **Advantage:** Strong data integrity in MySQL for both duplicate protection and last-seat concurrency with minimal code; cancelled rows are reactivated cleanly without breaking the unique key.<br>**Disadvantage:** Pessimistic locking briefly waits on the locked event row while registration runs, which could slow very massive ticket drops (thousands per second). |
| **6. When we'd switch** | For huge stadium-scale ticket bursts, we would switch to optimistic locking with retries, Redis seat holds, or a conditional atomic SQL counter update. |
| **7. Proof in code** | `Registration.java` (`uk_student_event`), `EventRepository.java` (`findByIdForUpdate`), `RegistrationService.java` (`registerStudent`, `cancelRegistration`), `RegistrationController.java`. |

---

## 13. Email OTP Sandbox: `SecureRandom` + BCrypt OTP Hash + Optional `JavaMailSender`

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `OtpService` generates a 6-digit `SecureRandom` code, stores its BCrypt hash in `otp_verifications` (10-min expiry, max 5 attempts, single-use `verifiedAt`), and delivers via `Optional<JavaMailSender>` if `spring.mail.host` is configured — or clearly labelled **Simulated Local OTP Mode** if SMTP isn't configured.<br>*Hinglish:* `SecureRandom` OTP banakar uska BCrypt hash `otp_verifications` mein save karte hain (10-min expiry + 5-attempt limit); agar SMTP set ho toh `JavaMailSender` mail bhejta hai, warna Simulated Local OTP Mode dikhta hai. |
| **2. Why selected for EventHive** | Keeps the app runnable out of the box without requiring external Mailtrap/SMTP credentials to start (`LIBRARIES_AND_INTEGRATIONS.md`), while still demonstrating real backend OTP security (hashing, expiry, attempt limits, one-time use). |
| **3. Alternatives available** | Hardcoded fixed OTP (`123456`); mandatory real SMTP only; SMS OTP gateway (Twilio); authenticator TOTP app. |
| **4. Why not those alternatives** | Fixed OTPs (`123456`) teach bad security habits. Mandatory SMTP crashes local demos when credentials aren't set. SMS/Twilio adds paid third-party accounts. |
| **5. Advantages & Disadvantages** | **Advantage:** Works safely offline (`SIMULATED_LOCAL`) or with Mailtrap (`SMTP_TEST`), never logs plain OTPs, blocks brute-force guesses.<br>**Disadvantage:** In `SIMULATED_LOCAL` mode (without SMTP configured), the demo code is shown on `verify-otp.html`, so it proves the backend OTP logic rather than real email inbox delivery. |
| **6. When we'd switch** | For a live college deployment, we would require configured SMTP (`spring.mail.host`) or an institutional OAuth/SSO login and disable `SIMULATED_LOCAL` in production profiles. |
| **7. Proof in code** | `pom.xml` (`spring-boot-starter-mail`), `OtpVerification.java`, `OtpVerificationRepository.java`, `OtpService.java`, `OtpController.java`, `UserController.java`, `verify-otp.html`, `auth.js`. |

---

## 14. Paid Event Checkout: `razorpay-java` SDK (`Utils.verifyPaymentSignature`) + Simulated Local Fallback

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | Added `com.razorpay:razorpay-java` (`1.4.10`). `PaymentService` creates orders on the backend reading `Event.getFee()` (`BigDecimal`), saves `PENDING_PAYMENT` + `payments` row (`CREATED`), opens official Razorpay Test Checkout (`RAZORPAY_TEST`) when `rzp_test_` keys are set (or clearly labelled `SIMULATED_LOCAL` panel when unset), and verifies payment signatures via `Utils.verifyPaymentSignature(options, razorpayKeySecret)` before locking the event again and marking `CONFIRMED`.<br>*Hinglish:* Backend par `razorpay-java` SDK (`RazorpayClient` aur `Utils.verifyPaymentSignature`) se server-side order creation aur HMAC signature verification hota hai; agar local machine par Razorpay test keys na hon toh application bina crash hue clearly labelled `SIMULATED_LOCAL` mode chalati hai. |
| **2. Why selected for EventHive** | College event portals in India commonly demonstrate Razorpay Test Mode; using the official Java SDK keeps HMAC-SHA256 verification and `orders.create` clean and standard without storing any card/UPI PIN data (`SECURITY_AND_SANDBOX.md`). Dual mode ensures the viva works both online with Razorpay keys and offline locally. |
| **3. Alternatives available** | Direct REST HTTP calls with `RestTemplate`/`WebClient` + manual `javax.crypto.Mac` HMAC code; Stripe / PayPal; client-side Checkout only (trusting JS `handler` without backend verification); fake instant `"Paid"` toggle. |
| **4. Why not those alternatives** | Client-side-only confirmation is insecure because anyone can spoof a browser success request. Writing raw Razorpay HTTP signing manually reinvents what `razorpay-java` (`1.4.10`) already provides in 4 lines (`Utils.verifyPaymentSignature`). Stripe/PayPal are less common for Indian college fee demos. Fake instant `"Paid"` toggles violate truth labelling. |
| **5. Advantages & Disadvantages** | **Advantage:** Server controls price (`Event.getFee()`), blocks live keys (`rzp_live_`), verifies HMAC signature using secret kept strictly on backend, prevents overbooking even between checkout open and payment complete, and cleans up failed payments cleanly (`FAILED` without confirming seat).<br>**Disadvantage:** Uses an extra `payments` table (`payment_mode` distinguishes `RAZORPAY_TEST` vs `SIMULATED_LOCAL`) and synchronous HTTP checkout callback (no Razorpay webhook endpoint for delayed async retries yet; `razorpay-java` pulls `org.json:json` alongside Spring Test's `android-json`). |
| **6. When we'd switch** | For real production fee collection, we would enable Razorpay Webhooks (`payment.captured`) signed by a webhook secret, configure refunds on cancellation, enforce `rzp_live_` in production profiles only, and exclude duplicate `android-json` test classpath jars. |
| **7. Proof in code** | `pom.xml` (`razorpay-java:1.4.10`), `database/eventhive.sql` (`payments`), `Payment.java`, `PaymentRepository.java`, `PaymentService.java` (`createOrder`, `verifyPayment`, `failPayment`), `PaymentController.java`, `RazorpaySignatureSdkTest.java`, `event-details.js`, `dashboard.js`. |

---

## 15. QR Tickets & Gate Attendance: ZXing (`3.5.4`) + `html5-qrcode` (`2.3.8`) + Pessimistic Single-Use Check-In

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | Backend adds Google **ZXing** (`core` + `javase` `3.5.4`) to generate `260x260` PNG QR images on the fly encoding only a unique random token (`EH-...`) stored in `tickets`. Frontend bundles **`html5-qrcode`** (`2.3.8`) locally on `admin-dashboard.html` for camera & QR image file scanning plus a manual ticket code fallback. `TicketService.checkInTicket()` locks the row (`findByTicketCodeForUpdate`) and distinguishes `VALID`, `ALREADY_CHECKED_IN`, `WRONG_EVENT`, and `INVALID`.<br>*Hinglish:* Backend par **ZXing** sirf random `EH-...` ticket token ka QR PNG banata hai (DB mein sirf token store hota hai, image nahi), aur Admin dashboard par local **`html5-qrcode`** + manual code box row-lock check se single-use attendance mark karta hai. |
| **2. Why selected for EventHive** | Keeping only the unguessable `ticket_code` in `tickets` (not `BLOB` QR PNGs and not student personal info inside the QR) follows privacy and normalization best practices (`DATABASE_DESIGN.md`, `SECURITY_AND_SANDBOX.md`). Bundling `html5-qrcode.min.js` locally avoids internet dependency during lab demos while supporting both webcam scan and PNG file upload. |
| **3. Alternatives available** | Storing base64/BLOB QR images in MySQL; encoding student email/name as JSON in the QR; client-side QR generation only (`qrcode.js`); writing a custom Reed-Solomon QR encoder; webcam-only scanning without manual/file fallback. |
| **4. Why not those alternatives** | Storing PNG/base64 blobs bloats the database unnecessarily. Encoding student email/details in QR leaks PII and invites trust-the-client bugs if verified only in JS. Custom QR math violates using standard libraries. Webcam-only fails on lab PCs without cameras. |
| **5. Advantages & Disadvantages** | **Advantage:** Zero personal data inside QR images, lightweight MySQL `tickets` table, concurrent-safe single-use lock (`findByTicketCodeForUpdate`), works both with camera, uploaded QR file, and manual entry, plus blocks cancelling after check-in.<br>**Disadvantage:** Adding ZXing + bundled `html5-qrcode.min.js` (~375 KB) increases dependency footprint, and gate check-in requires an Admin session. |
| **6. When we'd switch** | At large multi-gate festivals, we might issue offline-verifiable signed JWT/Ed25519 gate tokens with periodic sync and delegate scanner permissions to dedicated `VOLUNTEER`/`ORGANIZER` scanner accounts. |
| **7. Proof in code** | `pom.xml` (`com.google.zxing:core`, `javase` `3.5.4`), `database/eventhive.sql` (`tickets`), `Ticket.java`, `TicketRepository.java`, `TicketService.java` (`issueTicketForRegistration`, `generateQrPng`, `checkInTicket`), `TicketController.java`, `ZxingQrTicketTest.java`, `student-dashboard.html`, `admin-dashboard.html`, `dashboard.js`, `event-details.js`, `vendor/html5-qrcode.min.js`. |

---

## 16. Notifications: MySQL Table + Modest 30s Polling (`setInterval`) vs WebSocket

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | Notifications are saved persistently in MySQL (`notifications` table) by `NotificationService` (`notifyUser`, `notifyAdmins`) during real actions (registration, payment verification, QR check-in, event submit/approval). Dashboards poll `GET /api/notifications/my` on load and every 30 seconds via `setInterval`, and support ownership-checked `PATCH /api/notifications/{id}/read` & `/read-all`.<br>*Hinglish:* Notifications MySQL (`notifications`) mein save hoti hain aur dashboards har 30 second par `GET /api/notifications/my` poll karke unread count aur list refresh karte hain — bina WebSocket complexity ke. |
| **2. Why selected for EventHive** | Explicitly recommended by `LIBRARIES_AND_INTEGRATIONS.md` and `SECURITY_AND_SANDBOX.md` ("Database + simple polling first; poll a small unread-notification endpoint at a modest interval"). Alerts survive page reloads and offline gaps because they are stored in MySQL, and Nandi can explain REST polling in 10 seconds. |
| **3. Alternatives available** | Spring WebSocket + STOMP (`spring-boot-starter-websocket` + SockJS); Server-Sent Events (`SseEmitter`); Firebase Cloud Messaging (FCM) browser push; SMS/Twilio or WhatsApp APIs. |
| **4. Why not those alternatives** | WebSocket/STOMP adds stateful socket subscriptions, handshake troubleshooting, and message broker overhead for low-frequency college event alerts. FCM and Twilio require paid accounts/API keys and still need MySQL history for the notification feed. |
| **5. Advantages & Disadvantages** | **Advantage:** Persistent unread history across logins/refreshes, simple REST CRUD with strict owner `403` guards, no external push service keys required, and honest labelling ("In-app database alerts, no external SMS/email push").<br>**Disadvantage:** Alerts update within up to 30 seconds (unless triggered on the current user's action), not instant sub-second push, and generate one light `GET` per logged-in tab every 30s. |
| **6. When we'd switch** | If EventHive needed instant live chat or sub-second live seat-map broadcasts to thousands of users, we would upgrade the alert stream to Spring WebSocket/STOMP or Server-Sent Events (`SseEmitter`) backed by the same `notifications` table. |
| **7. Proof in code** | `database/eventhive.sql` (`notifications`), `Notification.java`, `NotificationRepository.java`, `NotificationService.java`, `NotificationController.java`, triggers in `RegistrationService`, `PaymentService`, `TicketService`, `EventController`, and polling UI in `student-dashboard.html`, `organizer-dashboard.html`, `admin-dashboard.html`, `dashboard.js`. |

---

## 17. Help Chatbot: MySQL `faqs` Keyword Matching First + Optional Google AI Studio Backend Fallback

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `FaqService.answerQuestion()` checks the MySQL `faqs` table first using token/keyword scoring (filtering stopwords and shared words like `"event"`, requiring `score >= 3`). If matched, it answers honestly as `"Stored FAQ Knowledge Base"`. If unknown, it only calls Google AI Studio (`java.net.http.HttpClient`) when `gemini.api.key` is configured server-side; otherwise it returns `"NO_MATCH"` without inventing facts.<br>*Hinglish:* Chatbot pehle MySQL `faqs` table par simple Java keyword matching chalata hai; agar unknown question ho aur `gemini.api.key` unset ho toh chatbot fake answer nahi banata balki clearly `"Not Found in Stored FAQs"` batata hai. |
| **2. Why selected for EventHive** | Follows `LIBRARIES_AND_INTEGRATIONS.md` and `SECURITY_AND_SANDBOX.md`: works reliably offline with zero paid API keys, prevents LLM hallucinations on event dates/fees, keeps optional `gemini.api.key` strictly out of browser JS, and labels the answer source honestly (`INTEGRATION_TRUTH_LABELS.md`). |
| **3. Alternatives available** | Hardcoding `if/else` replies inside browser JS; calling an external LLM directly for every question (and from frontend JS); embedding vector search / RAG libraries. |
| **4. Why not those alternatives** | Browser-side AI calls leak API keys publicly and bypass stored FAQs. Hardcoded JS arrays cannot be updated in MySQL. Vector databases add heavy infrastructure unnecessary for 8–30 college FAQs. |
| **5. Advantages & Disadvantages** | **Advantage:** Works 100% offline with MySQL FAQs, zero extra Maven dependencies (uses JDK `HttpClient`), refuses to invent facts on unknown queries, and shows truthful source badges in the widget.<br>**Disadvantage:** Keyword scoring does not handle complex paraphrasing or synonyms unless listed in `faqs.keywords` (when optional Google AI fallback is turned off). |
| **6. When we'd switch** | If a university needed natural conversational queries across hundreds of PDF policy handbooks, we would configure a server-side LLM + retrieval (RAG) pipeline with admin-managed document indexing. |
| **7. Proof in code** | `database/eventhive.sql` (`faqs`), `application-local.properties.example` (`gemini.api.key`), `Faq.java`, `FaqRepository.java`, `FaqService.java` (`answerQuestion`, `scoreFaq`, `seedDefaultFaqsIfEmpty`, `askGoogleAiStudio`), `FaqController.java`, `EventhiveApplication.java`, `main.js` (`initFaqHelpWidget`), `style.css`. |

---

## 18. Admin Analytics: Live MySQL JPQL Aggregates + Bundled `Chart.js` (`4.4.1`) vs Hardcoded Canvas/SVG

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `AdminController` queries real MySQL aggregates via `EventRepository.countEventsGroupedByCategory()`, `RegistrationRepository.countByStatusIgnoreCase("CONFIRMED")`, `TicketRepository.countByStatusIgnoreCase("CHECKED_IN")`, and per-event confirmed registration counts (`GET /api/admin/overview` & `/api/admin/analytics`). Frontend renders responsive Bar (**Confirmed Registrations by Event**) and Doughnut (**Events by Category**) graphs using locally bundled `chart.umd.min.js` (`4.4.1`) with `.destroy()` cleanup on refresh.<br>*Hinglish:* Admin dashboard ke saare numbers aur dono **Chart.js** graphs seedhe MySQL `COUNT` aur `GROUP BY` queries se aate hain (`chart.umd.min.js` locally bundled hai taaki offline bhi chale). |
| **2. Why selected for EventHive** | `FEATURE_SCOPE_AND_FLOWS.md` requires real MySQL values (never hardcoded numbers) and recommends **Chart.js** (`LIBRARIES_AND_INTEGRATIONS.md`). Bundling `chart.umd.min.js` works reliably offline in a viva lab, and calling `.destroy()` prevents stale chart overlays when Admin approves/scans in the same session. |
| **3. Alternatives available** | Hand-drawing `<canvas>` or `<svg>` charts in JS; loading Chart.js from CDN only; using paid BI dashboards or server-rendered JFreeChart images. |
| **4. Why not those alternatives** | Hand-drawing responsive canvas tooltips, legends, and scales reinvents a library unnecessarily (`CODING_RULES.md`). CDN-only fails without campus Wi-Fi. JFreeChart static images aren't interactive and add heavy desktop Swing graphics dependencies. |
| **5. Advantages & Disadvantages** | **Advantage:** 100% live accuracy matching MySQL rows, crisp tooltips & responsive resizing, zero hardcoded demo metrics, and works offline.<br>**Disadvantage:** Adds a 201 KB local vendor file (`chart.umd.min.js`), and charting dozens of events on one bar chart requires capping to top events (`slice(0, 8)`) for readability. |
| **6. When we'd switch** | If Admin needed date-range filtering or exportable PDF/CSV reports across thousands of events, we would add parameterized SQL date filters (`/api/admin/analytics?from=...&to=...`) and CSV export endpoints. |
| **7. Proof in code** | `EventRepository.java` (`countEventsGroupedByCategory`), `RegistrationRepository.java` (`countByStatusIgnoreCase`), `TicketRepository.java` (`countByStatusIgnoreCase`), `AdminController.java` (`getAdminOverview`, `getAdminAnalytics`), `admin-dashboard.html`, `portal.css`, `vendor/chart.umd.min.js`, `dashboard.js` (`renderAdminAnalyticsCharts`). |

---

## 19. Role-Specific Profile Fields: `String clubId` (`^\d{6}$`) + Student Academic Fields (`rollNo`, `course`, `batch`)

| Point | Explanation (Simple English + Hinglish) |
|---|---|
| **1. What we use & what it does** | `User.java` (`users` table) stores nullable `roll_no`, `course`, `batch` (required on `STUDENT` signup) and exact 6-digit `club_id` (`String`, validated via `^\d{6}$`, required on `ORGANIZER` signup). `auth.js` dynamically toggles `.disabled` and `.required` so hidden fields never block role switching on `signup.html`.<br>*Hinglish:* `User` entity mein Students ke liye `Roll No`, `Course`, `Batch` aur Clubs ke liye `6-digit Club ID` (`String` mein store taaki leading zero na kate) add kiye hain; role badalne par `syncRoleFields()` hidden inputs ko disable karta hai. |
| **2. Why selected for EventHive** | Storing `clubId` as `VARCHAR(10)` (`String`) rather than `INT` preserves leading zeros (`045812`). Making the columns nullable in MySQL lets existing accounts (`Campus Admin` and earlier test rows) migrate safely via Hibernate `ddl-auto=update`, while Java & JS enforce strict presence/format at signup. |
| **3. Alternatives available** | Storing `clubId` as SQL `INT`; creating separate `student_profiles` and `club_profiles` tables; prompting Roll No/Course/Batch on every event booking instead of once at signup. |
| **4. Why not those alternatives** | `INT` drops leading zeros (`045812` -> `45812`). Separate profile tables require extra joins on every login, roster, and admin overview for a single-campus college app. Repeating Roll No/Course/Batch on every registration annoys students when it belongs to their account profile. |
| **5. Advantages & Disadvantages** | **Advantage:** One-time signup entry auto-populates Student Dashboard, Organizer Participant Rosters, and Admin Users tables; null-safe `HashMap` responses prevent `Map.of` `NullPointerException`; duplicate unverified club/student signups show a direct `verify-otp.html` link.<br>**Disadvantage:** Existing pre-Step-6 accounts have `null` in those new columns unless edited later via DB or a future profile-edit endpoint. |
| **6. When we'd switch** | If Student profiles expanded to 15+ fields (address, emergency contact, ID photo) or multi-year academic transfers, moving them to dedicated `student_profiles` and `clubs` tables with a profile-edit API would normalize further. |
| **7. Proof in code** | `database/eventhive.sql` (`users`), `User.java`, `UserService.java` (`registerUser`, `UnverifiedEmailExistsException`), `UserController.java`, `RegistrationController.java` (`getEventParticipants`), `AdminController.java` (`getAdminOverview`), `signup.html`, `auth.js` (`syncRoleFields`), `student-dashboard.html`, `organizer-dashboard.html`, `admin-dashboard.html`, `dashboard.js`. |
