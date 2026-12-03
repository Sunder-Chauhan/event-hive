---
name: eventhive-student-project
description: Project-specific guidance for building, reviewing, redesigning, testing and documenting EventHive as a simple, understandable BSc-level Java full-stack college project. Use for EventHive frontend, backend, database, integrations, reports and viva preparation.
---

# EventHive Student Project Skill

## Main goal

Build a complete, presentable and understandable college event management system. It must feel like a good student project: neat, consistent and functional, but not like an oversized enterprise SaaS product.

Nandi must be able to understand and explain the important code in a viva. Prefer straightforward code, familiar Java concepts and ready-made libraries over custom implementations of difficult features.

## Read these references as needed

- `references/PROJECT_OVERVIEW.md` — project goals, users and constraints.
- `references/DESIGN_SYSTEM.md` — colours, typography, components and visual direction.
- `references/UI_UX_GUIDELINES.md` — page-by-page frontend guidance.
- `references/ARCHITECTURE.md` — simple Spring Boot architecture and request flow.
- `references/PROJECT_STRUCTURE.md` — suggested folders; adapt to existing code.
- `references/FEATURE_SCOPE_AND_FLOWS.md` — agreed features and user workflows.
- `references/DATABASE_DESIGN.md` — suggested relational tables and relationships.
- `references/LIBRARIES_AND_INTEGRATIONS.md` — libraries and sandbox integration choices.
- `references/CODING_RULES.md` — beginner-friendly code standards.
- `references/SECURITY_AND_SANDBOX.md` — passwords, OTP, Razorpay test mode and QR safety.
- `references/TESTING_AND_VIVA.md` — manual tests and viva explanations.
- `references/DEVELOPMENT_WORKFLOW.md` — safe step-by-step working process.
- `references/REFERENCE_PROJECTS.md` — lessons from public student projects and the uploaded academic paper.

## Mandatory rules

1. **Inspect before editing.** Read the actual files, `pom.xml`, configuration, routes/controllers, entities, repositories, JavaScript, HTML and database schema. Do not assume that a feature exists because it appears in a plan or README.
2. **Preserve working functionality.** Do not delete, replace or rewrite a working page or API without a demonstrated reason. Keep existing API paths and request/response formats unless a change is required and coordinated across frontend and backend.
3. **Do not force a new architecture.** The current repository is the source of truth. Use the suggested structure as guidance, not as a command to move every file.
4. **Keep it student-friendly.** Use basic Java classes, fields, constructors where useful, methods, conditions, loops, collections and simple CRUD. Use a service class when it makes business logic clearer; do not create layers just for appearance.
5. **Use the agreed stack.** Java + Spring Boot + MySQL + HTML + CSS + plain JavaScript. Do not add React, Next.js, Angular, Node.js, Python, microservices or another framework.
6. **Use libraries for specialised tasks.** Use established libraries for QR codes, charts, payment SDK calls and email rather than implementing complex protocols yourself.
7. **Do not add features just to impress.** Implement the agreed scope in small working parts. Core registration and event management must work before optional integrations.
8. **Keep comments natural and short.** Explain non-obvious code in plain English. Do not add long generated descriptions or comments to every line.
9. **Do not fake functionality.** Clearly label sandbox/demo features. Do not claim a real email, payment, notification or AI response was delivered when it was simulated.
10. **Never hardcode secrets.** Keep database passwords, OTP/email credentials, Razorpay keys and any AI API key outside source control.
11. **Explain changes.** At the end of each task, state which files changed, what they do, how to test the change and what Nandi should understand for the viva.
12. **Do not perform a broad redesign and backend rewrite in one step.** Work in small, reviewable changes.

## First action on a new repository/task

- Summarise the current architecture and folder structure from the actual files.
- List the existing working pages, APIs, tables and integrations.
- Identify broken or missing parts with evidence from the code.
- Compare them with the agreed feature scope.
- Suggest a small implementation plan.
- Unless the user explicitly asks for direct changes, do not edit files during the initial audit.

## Completion standard

A feature is complete only when its frontend, Java backend and MySQL data flow work together, validation and failure cases have been checked, and the feature can be demonstrated locally. A pretty static screen is not a completed full-stack feature.
