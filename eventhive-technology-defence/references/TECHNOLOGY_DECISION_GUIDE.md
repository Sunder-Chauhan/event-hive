# Technology Decision Guide — EventHive

Use this as a general study guide, then verify the actual repository. It is not proof that every listed technology is installed.

## Frontend

### HTML + CSS + JavaScript
- **Why it can fit:** The project has forms, tables, cards, dashboards and simple browser interactions. The student can explain the page structure, styling and events directly.
- **Alternatives:** React, Angular, Vue, Thymeleaf templates.
- **Why not a large frontend framework:** It adds component concepts, build tooling and state management that may not be necessary for a small college portal.
- **When an alternative makes sense:** A very interactive interface with reusable components, complex client-side state or a larger frontend team.
- **Limitation:** Plain JavaScript can become repetitive if pages grow. Shared components and careful file organisation help.

### Bootstrap versus custom CSS
- **Bootstrap:** Ready-made responsive layout, forms, buttons and grid; quick to build and consistent.
- **Custom CSS:** More control and no dependency on Bootstrap, but more styling work.
- **Defence:** Choose based on what the project actually uses. Do not claim custom CSS if the pages load Bootstrap.

## Backend

### Java Spring Boot
- **Why it can fit:** It provides a straightforward way to create Java web applications and REST endpoints, with dependency management and integrations for databases and validation.
- **Alternatives:** Java Servlets/JSP, Jakarta EE, Node.js/Express, PHP/Laravel.
- **Why not plain Servlets:** Servlets are valid and can teach HTTP handling, but require more manual setup and configuration for common web-app tasks.
- **Why not Node/PHP:** They are valid alternatives, but the project requirement is Java and Nandi needs to demonstrate Java programming.
- **Limitation:** Spring Boot has conventions and annotations that the student must understand; it is not “automatic magic.”

### Monolith versus microservices
- **Monolith:** One Spring Boot application contains the main modules. It is simpler to run, debug and demonstrate locally.
- **Microservices:** Separate deployable services with network communication, independent scaling and operational overhead.
- **Defence:** A college project with a small team and limited scope does not need the deployment and communication complexity of microservices.
- **When microservices make sense:** Independent teams, independently scaled modules, separate release cycles or clear operational reasons.

### Controller, service and repository
- **Controller:** Receives HTTP request and returns a response.
- **Service:** Holds application rules, for example checking whether a student already registered.
- **Repository:** Reads/writes database records.
- **Alternative:** Put logic directly in controllers for a tiny demonstration. This becomes harder to maintain as rules grow.
- **Defence:** A small number of clearly named classes creates separation without an enterprise architecture. Do not create extra layers without a purpose.

## Database

### MySQL
- **Why it can fit:** Relational data such as users, events, payments and registrations have clear relationships and constraints. MySQL is widely taught and works well for local college demonstrations.
- **Alternatives:** PostgreSQL, MariaDB, SQLite, MongoDB.
- **PostgreSQL:** Strong relational alternative with advanced SQL features; a good choice if already familiar or required.
- **SQLite:** Very easy local setup, but not the same client-server model as MySQL and less representative of a shared multi-user deployment.
- **MongoDB:** Document database; useful for flexible document-shaped data, but relational registrations and foreign-key-style integrity make MySQL a natural fit here.
- **Limitation:** A database choice alone does not guarantee good design. Keys, constraints, indexes and safe queries still matter.

### Spring Data JPA/Hibernate versus JDBC
- **JPA/Hibernate:** Maps Java entity objects to relational tables and reduces repetitive CRUD SQL.
- **JDBC:** Direct SQL control; useful for learning SQL and complex/custom queries, but requires more connection, mapping and resource-handling code.
- **Defence:** JPA suits ordinary create/read/update/delete operations. JDBC or native SQL may be better for a specialised report or query.
- **Limitation:** JPA can hide SQL behaviour; students should understand entities, relationships, generated queries and transaction boundaries.

### Constraints versus frontend checks
- Frontend validation improves user experience but can be bypassed.
- Backend validation protects business rules.
- Database constraints provide a final integrity safeguard, such as unique `(student_id, event_id)` registration.
- A duplicate check in Java alone can still race if two requests arrive together; a unique database constraint is stronger protection.

## Authentication and security

### Password hashing
- Store a password hash, never the original password.
- Alternatives include BCrypt and Argon2 through suitable libraries.
- Do not describe plain SHA-256 as a password-hashing substitute; password hashing needs a slow, salted password-hashing algorithm.
- Verify what the actual code uses before describing it.

### Session versus token authentication
- **Session:** Server keeps session state and the browser sends a session cookie. Often simple for a same-origin web application.
- **Token (e.g. JWT):** A signed token is sent with requests. Useful for separate clients/services but introduces token storage, expiry and revocation considerations.
- **Defence:** Choose the simplest method that fits the app's frontend/backend deployment. Do not introduce JWT only because it sounds modern.

## External and browser libraries

### Chart.js versus handwritten charts
- Chart.js offers ready-made charts and handles scales, labels and resizing.
- Handwritten Canvas/SVG gives control but requires more drawing and interaction code.
- For a small analytics dashboard, Chart.js is a practical choice.

### ZXing versus generating QR by hand
- ZXing is a mature library that handles QR encoding/decoding details.
- Writing QR encoding manually is unnecessary and error-prone.
- The application still needs to decide what safe ticket reference to encode and validate it on the backend.

### HTML5-QRCode versus custom camera scanner
- A scanner library handles camera selection and QR decoding across supported browsers.
- A custom scanner would require more browser camera and image-processing work.
- Browser permissions, supported devices and HTTPS constraints still apply.

### Razorpay Test Mode
- Test Mode lets the team demonstrate checkout without collecting real money.
- Alternatives: mock payment state, offline payment record, another gateway's sandbox.
- **Trade-off:** Test Mode is more realistic than a fake success button but does not prove live payments or settlement.
- Backend must verify the payment/order signature or use the provider's verified server-side mechanism; do not trust only a browser redirect.

### Email OTP versus simulated OTP
- Real email OTP uses a mail delivery service and a backend-generated code with expiry and one-time use.
- Simulated OTP is a controlled demonstration and does not send a real email.
- Explain honestly which exists. A fixed OTP should be visibly marked demo-only and must not be described as production verification.

### Polling versus WebSockets
- **Polling:** Browser periodically asks the server for new notifications. Easier to understand and sufficient for low-frequency updates, but causes repeated requests and updates are not instantaneous.
- **WebSockets:** Persistent two-way connection supports low-latency updates, but requires connection management and more explanation.
- **Defence:** Start with polling for a small college project unless genuine instant delivery is a requirement.

### FAQ chatbot versus AI API
- **FAQ matching:** Looks up stored questions/keywords and returns prepared answers. Predictable, free to run locally, and easy to explain.
- **AI API:** Can answer a wider range of questions but needs API access, key security, network availability, rate/cost controls and safeguards against incorrect answers.
- **Defence:** A small set of official event FAQs is well served by deterministic matching. Use an AI API only if open-ended conversation is a real requirement and the student can explain its limits.
