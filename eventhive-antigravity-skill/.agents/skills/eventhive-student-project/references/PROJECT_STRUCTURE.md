# EventHive — Suggested Project Structure

Adapt this to the actual repository. Do not move files just to make the tree match this example.

```text
eventhive/
├── pom.xml
├── README.md
├── database/
│   └── eventhive.sql
└── src/
    ├── main/
    │   ├── java/com/eventhive/
    │   │   ├── EventhiveApplication.java
    │   │   ├── controller/
    │   │   │   ├── AuthController.java
    │   │   │   ├── EventController.java
    │   │   │   ├── RegistrationController.java
    │   │   │   ├── AdminController.java
    │   │   │   └── TicketController.java
    │   │   ├── entity/
    │   │   │   ├── User.java
    │   │   │   ├── Event.java
    │   │   │   ├── Registration.java
    │   │   │   ├── Payment.java
    │   │   │   ├── Ticket.java
    │   │   │   └── Notification.java
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java
    │   │   │   ├── EventRepository.java
    │   │   │   ├── RegistrationRepository.java
    │   │   │   ├── PaymentRepository.java
    │   │   │   └── TicketRepository.java
    │   │   └── service/
    │   │       ├── AuthService.java
    │   │       ├── EventService.java
    │   │       ├── RegistrationService.java
    │   │       └── TicketService.java
    │   └── resources/
    │       ├── application.properties
    │       ├── static/
    │       │   ├── css/
    │       │   ├── js/
    │       │   └── images/
    │       └── templates/
    │           ├── index.html
    │           ├── login.html
    │           ├── signup.html
    │           ├── events.html
    │           ├── event-details.html
    │           ├── student-dashboard.html
    │           ├── organizer-dashboard.html
    │           └── admin-dashboard.html
    └── test/
```

## Notes

- `static/` is for plain CSS, JavaScript, images and standalone HTML served as static files.
- `templates/` is for server-rendered pages if a template engine such as Thymeleaf is already configured.
- Do not create both `static/` and `templates/` copies of the same page.
- Keep the current package name and existing file names if the project already uses another valid convention.
- A small project may not need every listed controller or service. Add classes only when the feature is implemented.
- Avoid one huge controller or one huge JavaScript file, but also avoid splitting every tiny operation into its own file.
