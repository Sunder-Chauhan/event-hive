-- EventHive database schema and sample seed data (MySQL)

CREATE DATABASE IF NOT EXISTS eventhive_db;
USE eventhive_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(255),
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(255),
    roll_no VARCHAR(50),
    course VARCHAR(100),
    batch VARCHAR(50),
    club_id VARCHAR(10),
    verified BIT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_name VARCHAR(255),
    description VARCHAR(1000),
    category VARCHAR(255),
    venue VARCHAR(255),
    start_date_time DATETIME(6),
    end_date_time DATETIME(6),
    registration_deadline DATETIME(6),
    capacity INT,
    paid BIT(1) NOT NULL DEFAULT 0,
    fee DECIMAL(10, 2) DEFAULT 0.00,
    approval_status VARCHAR(255) DEFAULT 'PENDING',
    organizer_name VARCHAR(255),
    organizer_id BIGINT,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_events_organizer FOREIGN KEY (organizer_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS registrations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    registration_date DATETIME(6),
    status VARCHAR(255) NOT NULL DEFAULT 'CONFIRMED',
    PRIMARY KEY (id),
    CONSTRAINT uk_student_event UNIQUE (student_id, event_id),
    CONSTRAINT fk_registrations_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT fk_registrations_event FOREIGN KEY (event_id) REFERENCES events(id)
);

CREATE TABLE IF NOT EXISTS otp_verifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    verified_at DATETIME(6),
    attempt_count INT NOT NULL DEFAULT 0,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_otp_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    registration_id BIGINT NOT NULL,
    provider_order_id VARCHAR(255) NOT NULL UNIQUE,
    provider_payment_id VARCHAR(255),
    amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(255) NOT NULL DEFAULT 'CREATED',
    payment_mode VARCHAR(50) NOT NULL,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_payments_registration FOREIGN KEY (registration_id) REFERENCES registrations(id)
);

CREATE TABLE IF NOT EXISTS tickets (
    id BIGINT NOT NULL AUTO_INCREMENT,
    registration_id BIGINT NOT NULL UNIQUE,
    ticket_code VARCHAR(255) NOT NULL UNIQUE,
    status VARCHAR(255) NOT NULL DEFAULT 'ISSUED',
    checked_in_at DATETIME(6),
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_tickets_registration FOREIGN KEY (registration_id) REFERENCES registrations(id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_read BIT(1) NOT NULL DEFAULT 0,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS faqs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    question VARCHAR(500) NOT NULL,
    answer VARCHAR(1000) NOT NULL,
    keywords VARCHAR(500),
    category VARCHAR(100),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS gallery_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    uploaded_by_id BIGINT,
    uploader_name VARCHAR(255),
    media_type VARCHAR(20) NOT NULL,
    caption VARCHAR(500),
    file_name VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255),
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT,
    created_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_gallery_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT fk_gallery_user FOREIGN KEY (uploaded_by_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS hero_slides (
    id BIGINT NOT NULL AUTO_INCREMENT,
    slot_number INT NOT NULL UNIQUE,
    title VARCHAR(150),
    subtitle VARCHAR(400),
    file_name VARCHAR(255),
    original_file_name VARCHAR(255),
    content_type VARCHAR(100),
    updated_at DATETIME(6),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS contact_messages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    subject VARCHAR(180) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'NEW',
    created_at DATETIME(6),
    PRIMARY KEY (id)
);

-- Sample campus events for local testing (Upcoming, Ongoing, and Completed)
INSERT INTO events (
    event_name, description, category, venue,
    start_date_time, end_date_time, registration_deadline,
    capacity, paid, fee, approval_status, organizer_name, created_at
)
SELECT * FROM (
    SELECT 'Hackathon 2K26', 'A multi-day student coding and problem-solving event on campus.', 'Technology', 'Computer Science Block - Lab 1', '2026-12-02 09:00:00', '2026-12-05 18:00:00', '2026-12-01 23:59:00', 120, 0, 0.00, 'APPROVED', 'Coding Club', NOW()
    UNION ALL
    SELECT 'Christmas Celebration', 'Music, decorations, and student activities to mark the end of the term.', 'Festival', 'Main Auditorium', '2026-12-23 15:00:00', '2026-12-23 20:00:00', '2026-12-21 18:00:00', 250, 0, 0.00, 'APPROVED', 'Cultural Committee', NOW()
    UNION ALL
    SELECT 'Farewell', 'A gathering to celebrate graduating students and campus friendships.', 'Celebration', 'College Seminar Hall', '2027-01-15 16:00:00', '2027-01-15 21:00:00', '2027-01-12 18:00:00', 200, 1, 150.00, 'APPROVED', 'Student Council', NOW()
    UNION ALL
    SELECT 'Deepotsav', 'An evening cultural event with traditional lamps and student performances.', 'Cultural', 'Central Courtyard', '2026-11-08 17:30:00', '2026-11-08 21:00:00', '2026-11-07 18:00:00', 300, 0, 0.00, 'APPROVED', 'Cultural Committee', NOW()
    UNION ALL
    SELECT 'Teachers'' Day', 'A student-led program dedicated to thanking faculty and mentors.', 'Celebration', 'Main Auditorium', '2026-09-05 10:00:00', '2026-09-05 13:00:00', '2026-09-04 17:00:00', 250, 0, 0.00, 'APPROVED', 'Student Council', NOW()
    UNION ALL
    SELECT 'Janmashtami', 'Traditional cultural performances and music organized by students.', 'Cultural', 'Open Air Stage', '2026-09-04 11:00:00', '2026-09-04 15:00:00', '2026-09-03 17:00:00', 300, 0, 0.00, 'APPROVED', 'Cultural Committee', NOW()
) AS seed_data
WHERE NOT EXISTS (SELECT 1 FROM events LIMIT 1);

-- Starter EventHive FAQs for keyword-matched help chatbot
INSERT INTO faqs (question, answer, keywords, category)
SELECT * FROM (
    SELECT 'How do I verify my EventHive account or OTP?', 'After signing up as a Student or Club Organizer, EventHive generates a 6-digit OTP valid for 10 minutes (up to 5 attempts). When test SMTP mail is configured, it is sent by email; otherwise, use the code displayed in Simulated Local OTP Mode on verify-otp.html.', 'otp, verify, verification, code, email, signup, login, resend', 'Accounts & OTP'
    UNION ALL
    SELECT 'How do I register for a campus event?', 'Log in with a verified Student account, open Events, select an approved open event, and click Register for Event (for free events) or Proceed to Test Payment (for paid events). Seats and registration deadlines are checked automatically by Java.', 'register, registration, join, apply, seat, seats, deadline, book', 'Registrations'
    UNION ALL
    SELECT 'How do paid event payments work in EventHive?', 'Paid events use Razorpay Test Mode when test keys (rzp_test_...) are configured, or a clearly labelled Simulated Local Test Payment panel when unset. Your registration stays PENDING_PAYMENT until the Java backend verifies the payment signature.', 'pay, paid, payment, razorpay, fee, fees, rupee, money, test, checkout', 'Payments'
    UNION ALL
    SELECT 'Where can I find or download my QR ticket?', 'Once your registration status is CONFIRMED, open Student Dashboard (My Registrations) or the Event Details page and click View QR to display or download your PNG QR ticket.', 'qr, ticket, pass, download, png, barcode, entry', 'QR Tickets'
    UNION ALL
    SELECT 'How does event gate QR check-in work?', 'At the event entrance, an Admin opens the Admin Dashboard QR Ticket Check-In section, scans the student''s QR code using the camera/image scanner or enters the EH-... ticket code manually, and marks the ticket CHECKED_IN once.', 'scan, scanner, checkin, check, entrance, gate, admin, attendance', 'Check-In'
    UNION ALL
    SELECT 'Can I cancel my registration and what happens to my seat?', 'Students can cancel CONFIRMED or PENDING_PAYMENT registrations from Student Dashboard or Event Details before the event starts, unless their ticket has already been checked in. Freeing a seat makes it available again; test payments are not automatically refunded.', 'cancel, cancellation, refund, withdraw, leave, delete', 'Registrations'
    UNION ALL
    SELECT 'How do Club Organizers create and publish events?', 'Log in as a Club Organizer, fill in the Create New Event form on the Organizer Dashboard, and submit. New or edited organizer events wait in PENDING status until an Admin approves them.', 'organizer, club, create, submit, pending, approve, approval, reject, manage, host', 'Organizers'
    UNION ALL
    SELECT 'How do notifications work in EventHive?', 'EventHive stores in-app alerts in MySQL for registrations, test payment confirmations, QR check-ins, and event approvals. Dashboards refresh alerts automatically every 30 seconds (no external SMS or email push).', 'notification, notifications, alert, alerts, unread, bell, sms, push', 'Notifications'
) AS seed_faqs
WHERE NOT EXISTS (SELECT 1 FROM faqs LIMIT 1);
