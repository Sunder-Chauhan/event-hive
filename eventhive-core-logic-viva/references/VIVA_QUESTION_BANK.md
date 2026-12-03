# EventHive Viva Question Bank

Use these as practice questions. Answers should be based on the actual code and database in the repository. The answer guides below are starting points, not scripts to memorize.

## Project basics

**1. What problem does EventHive solve?**
It puts college event details, registrations and organizer/admin work in one place instead of relying on scattered messages or manual lists.

**2. Why did you choose this project?**
Explain the college use case, who uses it and which manual steps it improves.

**3. What makes it a full-stack project?**
HTML/CSS/JavaScript provide the user interface, Java/Spring Boot handles application logic and APIs, and MySQL stores the data.

**4. What is the difference between frontend and backend?**
Frontend is what the user interacts with. Backend receives requests, checks rules, works with data and sends responses.

## Java and Spring Boot

**5. What is a class and an object?**
A class defines fields and methods. An object is an instance created from that class.

**6. What is Spring Boot?**
A Java framework that helps create and run Spring applications with much of the setup configured for us.

**7. What is a REST API?**
A way for the frontend and backend to communicate over HTTP using routes and methods such as GET, POST, PUT and DELETE.

**8. Explain CRUD.**
Create, Read, Update and Delete — the four common operations on stored records.

**9. What does a Controller do?**
It receives an HTTP request, reads its input, calls the needed application logic and returns a response.

**10. What does a Repository do?**
It provides methods to read and save database records. With Spring Data JPA, common operations can be generated from the repository interface.

**11. What is an Entity?**
A Java class mapped to a database table by JPA.

**12. What is dependency injection?**
Spring supplies an object that a class needs, instead of the class manually creating that dependency itself.

**13. What is the difference between GET and POST?**
GET requests data. POST submits data or asks the server to create something. Explain the actual methods used in EventHive.

## MySQL and database

**14. What is a primary key?**
A column (or set of columns) that uniquely identifies a row.

**15. What is a foreign key?**
A column that refers to a key in another table, linking related records.

**16. Why do we need a Registration table?**
A student can register for many events and an event can have many students. The registration table stores each student-event relationship.

**17. How do you prevent duplicate registration?**
Explain the backend check and the unique database constraint, if present.

**18. What is a JOIN?**
A SQL operation that combines related rows from tables, for example registrations with student and event details.

**19. What is normalization?**
Organizing data to reduce unnecessary duplication and update problems. Use the actual EventHive tables as an example.

## Feature logic

**20. Explain signup and login step by step.**
Trace the real controller, password check/hash, repository and user table.

**21. How does role-based access work?**
The backend identifies the authenticated user and checks the role before allowing protected actions. Frontend hiding alone is not security.

**22. How does event approval work?**
Explain the event status values and which backend method changes them.

**23. How does registration work?**
Explain login, event status, deadline, capacity, duplicate checks and database save.

**24. How do you prevent overbooking?**
Explain the actual database/transaction mechanism. If the current implementation only checks capacity before saving, acknowledge the race-condition limitation and do not claim it is fully prevented.

**25. How does OTP work?**
Explain generation, delivery/display, expiry, matching and verification status. State whether it is a real email/SMS test integration or a local simulation.

**26. How is a payment confirmed?**
Explain order creation and server-side verification. Browser success alone is not enough.

**27. How does QR check-in work?**
Explain ticket creation, QR encoding, scanning, backend validation and one-time check-in.

**28. How do notifications appear?**
Explain when the row is created and whether the UI uses polling or WebSocket.

**29. Is the FAQ chatbot an AI chatbot?**
Answer truthfully. A stored FAQ/keyword matcher is a rule-based help chatbot, not generative AI.

**30. Where do dashboard chart numbers come from?**
Explain the SQL aggregate query, controller response and Chart.js data.

## Testing and reasoning

**31. What happens if the same student registers twice?**
Explain the duplicate handling and database constraint.

**32. What happens if a student scans the same ticket twice?**
The backend should reject the second scan because the ticket is already checked in.

**33. What happens if payment fails?**
Registration should not be marked paid/confirmed and no valid paid-event ticket should be issued.

**34. How did you test the project?**
Demonstrate valid and invalid inputs, role access, database records and key edge cases.

**35. What would you improve next?**
Mention realistic future work that is not already claimed as complete.

## Viva practice method

For each question, the student should answer in their own words using:
1. Purpose — why the feature is needed.
2. Logic — what happens step by step.
3. Code — the class/method responsible.
4. Data — the table/columns changed.
5. Test — how to prove it works.

Do not ask the student to memorize these paragraphs. Ask follow-up questions such as “Which method does that?”, “What if the value is invalid?” and “Which row changes in MySQL?”
