# EventHive Test and Demo Checklist

Only mark a test complete after it has actually been run on the current project.

## Account and roles

- [ ] Create an account with valid details.
- [ ] Try signing up with an email that already exists.
- [ ] Try logging in with a wrong password.
- [ ] Log in as Student and confirm student-only pages/actions.
- [ ] Log in as Organizer and confirm organizer permissions.
- [ ] Log in as Admin and confirm admin permissions.
- [ ] Try accessing a protected action without login.
- [ ] Log out and confirm protected pages are no longer accessible.

## OTP (only if implemented)

- [ ] Request an OTP.
- [ ] Enter the correct OTP.
- [ ] Enter an incorrect OTP.
- [ ] Enter an expired OTP.
- [ ] Confirm successful OTP cannot be reused.
- [ ] Clearly identify whether delivery is test email/SMS or simulated.

## Event management

- [ ] Organizer creates an event with valid details.
- [ ] Submit an event with missing required fields.
- [ ] Organizer edits their own event.
- [ ] Organizer cannot edit another organizer's event.
- [ ] Admin approves an event.
- [ ] Admin rejects an event.
- [ ] Student sees only the event statuses intended for student browsing.

## Registration

- [ ] Student registers for an open event.
- [ ] Student attempts duplicate registration.
- [ ] Student attempts registration after deadline.
- [ ] Student attempts registration when event is full.
- [ ] Student views their own registrations.
- [ ] Student cancels a registration, if cancellation is allowed.
- [ ] Check the rows in MySQL after each operation.

## Payment test mode (only if implemented)

- [ ] Use only provider test keys and test payment methods.
- [ ] Complete a successful test payment.
- [ ] Simulate a failed/cancelled payment.
- [ ] Confirm backend verifies the payment result.
- [ ] Confirm secret key is not present in frontend files or browser network payloads.
- [ ] Confirm paid status and ticket issue only after verification.

## QR check-in (only if implemented)

- [ ] Generate a ticket for a confirmed registration.
- [ ] Scan a valid ticket.
- [ ] Scan the same ticket again.
- [ ] Scan an invalid ticket value.
- [ ] Confirm check-in status/timestamp in MySQL.

## Notifications, chatbot and analytics

- [ ] Trigger an event/registration notification and confirm the intended user sees it.
- [ ] Explain whether delivery uses polling or WebSocket.
- [ ] Ask the FAQ chatbot a known question.
- [ ] Ask an unknown question and check the fallback response.
- [ ] Confirm chatbot answers come from the declared FAQ source or actual AI service.
- [ ] Compare a dashboard metric with a direct SQL count.
- [ ] Confirm chart numbers are live database results, not unlabelled hard-coded demo values.

## Viva demonstration order

1. Explain the problem and user roles.
2. Show signup/login.
3. Show the student browsing events and registering.
4. Show organizer event management.
5. Show admin approval and dashboard.
6. Demonstrate any completed optional integration.
7. Show the relevant MySQL rows.
8. Open one Java controller/entity/repository and explain the flow.

Keep a local backup and seeded demo data ready. Do not depend on internet-based test services unless the connection has been checked before the presentation.
