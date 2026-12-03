# EventHive Feature Decisions and Alternatives

Verify the implemented code before using these explanations.

## 1. Signup and login

**Decision topics:** How are users stored? How are passwords protected? How is a role identified? How is login state maintained?

**Alternatives:** Server session, JWT/token, third-party login provider. For a simple same-site college portal, sessions can be easier to explain and operate. Tokens can suit separate clients but need careful expiry and storage.

**Examiner trap:** Hiding an Admin button is not access control. The backend must check the user's role for every protected action.

## 2. OTP verification

**Decision topics:** Who generates the OTP? Where is it stored? How long is it valid? Is it one-time? How are retries limited?

**Alternatives:** Real email OTP, SMS provider, authenticator app, demo-only fixed OTP, magic link.

**Examiner trap:** A fixed OTP shown in the application is not proof of email delivery. A real OTP should be generated on the backend, expire, be checked once, and not be exposed in logs or frontend source.

## 3. Event CRUD and approval

**Decision topics:** Why separate event data from registrations? Why use a status such as PENDING/APPROVED/REJECTED? Who can approve?

**Alternatives:** Any organizer publishes immediately, admin approval workflow, faculty approval. The right choice depends on the college process.

**Examiner trap:** A frontend status label is not enough; the backend must prevent registration for events that are not open/approved.

## 4. Registration and seat limit

**Decision topics:** Validate student identity, event status, registration window, seat count and duplicate registration. Save the registration.

**Alternatives:** Check duplicate only in Java, add a database unique constraint, or use a transaction/locking strategy for capacity changes.

**Examiner trap:** If two users attempt the final seat simultaneously, a simple “count then insert” may overbook. Explain the current limitation honestly. Stronger protection uses a transaction and an atomic database update/locking, plus a unique constraint for duplicates.

## 5. Razorpay Test Mode

**Decision topics:** Create an order on the server, open checkout, receive result, verify signature/server-side status, update payment and registration state.

**Alternatives:** Mock payment, offline payment confirmation by admin, another provider's sandbox.

**Examiner trap:** A browser success callback or redirect alone is not payment verification. Explain what the backend verifies in the actual implementation. Test Mode does not move real money.

## 6. QR ticket

**Decision topics:** Generate an unpredictable ticket reference/token after the required registration/payment state is confirmed. Store the ticket status. Encode only the reference/token in the QR.

**Alternatives:** Printable ticket number, barcode, manual attendee list, signed QR payload.

**Examiner trap:** QR is not security by itself. The backend must look up and validate the ticket, event, registration and used status. Do not put password, phone or other unnecessary personal information in the QR.

## 7. QR scanner and check-in

**Decision topics:** Browser scanner decodes QR and sends the token to the backend. Backend decides valid/invalid/already-used and records attendance.

**Alternatives:** Manual search by ticket number, barcode scanner, native mobile scanner.

**Examiner trap:** Client-side “valid” text can be forged. Validation and marking as used must happen on the server. Duplicate scans should not create multiple attendances.

## 8. Notifications

**Decision topics:** What triggers a notification? Where is it stored? How does the user receive it?

**Alternatives:** In-app notification stored in MySQL, periodic polling, WebSocket, email, SMS.

**Examiner trap:** If the browser checks every 10 seconds, that is periodic polling, not instantaneous push. Describe it accurately.

## 9. FAQ chatbot

**Decision topics:** Where do answers come from? How does matching work? What happens if no match is found?

**Alternatives:** Static FAQ page, keyword matching, rule-based decision tree, AI API.

**Examiner trap:** A FAQ matcher is not a generative AI chatbot. It is acceptable to use it if the app labels it honestly and gives a fallback such as “Please contact the organizer.”

## 10. Analytics

**Decision topics:** What SQL counts are used? How are chart labels and values formed? Are cancelled/failed records excluded?

**Alternatives:** SQL aggregate queries, calculate in Java, export and analyse in spreadsheet, chart library or custom SVG/Canvas.

**Examiner trap:** Chart.js displays data; it does not calculate the truth of the data. Explain the SQL/backend source and which statuses are included.
