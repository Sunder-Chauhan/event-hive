# EventHive — Feature Scope and User Flows

## Core features

### Accounts and roles
- Student, Club Organizer and Admin roles.
- Signup, login and logout.
- Role-based dashboard and server-side access checks.
- Email OTP verification through a sandbox/test flow.

### Events
- Public list of approved upcoming events.
- Event detail page.
- Organizer can create, edit and delete their own events.
- Admin can approve or reject submitted events.
- Event capacity and registration deadline are checked by Java.
- Events may be free or paid.

### Student registration
- Student registers for an event.
- Prevent duplicate registration for the same student and event.
- Check event capacity and registration deadline.
- Student can see their registrations and cancel when allowed.

### Tickets and entry
- Generate a unique QR ticket after a registration is confirmed.
- Admin scans the QR ticket at the event entry.
- Backend validates the ticket and marks it checked in.
- A ticket can only be checked in once.

### Admin analytics
- Counts for users, events, registrations and pending approvals.
- Simple chart for registrations by event or events by category.
- Values come from MySQL, not hardcoded display numbers.

## Sandbox / enhancement features

- Razorpay Test Mode for paid events.
- Sandbox email OTP verification.
- In-app notifications with optional polling or a simple WebSocket flow.
- Knowledge-base FAQ chatbot using stored questions and answers.
- Optional AI Studio answer enhancement only after the FAQ version works and only if a backend-side key can be safely configured.

## Suggested student flow

1. Student opens EventHive and browses approved events.
2. Student signs up and verifies the test OTP.
3. Student logs in and opens an event.
4. For a free event, Java checks availability and confirms registration.
5. For a paid event, Java creates a Razorpay test order. The test checkout runs and Java verifies the returned payment signature/status.
6. Once confirmed, the registration is confirmed and a unique ticket is issued.
7. Student opens My Registrations and views their ticket/QR.
8. Admin scans it at the entrance; Java checks the ticket and records attendance.

## Suggested organizer flow

1. Organizer logs in.
2. Organizer creates an event with title, description, category, date, time, venue, capacity and registration deadline.
3. Event is marked Pending if approval is enabled.
4. Admin approves or rejects it.
5. Approved event appears in the student event list.
6. Organizer views the participant list and event registration count.

## Suggested admin flow

1. Admin logs in.
2. Admin views summary cards and charts.
3. Admin approves/rejects pending events.
4. Admin manages users/events as required.
5. Admin opens the QR scanner and scans a ticket.
6. System displays Valid, Already Checked In, Invalid or Wrong Event.

## Priority order

**Must work first:**
1. Database connection.
2. Signup/login/logout and role checking.
3. Event CRUD and approval.
4. Browse event details.
5. Student registration, duplicate prevention and cancellation.

**Add after core is stable:**
6. OTP sandbox.
7. Razorpay test mode for paid events.
8. QR ticket and check-in.
9. Notifications.
10. FAQ chatbot.
11. Analytics charts.

If time is short, reduce optional features rather than leaving core flows incomplete.
