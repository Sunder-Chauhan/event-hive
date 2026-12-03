# EventHive Feature Logic Walkthroughs

Use these as teaching guides, not as claims that the repository already implements the features. Inspect the actual code and adapt names, routes and tables.

## 1. Signup and login

### Signup logic
1. Student fills the signup form.
2. Browser sends name, email and password to the backend.
3. Backend checks required fields and basic formats.
4. Backend checks whether the email is already registered.
5. Backend hashes the password before saving it.
6. User record is saved with an allowed role. A public signup form must not let users choose `admin`.
7. Page shows success or a useful error.

### Login logic
1. User submits email and password.
2. Backend finds the user by email.
3. Password hash is checked using the password library.
4. If valid, the app creates the session/token mechanism actually used by this project.
5. The user is sent to the correct dashboard based on the role stored in the database.

### Understand
- Why email should be unique.
- Why password hashing is different from encryption.
- Why the role must come from trusted database data, not a value typed into the browser.
- How logout removes or invalidates the login state.

## 2. OTP verification

1. User requests verification.
2. Backend generates a short-lived random OTP.
3. OTP is delivered through a real test email/SMS provider, or shown through an explicitly labelled local demo mechanism.
4. Backend stores the OTP safely with an expiry time and user reference.
5. User submits the OTP.
6. Backend checks that it belongs to the user, has not expired and matches.
7. On success, the user is marked verified and the OTP is invalidated.

Viva point: An OTP shown on screen or fixed in code is a simulation, not email/SMS verification. State which method the project actually uses.

## 3. Event management and approval

1. Organizer fills in event title, description, date, venue, category and capacity.
2. Backend validates required fields and sensible date/capacity values.
3. Backend saves the event with the initial status used by the project, commonly `PENDING`.
4. Admin sees pending events.
5. Admin approves or rejects an event.
6. Backend changes the event status and records the decision if the project supports it.
7. Students see only events that are available for registration.

Important checks: only the event's owner can edit their event; only an authorized admin can approve/reject; users must not change an event's owner or approval status by altering a browser request.

## 4. Student event registration

1. Student opens an event and clicks Register.
2. Backend confirms the student is logged in.
3. Backend checks the event exists and is approved/open.
4. Backend checks the registration deadline and seat capacity.
5. Backend checks whether this student is already registered.
6. If all checks pass, the registration is saved.
7. The page shows confirmation and updates the student's registration list.

The database should enforce duplicate prevention too, ideally with a unique constraint on `(student_id, event_id)`. Application checks improve the message; the database constraint protects against simultaneous duplicate requests.

For limited seats, ensure capacity cannot be exceeded when two users register at almost the same time. Use a transaction/appropriate locking or a safe conditional update if the implementation supports it. Keep the design no more complex than necessary, but do not claim capacity protection if only a frontend counter exists.

## 5. Razorpay test payment

1. Student chooses a paid event.
2. Java backend creates a Razorpay order using secret credentials kept on the server.
3. Frontend opens Razorpay Checkout using the order information and public key.
4. Razorpay returns payment details to the frontend.
5. Frontend sends the payment/order details to Java.
6. Java verifies the signature using the server secret or otherwise verifies payment status through the trusted provider API.
7. Only after successful server-side verification does the backend mark the payment as successful and confirm the registration/ticket.
8. Failed or cancelled payment remains unpaid/pending and does not create a valid entry ticket.

Use Test Mode keys and test payment methods. Do not use real customer payment details or claim a real payment was taken. Never place the secret key in HTML or JavaScript.

## 6. Notifications

Database-backed version:
1. An event or registration action happens.
2. Backend creates a notification row for the intended user.
3. Student dashboard requests unread notifications at page load or on a short polling interval.
4. User opens/marks a notification as read.
5. Backend updates its read status.

WebSocket version, only if actually implemented: explain the connection, event broadcast and client listener. Do not call periodic polling “real-time push”. A polling demo is an automatic refresh, not a WebSocket push system.

## 7. FAQ help chatbot

1. Admin/developer adds approved FAQ question-and-answer entries.
2. Student types a question.
3. Frontend sends the text to a Java endpoint.
4. Java normalizes text (for example, lowercase and trim) and searches for matching FAQ keywords/questions using the method implemented.
5. If a good match exists, return the stored answer.
6. Otherwise show a fallback such as “I couldn't find that in the event help information. Please contact the organizer.”

This is a rule/FAQ-based chatbot. It is not an AI chatbot unless an actual model/API generates or retrieves answers. If an AI Studio API is later used, explain the prompt, request, response and API-key handling separately.

## 8. QR ticket and check-in

1. A ticket is created only after the registration is confirmed (and paid where payment is required).
2. Backend creates a unique, hard-to-guess ticket reference/token.
3. QR library turns that value into a QR image. Do not put passwords, payment secrets or unnecessary personal data in the QR code.
4. At the entrance, admin opens the scanner page and scans the QR.
5. Scanner sends the ticket reference to the Java backend.
6. Backend checks that the ticket exists, belongs to the correct event, is valid and has not already been used.
7. Backend marks it checked-in with a timestamp.
8. A second scan is rejected as already checked in.

The scanner itself does not decide whether a ticket is valid. Java/database validation is authoritative. Frontend-only QR validation is not sufficient.

## 9. Analytics dashboard

Examples of simple metrics:
- total users;
- total active/upcoming events;
- total registrations;
- registrations grouped by event;
- registrations grouped by category;
- attendance count, if check-in is implemented.

Logic:
1. Dashboard loads.
2. Java controller asks a repository/query for the aggregate values.
3. MySQL performs `COUNT`, `GROUP BY` or other simple aggregate queries.
4. Java returns the result.
5. Chart.js displays those values.

Explain where the chart labels and values come from. If sample/demo numbers are hard-coded, label them as demo data.
