# EventHive — Hinglish Viva Preparation Guide (Nandi)

**Purpose:** Simple Hinglish notes taaki Nandi bina ratta maare apne words mein samajh aur explain kar sake ki EventHive kaise kaam karta hai, kaunsi file kya karti hai, aur abhi tak kya ban chuka hai vs kya baaki hai.

*(Examiner cross-questions jaise "Why JPA instead of JDBC?" ya "Why Session instead of JWT?" ke liye [TECHNOLOGY_DECISION_REGISTER.md](file:///c:/Users/as/Downloads/eventhive-main/TECHNOLOGY_DECISION_REGISTER.md) bhi dekhein.)*

---

## 1. 60-Second Project Intro (Hinglish Mein)

> "Sir/Ma'am, EventHive ek College Event Management Portal hai jo **Java**, **Spring Boot**, **Spring Data JPA**, **MySQL**, aur plain **HTML, CSS, JavaScript** se bana hai. Naye Student aur Club Organizer signup par BCrypt password hash ke saath register karte hain aur 6-digit OTP se account verify karte hain (agar SMTP configured ho toh `JavaMailSender` test mail bhejta hai, warna clearly labelled Simulated Local OTP Mode chalta hai). Verified user server-side `HttpSession` se login karta hai. Organizers events submit karte hain (`PENDING`), Admin approve karta hai (`APPROVED`), aur Students available seats dekh kar free events ya **Razorpay Test Mode** / Simulated Local Test Payment se confirm hone par unique **ZXing QR ticket** paate hain. Gate par Admin **`html5-qrcode`** scanner ya manual ticket code se single-use check-in karta hai aur MySQL data par based **Chart.js** analytics dekhta hai; teeno roles ko MySQL **In-App Notifications** milte hain (30s polling), aur har page par MySQL `faqs` par based **FAQ Help** chatbot widget hai."

---

## 2. Module-by-Module Logic (Hinglish Mein)

### Module A: Signup, OTP Verification aur Login (Steps 2 & 5a)
1. **Signup:** `signup.html` -> `UserController.registerUser()` (`POST /api/users/register`) -> sirf `STUDENT` ya `ORGANIZER` allow -> `UserService` password BCrypt hash karke `verified = false` ke saath save karta hai.
2. **OTP Generation (`OtpService.generateAndDeliverOtp`):**
   - `SecureRandom` se 6-digit code banta hai, aur uska **BCrypt hash** (`otp_hash`) `otp_verifications` table mein 10-minute expiry aur `attemptCount = 0` ke saath save hota hai.
   - Agar `spring.mail.host` set hai toh `JavaMailSender` test email bhejta hai (`SMTP_TEST`); agar nahi set hai toh app crash nahi hoti aur `verify-otp.html` par clearly **"Simulated Local OTP Mode"** notice ke saath demo code dikhta hai (server logs mein OTP print nahi hota).
3. **OTP Verification (`POST /api/otp/verify`):**
   - `OtpService.verifyOtp()` check karta hai: code expire toh nahi hua (10 min), 5 wrong attempts exceed toh nahi hue, aur `BCrypt` hash match hota hai ya nahi.
   - Sahi code par `verified_at` set hota hai (taaki wahi OTP dubara use na ho sake) aur `users.verified = true` ho jaata hai.
4. **Login & Session:** `POST /api/users/login` password aur `user.isVerified()` check karta hai (unverified hone par `403`), phir `HttpSession` mein `userId` & `userRole` save karta hai.

### Module B: Event CRUD & Admin Approval (Step 3)
- `Event.java` mein `capacity`, `registrationDeadline`, `paid`, `fee` (`BigDecimal`), `approvalStatus`, aur `@ManyToOne User organizer` (`organizer_id` FK) hain.
- `@JsonIgnore` `Event.organizer` par hai taaki public JSON mein user password/email na aaye; `@Transient` `getStatus()` aur `getAvailableSeats()` runtime par calculate hote hain.
- Organizer event banata hai (`PENDING`) -> Admin approve karta hai (`PATCH /api/events/{id}/status`) -> tabhi public `events.html` par dikhta hai.

### Module C: Student Registration, Seat Locking & Participants (Step 4)
- `RegistrationService.registerStudent()` `@Transactional` mein `EventRepository.findByIdForUpdate()` (`PESSIMISTIC_WRITE`) se event row lock karta hai, `APPROVED`, deadline, capacity, aur duplicate check karta hai, aur `registrations` (`uk_student_event`) mein save karta hai.
- `DELETE /api/registrations/{id}` sirf owner student ko event start hone se pehle cancel karne deta hai (`CANCELLED`), aur baad mein re-register karne par wahi row reactivate ho jaati hai.
- `GET /api/events/{id}/registrations` se sirf owner Organizer ya Admin participants dekh sakte hain.

### Module D: Paid Events & Razorpay Test Mode (Step 5b)
- `POST /api/payments/create-order`: `PaymentService` pehle `Event` row ko `PESSIMISTIC_WRITE` se lock karta hai, paid fee `> 0`, deadline, duplicates, aur seats check karta hai, aur `registrations` mein `status = "PENDING_PAYMENT"` save karta hai.
- Price hamesha server par `event.getFee()` (`BigDecimal`) se li jaati hai — browser se koi amount accept nahi hota.
- Agar `application-local.properties` mein `razorpay.key-id` (`rzp_test_...`) aur `razorpay.key-secret` set hon toh `RazorpayClient` asli Razorpay Test Order (`RAZORPAY_TEST`) banata hai (aur `rzp_live_` keys block hoti hain). Agar keys set nahi hon toh app crash nahi hoti aur `SIMULATED_LOCAL` test order banta hai.
- `POST /api/payments/verify`: `RAZORPAY_TEST` mein `Utils.verifyPaymentSignature(options, razorpayKeySecret)` se HMAC-SHA256 signature verify karne ke baad hi (aur dobara event lock + capacity check karke) `payments.status = "SUCCESS"` aur `registrations.status = "CONFIRMED"` hota hai.
- `POST /api/payments/fail`: Payment fail ya popup close hone par `payments.status = "FAILED"` hota hai aur registration `PENDING_PAYMENT` par hi rehta hai — seat confirm nahi hoti.

### Module E: QR Tickets aur Admin Gate Check-In (Step 5c)
- Jab registration `CONFIRMED` hoti hai (free registration ya verified paid test payment ke baad), `TicketService.issueTicketForRegistration()` `tickets` table mein ek random ticket code (`EH-...` + 16 hex chars) status `"ISSUED"` ke saath banata hai.
- Student `GET /api/tickets/{registrationId}/qr` call karta hai -> `TicketController` session ownership verify karta hai, aur **ZXing** (`QRCodeWriter` + `MatrixToImageWriter`) sirf `ticketCode` ko `260x260` PNG QR image mein convert karta hai (image MySQL mein save nahi hoti, na hi personal data/password QR mein daala jaata hai).
- Admin `admin-dashboard.html` par **`html5-qrcode`** camera/file scanner ya manual ticket code form se `POST /api/tickets/check-in` bhejta hai -> Java row lock (`findByTicketCodeForUpdate`) karke 4 saaf states deta hai: `VALID` (`200`, `CHECKED_IN` + `checked_in_at` set), `ALREADY_CHECKED_IN` (`409`), `WRONG_EVENT` (`400`), ya `INVALID` (`404`/`400`). Check-in ke baad registration cancel nahi ho sakti.

### Module F: In-App Notifications & Polling (Step 5d)
- `notifications` table mein har alert (`user_id`, `type`, `message`, `is_read`, `created_at`) save hota hai.
- Backend triggers: registration/cancellation (`RegistrationService`), paid verification (`PaymentService`), QR check-in (`TicketService`), event submission (`EventController` -> Admins), aur Admin approval/rejection (`EventController` -> Organizer).
- Teeno dashboards `GET /api/notifications/my` har 30 seconds par poll karte hain, unread count dikhate hain, aur **Mark Read** / **Mark All Read** ownership check ke saath update karte hain. Dashboard clearly batata hai ki ye in-app database alerts hain (koi external SMS/email push nahi).

### Module G: Stored FAQ Help Chatbot (Step 5e)
- `faqs` table mein EventHive portal ke questions, answers, keywords, aur categories save rehte hain (startup par missing hone par 8 default FAQs seed hote hain).
- `POST /api/faqs/ask` par `FaqService.answerQuestion()` query ke important words ko stored keywords (`+4`) aur question words (`+2`) se score karta hai. Match milne par `"FAQ_DATABASE"` source ke saath jawab milta hai.
- Agar koi unknown sawaal poocha jaaye aur `gemini.api.key` configured na ho, toh chatbot jhootha jawab invent nahi karta — saaf kehta hai ki answer stored FAQs mein available nahi hai (`"NO_MATCH"`). Optional Google AI Studio fallback sirf server-side `gemini.api.key` set hone par hi chalta hai.

### Module H: Admin Analytics & `Chart.js` Graphs (Step 5f)
- `AdminController` (`/api/admin/overview` aur `/api/admin/analytics`) koi hardcoded number use nahi karta — saari ginti seedhe MySQL repositories (`UserRepository.countByRole`, `EventRepository.countEventsGroupedByCategory`, `RegistrationRepository.countByStatusIgnoreCase`, `TicketRepository.countByStatusIgnoreCase`) se aati hai.
- `admin-dashboard.html` par 5 live stat cards aur local `chart.umd.min.js` (`4.4.1`) se 2 charts (**Confirmed Registrations by Event** Bar Chart aur **Events by Category** Doughnut Chart) bante hain; refresh hone par `dashboard.js` pehle purane chart par `.destroy()` call karta hai.

---

## 3. Examiner ke Important Viva Questions (Hinglish Answers)

1. **Aapka OTP real email bhejta hai ya simulated hai?**
   - Hum dono support karte hain aur interface mein sach batate hain: agar `spring.mail.host` configured ho toh `JavaMailSender` test SMTP mail bhejta hai (`SMTP_TEST`); warna local demo mein **Simulated Local OTP Mode** (`SIMULATED_LOCAL`) chalta hai jisme backend wahi real `SecureRandom` + BCrypt hash + 10-min expiry + 5-attempt limit logic chalata hai.
2. **OTP ko plain text ki jagah BCrypt hash mein kyun save kiya aur server logs mein print kyun nahi kiya?**
   - Agar koi `otp_verifications` table ya terminal logs dekh le toh active OTP padh kar kisi aur ka account verify na kar paye.
3. **Ek OTP verify hone ke baad wahi OTP dubara use kyun nahi ho sakta?**
   - Verify hote hi `verifiedAt` timestamp set ho jaata hai aur `verified = true` ho jaata hai, aur repository sirf `verifiedAt IS NULL` wali latest row hi check karta hai.
4. **Galat OTP daalne par `attemptCount` kaise badhta hai?**
   - Galat code par `attemptCount + 1` karke `otpRepository.save(record)` bina `@Transactional` rollback ke save hota hai. 5 galat attempts ke baad wahi OTP lock ho jaata hai aur user ko **Resend OTP** karna padta hai.
5. **Duplicate registration aur last seat race condition kaise roki?**
   - `uk_student_event` `UNIQUE (student_id, event_id)` constraint duplicates rokta hai, aur `@Transactional` + `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) concurrent last-seat overbooking rokta hai.
6. **Student dashboard ya admin URL hack karne par kya hota hai?**
   - `dashboard.js` redirect karta hai aur Java backend controllers `HttpSession` + DB role check karke `403 Forbidden` return karte hain.
7. **Paid event mein browser se fake success call karke koi free mein ticket kyun nahi pa sakta?**
   - Browser ko `PENDING_PAYMENT` se `CONFIRMED` karne ka koi direct button ya API nahi hai. `RAZORPAY_TEST` mode mein Java backend `Utils.verifyPaymentSignature(...)` se server-side secret key (`razorpayKeySecret`, jo kabhi browser ko nahi jaati) use karke HMAC-SHA256 signature verify karta hai, aur seat count bhi dobara lock karke check karta hai.
8. **Agar Razorpay keys set na hon toh kya project crash ho jaata hai?**
   - Nahi. `PaymentService` check karta hai ki test keys set hain ya nahi; agar keys unset hain toh cleanly **Simulated Local Test Payment Mode** (`SIMULATED_LOCAL`) chalta hai jisme user ko sach bataya jaata hai ki yeh local simulation hai. Live keys (`rzp_live_`) bhi deliberately block ki gayi hain.
9. **QR code mein kya data store hota hai aur QR image MySQL mein save kyun nahi karte?**
   - QR code mein sirf random unique token (`EH-...`) hota hai — koi email, phone, ya password nahi. Image bytes DB mein save karne se MySQL heavy hota hai; isliye DB mein sirf `ticket_code` store hai aur `/api/tickets/{id}/qr` call hone par ZXing runtime par PNG image banata hai.
10. **Ek hi QR ticket do baar scan karne par ya galat event gate par kya hota hai?**
   - `TicketService.checkInTicket()` row lock (`PESSIMISTIC_WRITE`) use karta hai. Pehli scan par status `ISSUED` -> `CHECKED_IN` ho jaata hai aur `checked_in_at` save hota hai (`VALID`). Doosri scan par `409 Conflict` ke saath **"Already Checked In"** milta hai. Agar galat event select ho toh **"Wrong Event"** aata hai aur check-in mark nahi hota.
11. **Notifications ke liye WebSocket kyun nahi aur Database + 30s Polling kyun?**
   - BSc level project mein MySQL table + `setInterval(30000)` simple hai, user ke offline hone par bhi notifications DB mein save rehti hain, aur server par heavy STOMP/WebSocket session memory nahi lagti. Ownership check ensures koi doosre user ki notification read mark nahi kar sakta.
12. **Kya aapka chatbot true AI hai ya keyword matching hai? Agar unknown sawaal puche toh kya hoga?**
   - Truth label zaroori hai: default mode **Stored FAQ Knowledge Base** hai (`MySQL faqs` table par Java token/keyword matching). Agar question stored FAQs se match nahi karta aur `gemini.api.key` unset ho, toh app `"Not Found in Stored FAQs"` return karti hai — koi fake date, fee, ya policy invent nahi karti. Google AI Studio API bilkul optional hai aur sirf backend par call hoti hai.
13. **Admin Dashboard ke charts aur numbers fake toh nahi hain? Live update kaise hote hain?**
   - Sab real MySQL queries hain (`SELECT ... GROUP BY category`, `COUNT(*)` for `CONFIRMED` registrations aur `CHECKED_IN` tickets). Jaise hi koi student register ya check-in hota hai, MySQL row update hoti hai aur `/api/admin/analytics` se **Chart.js** charts me data turant reflect hota hai.

---

## 4. Current Demo Checklist (Step 5f — Full Portal Demo)

1. `MySQL80` aur `.\mvnw.cmd spring-boot:run` chalu karein (http://localhost:8080/index.html).
2. Neeche right mein **FAQ Help** test karein (ek known question aur ek unknown cafeteria/wifi question).
3. Student signup -> OTP verify -> login -> free event ya paid Razorpay Test Mode se register karein -> QR ticket (`EH-...`) dekhein.
4. Admin login (`admin-dashboard.html`) par **5 Summary Cards** + dono **Chart.js** graphs dikhayein, aur Student ka QR ticket check-in karein (check-in hone par analytics count aur Student notifications dono update honge).
5. MySQL mein saare tables aur counts verify karwayein (`users`, `otp_verifications`, `events`, `registrations`, `payments`, `tickets`, `notifications`, `faqs`).

---

## 5. Update History
- **Steps 0–4:** Git backup, seed SQL, safe DB config, UI redesign, safe DOM, `HttpSession` auth, Event CRUD & Admin approval, Student Registration with row-locking.
- **Step 5a:** `OtpVerification` table, `OtpService` (`SecureRandom`, BCrypt OTP hash, 10-min expiry, 5-attempt limit, `JavaMailSender` / Simulated fallback), `OtpController`, `verify-otp.html`, aur unverified login block.
- **Step 5b:** `razorpay-java` (`1.4.10`), `Payment` entity (`payments` table), `PaymentService` (`RazorpayClient`, `Utils.verifyPaymentSignature`, `rzp_live_` guard, Simulated Local fallback), `PaymentController`, aur `event-details.js` / `dashboard.js` test checkout UI.
- **Step 5c:** ZXing (`3.5.4`), local `html5-qrcode` (`2.3.8`), `Ticket` entity (`tickets` table), `TicketService` & `TicketController` (`EH-...` random tokens, on-demand PNG QR, single-use check-in), student QR preview/download (`student-dashboard.html`, `event-details.js`), aur Admin QR scanner + manual check-in (`admin-dashboard.html`, `dashboard.js`).
- **Step 5d:** `Notification` entity (`notifications` table), `NotificationService` & `NotificationController`, workflow triggers, aur teeno dashboards par **Notifications** panel + 30s polling (`dashboard.js`).
- **Step 5e:** `Faq` entity (`faqs` table + 8 starter FAQs), `FaqService` (keyword scoring + truthful `NO_MATCH` + optional Google AI Studio backend fallback), `FaqController`, aur har page par floating **FAQ Help** widget (`main.js`, `style.css`).
- **Step 5f:** Real MySQL analytics queries, `/api/admin/analytics`, Confirmed Registrations card, aur local `chart.umd.min.js` (`4.4.1`) Bar + Doughnut charts (`admin-dashboard.html`, `dashboard.js`).
- **Step 6:** Student signup mein `Roll No`, `Course`, `Batch` aur Club Organizer mein `6-digit Club ID` (`String`, taaki `045812` jaisa leading zero safe rahe) add kiye; `signup.html`/`auth.js` mein hidden fields disable + unverified email ka OTP link fix kiya, aur Organizer Participants + Admin Users tables + poore portal ka live test verify kiya.
