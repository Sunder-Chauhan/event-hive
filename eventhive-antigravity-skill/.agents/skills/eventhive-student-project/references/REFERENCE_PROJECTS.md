# EventHive — Reference Projects and Research Notes

These references are for learning page patterns, feature flows and documentation style. They are not instructions to copy source code, change EventHive's technology stack or assume that every advertised feature works.

## GitHub student-project references inspected

### 1. CampusConnect
https://github.com/anshul-jain99/CampusConnect

The README describes a PHP/MySQL college portal with student, organizer and admin areas. It documents an event catalogue, category filters, event details, registration, cancellation, organizer rosters, event approval, role management and admin analytics. Its folder plan separates `student/`, `organizer/`, `admin/`, `includes/`, `css/`, `js/` and `database/`.

**Useful lesson:** separate pages and actions by user role; use a familiar college portal layout; show event cards, tables, registration passes and simple dashboard summaries.

### 2. Event Management System — Neha
https://github.com/neha2505-lab/Event_Management_System

The README describes a beginner-friendly PHP/MySQL course project with a public event homepage, participant signup/login, admin management of events, venues, teams and results, a seven-table relational schema, ER diagram, SQL queries and a viva-oriented explanation of database relationships.

**Useful lesson:** include database scripts, seed data, ER diagram, clear CRUD pages and a practical setup guide. The project deliberately avoids payment, QR, notifications and AI to stay within its academic scope.

### 3. College Event & Symposium Management
https://github.com/betcycatherinec/college-event-symposium-management

The README describes a Java/Spring Boot/MySQL application with HTML/CSS/JavaScript, Maven, JPA repositories, CRUD endpoints, database scripts, seed data, a Postman collection and an ER diagram. It also lists additional features such as teams, attendance, certificates and reports.

**Useful lesson:** this is the closest stack reference for EventHive. Use its documentation ideas (schema, seed data, API examples and Postman tests), but keep EventHive's code and scope simpler.

### 4. Earlier CEMS reference — Aakarsh15
https://github.com/aakarsh15/college-event-management-system

The README documents a Node.js/Express/EJS/MySQL implementation with multiple user categories, event approval, notifications, participant management and OTP email verification.

**Useful lesson:** role-specific workflows and event approval are relevant. Do not copy its Node.js backend into EventHive.

### 5. Earlier CEMS reference — BhavanaG7
https://github.com/BhavanaG7/College-Event-Management-System

The README describes a PHP/MySQL college event platform with student profiles, event listings, registration and organizer registration management.

**Useful lesson:** keep the basic student journey simple.

### 6. Earlier CEMS reference — Shweta Pai
https://github.com/paishweta/CEMS-College-Event-Management-System-

The README documents event-head and student workflows including event creation, participation requests, participant/team lists and OTP-based password recovery. Current web repository files are PHP/HTML/CSS/JavaScript; its README also mentions an older Java Swing/PostgreSQL implementation.

**Useful lesson:** participation requests and team limits can be optional EventHive enhancements, not mandatory core features.

## Uploaded academic reference

The user supplied a 13-page paper titled **College Event Management System**, published in the *International Journal of Engineering Science and Advanced Technology*, Vol. 25, Issue 05, May 2025. It describes Java, Spring Boot, Spring Security, Hibernate/JPA, HTML/CSS/JavaScript and MySQL/PostgreSQL. Its proposed modules include User Management, Event Management, Event Approval, Registration and Notification/Communication. Its output screenshots show landing, login, registration, club dashboard, student dashboard, event list and event details.

**Useful lesson:** use these modules and screenshots as academic design inspiration. The paper is a proposed academic system; do not treat every described capability as an independently verified implementation.

## How to use these references

- Learn from the workflow and page structure.
- Recreate the useful ideas in EventHive's Java stack.
- Do not copy complete source files or branded assets.
- Do not copy demo credentials or exposed secrets.
- Keep the final code understandable to Nandi and aligned with her college rules.
