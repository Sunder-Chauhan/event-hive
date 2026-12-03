# EventHive — Student-Friendly Coding Rules

## Java

- Use clear class and method names.
- Prefer straightforward methods that do one clear job.
- Use normal `if`, `else`, loops, lists and simple repository calls.
- Use Spring Data JPA methods such as `findAll`, `findById`, `save` and `deleteById` where appropriate.
- Keep controllers small and easy to follow.
- Put business rules in a service only when this makes them easier to understand or reuse.
- Use validation for required values, dates, capacity and fees.
- Handle expected errors with simple messages and suitable status codes.
- Avoid clever streams, reflection, custom annotations, generic frameworks and unnecessary design patterns when a basic loop or method is clearer.

## HTML

- Use semantic tags and properly labelled form controls.
- Keep markup readable and avoid excessive nested wrappers.
- Use real links for navigation and buttons for actions.
- Do not use emoji as icons.

## CSS

- Use a small set of reusable variables.
- Group styles by page/component with short headings.
- Keep selectors simple.
- Avoid unnecessary animation and complicated selectors.
- Check mobile and desktop layouts.

## JavaScript

- Use plain JavaScript and normal event listeners.
- Keep API calls in understandable functions.
- Check the HTTP response before displaying success.
- Show loading, empty and error states.
- Do not place passwords, secret keys or role permissions in client-side code.
- Use `textContent` or safe DOM methods for user-provided text. Do not insert untrusted values through raw `innerHTML`.

## Comments and writing

Good:

```java
// Check whether the student is already registered.
```

Avoid long generated comments that explain every line. Do not use formal vocabulary where simple wording is enough. Do not deliberately make code incorrect or messy to make it appear human-written. The goal is code Nandi can genuinely understand and explain.

## Avoid overengineering

- No microservices.
- No unnecessary design patterns or abstraction layers.
- No multiple frontend frameworks.
- No custom QR encoder, chart renderer or payment protocol.
- No redundant DTO/mapper/helper layers unless there is a clear security or maintenance reason.
- No large dependency added for a tiny feature.

## Do not sacrifice basic quality

Student-friendly does not mean insecure or broken. Keep password hashing, server-side validation, role checks, SQL parameterisation/JPA, safe payment verification and duplicate-registration protection.
