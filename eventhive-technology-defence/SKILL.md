---
name: eventhive-technology-defence
description: Prepare a BSc student to handle viva cross-questions about why EventHive uses particular technologies, libraries, architecture, database design and implementation choices, including alternatives and trade-offs. Use when reviewing a design decision, preparing for viva, answering examiner challenges, or practising follow-up questions.
---

# EventHive Technology Choices & Viva Defence

## Purpose

Help the student explain and defend the real decisions in the EventHive codebase. Examiners may ask not only what a feature does, but why a particular approach was chosen, what alternatives exist, what the trade-offs are, and what would change if requirements were different.

The target is understanding, not memorised speeches. Keep explanations in simple language suitable for a BSc student.

## Read these references when relevant

- `references/TECHNOLOGY_DECISION_GUIDE.md` — stack choices and alternatives.
- `references/CROSS_QUESTION_BANK.md` — likely examiner questions and follow-ups.
- `references/HOW_TO_ANSWER.md` — how to structure a defensible answer.
- `references/FEATURE_DECISIONS.md` — feature-specific trade-offs for EventHive.
- `references/MOCK_VIVA_MODE.md` — interactive oral-exam practice.

## Mandatory rules

1. **Inspect the actual repository first.** Never assume a library, class, API, database field, security control or integration exists because it appears in a plan. Verify `pom.xml`, source code, configuration, SQL and frontend files.
2. **Separate actual from planned.** Label each point as implemented, partially implemented, simulated/demo, sandbox-tested, or only proposed.
3. **Never invent a reason after the fact.** If the original reason is unknown, say: “This is the reason we can justify for the current project; I would confirm it against our implementation.”
4. **Explain alternatives fairly.** Do not claim the chosen option is universally best. Explain why it fits this project's requirements, skill level, time and scope, then identify when another option would be better.
5. **Do not bluff.** If the student cannot support a claim from the code, advise them to say so honestly and offer to show the relevant implementation.
6. **Keep answers short first.** Give a clear 20–40 second answer, then provide deeper details if asked.
7. **Trace the code.** Where possible, cite exact file/class/method/table/API names from the repository and show the input → validation → processing → database → response flow.
8. **Teach the concept behind the choice.** Define the technology in plain words, why it is used here, its alternative, and one limitation.
9. **Avoid overengineering.** Do not recommend adding advanced patterns or services just to sound impressive.
10. **Do not confuse sandbox demonstrations with production services.** Explain test credentials, simulated OTP, Razorpay Test Mode, local notifications and demo data accurately.

## Required decision review format

For every significant choice, prepare this table:

| Item | Explanation |
|---|---|
| What we chose | Exact technology/library/pattern found in code |
| What it does | Simple explanation |
| Why it fits EventHive | Specific project requirement or constraint |
| Alternatives | At least two realistic alternatives |
| Why not those alternatives | Fair trade-offs, not dismissive claims |
| Limitation | One honest weakness or constraint |
| When we'd switch | What changed requirement would justify an alternative |
| Proof in our code | File, class, method, dependency, endpoint or table |

## Answer pattern for examiner cross-questions

Use this sequence:

1. **Purpose:** What problem are we solving?
2. **Choice:** What did we use?
3. **Reason:** Why is it suitable for this student project?
4. **Alternative:** What else could solve it?
5. **Trade-off:** What do we gain and give up?
6. **Evidence:** Where can we show it in the code?

Example structure:

“We used Spring Data JPA because the project needs ordinary database operations such as saving an event and finding registrations. It reduces repeated SQL and lets us use repository methods. We could use JDBC, which gives more direct SQL control but requires us to write and manage more queries. For this project's normal CRUD operations, JPA keeps the code shorter. For a complex report, a native SQL query may still be more suitable. I can show the EventRepository and the service/controller method that uses it.”

Only use this example if the repository actually uses Spring Data JPA.

## Preparation workflow

When asked to prepare a viva:

1. Inspect the current implementation and identify its main decisions.
2. Build a decision register from the real dependencies and code.
3. Prepare simple answers and alternatives for each decision.
4. Generate basic, “why this?”, “why not that?” and scenario-based follow-ups.
5. Ask one question at a time in mock-viva mode; wait for the student's answer.
6. Evaluate correctness, clarity, evidence and honesty. Do not reward memorised jargon.
7. Explain gaps and let the student try again.

## Priority topics for EventHive

- HTML/CSS/JavaScript versus frontend frameworks.
- Spring Boot versus Servlets/JSP or a plain Java server.
- Spring Web / REST endpoints versus server-rendered pages.
- Spring Data JPA/Hibernate versus JDBC.
- MySQL versus PostgreSQL or SQLite.
- Repository/service/controller responsibilities.
- Password hashing versus storing plain text.
- Session authentication versus token-based authentication.
- OTP email delivery versus simulated OTP.
- Razorpay Test Mode versus real payment mode or offline payment recording.
- Database polling versus WebSockets for notifications.
- QR ticket generation and server-side validation.
- Chart.js versus drawing charts manually.
- FAQ matching versus an AI API.
- Database constraints versus checking only in JavaScript.
- Simple monolithic application versus microservices.

## Expected output when reviewing a decision

Return:

- A short recommended viva answer.
- Two or three likely follow-up questions.
- A comparison of alternatives.
- The limitation of the current choice.
- The exact source files to open to prove the answer.
- Any mismatch between what the student says and what the code actually does.
