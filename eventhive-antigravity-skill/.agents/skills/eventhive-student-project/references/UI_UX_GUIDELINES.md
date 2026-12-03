# EventHive — UI / UX Page Guide

This is the recommended page set. Match it to the actual existing project; do not create duplicate pages when an equivalent page already exists.

## Public pages

### 1. Home (`index.html` or existing equivalent)
- Header with EventHive name/logo, Home, Events, Login and Sign Up.
- Short natural headline such as **Find Events Happening on Campus**.
- Brief supporting sentence explaining that students can explore and register for college events.
- A small featured/upcoming events section backed by the backend when available.
- Simple footer with contact/about links.

### 2. Events (`events.html`)
- Page heading: **Upcoming Events**.
- Search field and simple category filter.
- Event cards show actual event title, date, venue, category and availability/status.
- Cards link to a detail page.
- Include loading, empty and error states.

### 3. Event details (`event-details.html`)
- Event title, date, time, venue, description, category and organiser.
- Show registration deadline and available seats if the database supports them.
- Clearly show whether the event is free or paid.
- Show the correct action: Register, Continue to Test Payment, Already Registered, Registration Closed or Event Full.

### 4. Login and signup
- Keep forms short and labelled.
- Ask only for details needed by the system.
- Use visible password show/hide only if simple and accessible.
- Explain OTP testing clearly in the sandbox flow.
- Never show a real password in the interface or logs.

## Student area

### Student dashboard
- Welcome message using the student's name.
- Small cards for upcoming registrations and total registrations.
- Links to Browse Events, My Registrations and Profile.

### My registrations / tickets
- List registered events and current registration/payment status.
- Show ticket details and QR code only when a ticket is issued.
- Allow cancellation only according to the event rules.
- Explain when a registration cannot be cancelled.

## Organizer area

### Organizer dashboard
- Summary cards: My Events, Registrations and Pending Approvals.
- Clear Create Event action.
- List only the organiser's own events.

### Create / edit event
- Use a normal HTML form with labels.
- Fields: title, description, category, date, time, venue, capacity, registration deadline, free/paid flag and fee where needed.
- Show validation next to the relevant field.
- Avoid large multi-step wizards.

### Participants
- Simple table with participant name, college ID/email and registration status.
- Do not reveal sensitive personal information unnecessarily.

## Admin area

### Admin dashboard
- Summary cards: Students, Organizers, Events, Pending Approvals and Registrations.
- Basic charts for registrations by event or events by category.
- Recent event submissions or recent registrations table.

### Manage events
- Pending list with Approve and Reject actions.
- Approved/rejected lists or clear filters.
- Confirm destructive actions.

### QR check-in
- Show a camera scanning area and a manual ticket-ID lookup fallback if useful.
- Show clear states: Valid ticket, Already checked in, Invalid ticket, Event mismatch.
- Do not mark attendance based only on client-side QR contents; ask the backend to validate it.

## General interaction rules

- Every button must do something real or be visibly disabled with an explanation.
- Use normal form submission or `fetch()` consistently with the existing application.
- Keep labels and errors simple and human-written.
- Make the layout usable on a phone and a laptop.
- Use semantic HTML (`header`, `nav`, `main`, `section`, `form`, `footer`) where appropriate.
- Keep the same header, button styles, form styles and page width across pages.
