# Integration Truth Labels

Use accurate wording in the UI, report, README, presentation and viva.

## Status vocabulary

- **Implemented:** the feature works through the actual application code.
- **Sandbox/Test mode:** the application calls a provider's official test environment, with test credentials and test transactions/messages.
- **Simulated:** the project imitates a workflow locally without contacting the real provider.
- **Demo data:** example records or values inserted for presentation, not actual user activity.
- **Planned:** not implemented yet.

## Examples

| Feature | Accurate description | Avoid saying |
|---|---|---|
| Fixed OTP shown on local page | Simulated OTP verification | Real email OTP verification |
| Test SMTP account sends OTP | Email OTP tested with a development mail account | Production email service |
| Razorpay Test Mode | Test payment integration | Real payments accepted |
| Notification stored and refreshed by periodic requests | Database notifications with polling | WebSocket real-time push |
| WebSocket message delivered to connected browser | WebSocket-based live notification | Production notification infrastructure |
| Keyword match over stored FAQs | FAQ-based help chatbot | AI chatbot |
| Google AI Studio API is called and returns an answer | AI-assisted chatbot using the named API | Offline FAQ chatbot |
| QR library generates image and backend checks token | QR ticket and server-validated check-in | Secure ticketing platform, unless broader controls exist |
| Chart uses seeded sample values | Analytics preview using demo data | Live analytics |

## Credential and privacy rules

- Keep secret API keys in backend environment/configuration, never in JavaScript or committed files.
- Do not put personal details or credentials inside a QR code.
- Use test data for demos and avoid real payment/personal data.
- If a provider integration is unavailable, use a clearly labelled simulation instead of pretending it is connected.
