# EventHive — Testing and Viva Preparation

## Minimum manual test plan

### Signup and login
- Register a new student.
- Try an already-used email.
- Verify the test OTP before expiry.
- Try an invalid or expired OTP.
- Log in with correct and incorrect credentials.
- Confirm each role reaches the correct dashboard.
- Confirm a student cannot open admin/organizer functions by changing a URL.

### Events
- Create an event as an organizer.
- Confirm it appears as Pending when approval is required.
- Approve and reject events as admin.
- Confirm only approved events appear in the student catalogue.
- Edit and delete an event as its owner/admin.
- Try invalid dates, zero capacity and missing fields.

### Registrations
- Register for a free event.
- Try to register twice for the same event.
- Try after capacity is full.
- Try after the registration deadline.
- Cancel a registration and verify the database status.

### Payment sandbox
- Complete a test payment.
- Try a failed/cancelled test payment.
- Confirm that only backend-verified success confirms a paid registration.
- Confirm the interface identifies the payment as a test.

### QR and attendance
- Open the issued QR ticket.
- Scan a valid ticket.
- Scan it a second time.
- Scan an invalid token.
- Confirm that MySQL records the check-in once.

### Notifications, FAQ and charts
- Trigger a registration notification.
- Mark a notification as read.
- Ask a known FAQ question and an unknown question.
- Confirm unknown answers do not get invented.
- Compare dashboard totals with the actual database rows.

## Viva topics Nandi should understand

1. What is frontend and backend?
2. What is Spring Boot and why is it used?
3. What is a REST API?
4. What happens when JavaScript calls an API?
5. What is an entity in JPA?
6. What is a repository?
7. What are primary keys and foreign keys?
8. What is CRUD?
9. How are users and roles stored?
10. Why are passwords hashed?
11. How does the event registration relationship work?
12. How is duplicate registration prevented?
13. What is an OTP and how does expiry work?
14. What is a payment sandbox and how is test payment verified?
15. What information is stored in a QR ticket?
16. How does the scanner confirm attendance?
17. How are dashboard chart values calculated?
18. What is the difference between a stored FAQ answer and an AI-generated answer?

## Demonstration order

1. Open the public homepage and browse events.
2. Sign up/log in as a student.
3. Register for a free event and show My Registrations.
4. Demonstrate a paid event using Razorpay Test Mode, if configured.
5. Open the QR ticket and scan it from the admin account.
6. Show the duplicate scan result.
7. Log in as organizer and create/edit an event.
8. Log in as admin and approve/reject an event.
9. Show notifications, FAQ and the analytics dashboard.
10. Open MySQL Workbench/phpMyAdmin and show the related records.

## Viva rule

Do not add code that Nandi cannot explain. For every new feature, give her a short explanation of the Java class, the library method being used, the database table involved and the browser-to-backend flow. The student should follow the college's rules for disclosing AI assistance.
