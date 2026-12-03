# EventHive Cross-Question Bank

These are practice prompts, not a script to memorise. Answers must match the real code.

## Project and architecture
1. Why did you select EventHive as your project?
2. What problem does it solve that a WhatsApp group or Google Form does not solve?
3. Why did you use one Spring Boot application instead of microservices?
4. What is the difference between frontend, backend and database?
5. Why did you use Java for the backend?
6. Why Spring Boot instead of Servlets/JSP?
7. What is an API? What happens when the browser calls one of yours?
8. Why use a controller, service and repository instead of writing everything in one class?
9. What happens if the database server is unavailable?
10. How would you add a mobile app without rewriting the backend?

## Frontend
11. Why did you use HTML, CSS and JavaScript rather than React?
12. What is the difference between HTML and CSS?
13. What is the DOM? How does JavaScript change a page?
14. Why validate a form in JavaScript and again in Java?
15. Can a user bypass browser-side validation? How do you prevent invalid data reaching the database?
16. Why did you use Bootstrap (if present) instead of writing all CSS yourself?

## Java and Spring
17. What does `@RestController` do?
18. What is the difference between `@GetMapping` and `@PostMapping`?
19. What is dependency injection in simple words?
20. What does `@Entity` mean?
21. What does `JpaRepository` provide?
22. Why use a service class?
23. What is the difference between `==` and `.equals()` for Java objects/strings?
24. What happens when an exception occurs in a controller?
25. Why use validation annotations or manual validation?

## Database
26. Why MySQL instead of MongoDB?
27. What is a primary key? Why does each table need an identifier?
28. What is a foreign key? Give an EventHive example.
29. Why is registration a separate table instead of storing student IDs in an event column?
30. How do you prevent one student registering twice for the same event?
31. Why is a database unique constraint stronger than only checking in Java?
32. What is a JOIN? Give an example report that needs one.
33. What is normalization? Why separate users, events and registrations?
34. What happens if an event is deleted while students are registered?
35. What is a transaction? Where could EventHive need one?
36. Why JPA instead of JDBC? When would JDBC be better?

## Authentication and security
37. Why should passwords not be stored as plain text?
38. What is password hashing? Is it the same as encryption?
39. Why did you choose session authentication or token authentication?
40. What is role-based access? How do you stop a student opening an admin URL?
41. Why is backend role checking necessary when the UI hides admin links?
42. Why should OTP expire and be used only once?
43. What is the difference between a real email OTP and a demo OTP?

## Payments
44. Why Razorpay Test Mode rather than a real payment?
45. Does a successful browser redirect prove the payment is genuine?
46. What should the backend verify after checkout?
47. What happens if payment succeeds but the browser closes before returning?
48. How do you avoid generating a paid ticket for a failed payment?
49. What is the difference between an order ID and a payment ID?

## QR ticket and attendance
50. What information is stored inside the QR code?
51. Why not put the student's email, phone and other personal information directly in the QR?
52. How does the scanner know whether a ticket is valid?
53. Why must the backend validate a ticket instead of trusting the browser scanner?
54. How do you stop the same QR ticket being scanned twice?
55. What if a screenshot of a ticket is shared with another person?
56. What is the difference between generating a QR and validating a ticket?

## Notifications, chatbot and analytics
57. Why use polling instead of WebSockets, or vice versa?
58. What makes a notification real-time in your implementation?
59. How does the FAQ chatbot find an answer?
60. Why not use an AI API for every chatbot question?
61. What does the chatbot do when it does not recognise a question?
62. Where do the analytics numbers come from?
63. Why use Chart.js instead of drawing charts manually?
64. How would you prevent analytics from showing incorrect totals?

## Challenge / scenario questions
65. Two students click Register for the last seat at the same time. What can go wrong and how would you prevent it?
66. A student changes the event ID in the browser request. What checks are required?
67. A student tries to open another student's ticket URL. How do you protect it?
68. The payment provider is unavailable. What should the application show?
69. The OTP is correct but expired. Should the user be allowed in?
70. An organizer attempts to edit an event belonging to another organizer. Where do you check ownership?
71. A QR scanner loses internet access at the gate. What is the safe behaviour?
72. An event is cancelled after students have registered. What records and notifications should change?

## Follow-up question pattern
For any answer, practise these follow-ups:
- Why did you choose this?
- What other ways could you do it?
- Why did you not use the alternative?
- What is the limitation of your approach?
- What happens if it fails?
- Where is this implemented in your code?
- Can you explain the same logic without using technical words?
