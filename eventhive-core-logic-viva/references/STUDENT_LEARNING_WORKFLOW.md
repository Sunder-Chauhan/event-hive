# Student Learning Workflow

Use this process for every EventHive feature.

## Cycle: Understand → Plan → Implement → Test → Explain → Practise

### 1. Understand
Explain the problem the feature solves and give a small real-life example from a college event.

### 2. Plan
Draw or write the short flow: user action, request, Java method, database operation and response.

### 3. Implement
Make the smallest useful change. Reuse the project's libraries and existing style. Do not generate unrelated files or refactor working modules.

### 4. Test
Run one successful case and at least one failure/edge case. Check the result in the UI and database.

### 5. Explain
Ask the student to explain:
- why the feature is needed;
- which file receives the request;
- which method performs the main logic;
- which table is read or changed;
- what happens when input is invalid.

### 6. Practise
Ask 2–4 viva questions. Give hints first; do not immediately provide a memorized speech. If the student is stuck, explain again with a simpler example.

## Keep a feature learning note

For every completed feature, create/update a short note with:
- Feature name and status.
- Purpose.
- Flow in 5–8 steps.
- Actual file/class/method names.
- Database tables affected.
- Library used and what it contributes.
- Test steps/results.
- 3 likely viva questions.

Recommended location: `docs/learning-notes/`. Do not create this folder until the student agrees or the project already uses it.
