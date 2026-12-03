# EventHive — Libraries and Integrations

Use a library for specialist work rather than hand-writing complex algorithms. Before adding a dependency, check whether it is already in `pom.xml` or the frontend assets.

| Requirement | Recommended option | Use |
|---|---|---|
| Backend | Spring Boot | Existing Java application |
| HTTP endpoints | Spring Web | Controllers and REST endpoints |
| Database | Spring Data JPA + Hibernate | Basic repository operations |
| MySQL | MySQL Connector/J | Database connection |
| Validation | Spring Boot Validation | Validate form/API input |
| Password hashing | Spring Security BCrypt password encoder or existing compatible password encoder | Hash and verify passwords |
| Email OTP | Spring Boot JavaMailSender | Send test email through a sandbox SMTP provider |
| Payment | Razorpay Java SDK | Create and verify test payments on the backend |
| QR generation | ZXing | Create QR image from ticket token |
| QR scanning | `html5-qrcode` JavaScript library | Read QR from the admin device camera |
| Charts | Chart.js | Simple dashboard graphs |
| Notifications | Database + simple polling first; Spring WebSocket if truly needed | Display recent in-app alerts |
| FAQ chatbot | Simple Java FAQ matching against `faqs` table | Answer stored EventHive questions |
| Optional AI assistance | Google AI Studio API from Java backend only | Optional fallback after FAQ flow works |

## Rules

- Do not add a new library just because it is mentioned here. Confirm it fits the current setup and its version is compatible.
- Keep JavaScript dependencies limited. Use CDN only when acceptable for the demo environment; otherwise document and bundle the library locally.
- Do not store API keys in HTML or JavaScript.
- Do not make an external service mandatory for the basic app to start. Use a clearly marked demo/sandbox configuration where suitable.
- If a third-party service cannot be configured, provide a truthful, clearly labelled local demo flow rather than pretending that a real integration happened.

## Keep optional work optional

The basic app must still run if Razorpay, email or AI credentials are not configured. Disable those particular sandbox actions with a clear message; do not crash the application.
