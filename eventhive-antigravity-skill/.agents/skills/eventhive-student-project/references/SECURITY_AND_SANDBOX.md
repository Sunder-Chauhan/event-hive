# EventHive — Security and Sandbox Rules

This project is a college demonstration, but its basic security rules still matter.

## Accounts and passwords

- Never store or compare plain-text passwords.
- Hash passwords with a standard password encoder such as BCrypt.
- Check roles on the backend for every protected action.
- Do not trust a role value supplied by the browser.
- Do not commit secrets or real credentials.

## OTP sandbox

- Use test SMTP credentials or a clearly labelled development OTP mode.
- Generate an unpredictable OTP, set a short expiry, limit attempts and allow one successful use.
- Store a hash of the OTP where practical, not a long-lived plain OTP.
- Do not log the OTP in production-like logs.
- If a fixed demo OTP is used locally, display a clear notice such as “Demo OTP mode” and never describe it as real email verification.

## Razorpay Test Mode

- Use only Razorpay test keys and test payment methods for the project demonstration.
- Create the order on the Java backend.
- Verify the payment signature/status on the Java backend using the official SDK or documented verification method.
- Do not mark a registration paid just because the browser returns to a success page.
- Store the provider order/payment references and test status only.
- Never collect or store card numbers, CVV, UPI PIN or banking passwords.
- Keep the secret key in environment configuration and never send it to the browser.
- Label the interface “Test Payment” so nobody mistakes it for real collection.

## Notifications

- It is acceptable to demonstrate in-app notifications stored in MySQL.
- For simple updates, poll a small unread-notification endpoint at a modest interval. Use WebSocket only if the existing project already has it or there is a clear need.
- A notification shown inside EventHive is not proof that an external SMS/email was sent. Label sandbox messages accurately.

## QR tickets

- Put only a random ticket token or unique ticket ID in the QR code, not the user's password or unnecessary personal data.
- The backend must look up the ticket and verify its registration, event and status.
- Mark a ticket checked in only once.
- Return clear responses for invalid, already-used or wrong-event tickets.
- Do not trust a successful scan performed only in browser JavaScript.

## FAQ chatbot

- Start with a small knowledge base stored in MySQL or a simple data file.
- Answer only from the supplied EventHive FAQs and say when the answer is not available.
- Do not invent event dates, fees, availability or college policies.
- An optional Google AI Studio API must be called from Java backend code. Keep the API key server-side and make it optional. Do not use it to claim the FAQ database was consulted unless it actually was.

## Configuration

Use environment variables or local ignored configuration for database credentials, SMTP settings, Razorpay keys and AI keys. Add safe placeholder examples to `.env.example` or documentation, never actual secrets.
