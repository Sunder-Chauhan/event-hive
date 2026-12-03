# EventHive — Development Workflow

## Before work

1. Check the current Git branch and working tree.
2. Create or confirm a backup branch before a major redesign/refactor.
3. Inspect the existing files and run the project if possible.
4. Identify the exact page, API, Java class and database table involved.
5. Write a short plan with the files that need to change.

## Build in small steps

Recommended order:

1. Make the current application start and connect to MySQL.
2. Confirm the existing homepage, event list and event detail page.
3. Improve shared navigation and basic visual styles.
4. Complete signup/login/logout and role checks.
5. Complete event CRUD and approval.
6. Complete registration, capacity checks and cancellation.
7. Add OTP sandbox.
8. Add Razorpay Test Mode.
9. Add QR tickets and admin check-in.
10. Add notifications, FAQ and analytics.
11. Test and prepare documentation/viva notes.

## After each small change

- Run Maven tests or at least compile the application.
- Start the application and test the changed page/endpoint.
- Check browser console and server logs.
- Confirm data was saved correctly in MySQL.
- Check the mobile layout for frontend changes.
- Tell the user which files changed and what to verify.

## Safe change rules

- Do not overwrite an existing file before reading it.
- Do not rename API paths without updating all callers.
- Do not change the schema without checking existing data and entity mappings.
- Do not delete unused-looking files until references have been searched.
- Do not replace live database credentials with guessed values.
- Keep changes limited to the requested phase.

## Initial audit output

When asked to audit, report:

- Current stack and application start commands.
- Actual folder structure.
- Existing pages and their links.
- Controllers and API endpoints.
- Entities and database tables.
- Existing working integrations.
- Bugs or security issues found in inspected files.
- Missing features mapped to the scope document.
- Proposed next small step.

Do not claim that a feature works unless it has been run or tested.
