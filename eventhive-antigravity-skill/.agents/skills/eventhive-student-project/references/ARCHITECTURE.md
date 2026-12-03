# EventHive — Simple Application Architecture

## Architecture choice

Use one Spring Boot application connected to one MySQL database. The browser uses HTML, CSS and JavaScript. Java handles business rules and database work.

Do not split the college project into microservices.

## Request flow

```text
Student / Organizer / Admin browser
            |
       HTML + CSS
       JavaScript fetch()
            |
      Spring Boot routes
       Controllers
            |
       Service methods
     (where useful)
            |
      JPA Repositories
            |
         MySQL
```

For pages served directly by Spring Boot, retain the current approach. If the project already uses static files under `resources/static`, keep it. If it already uses Thymeleaf templates, keep it. Do not introduce a template engine or move all pages without a clear reason.

## Main backend responsibilities

- **Controller:** receives HTTP requests, reads parameters, calls the required method and returns a page or response.
- **Entity:** represents a database table, such as `User`, `Event` or `Registration`.
- **Repository:** uses Spring Data JPA to save, find, update and delete records.
- **Service:** contains business rules when they need to be shared or kept out of a controller. Keep service methods short and understandable.

Do not create interfaces, factories, managers or helper layers without a real reason.

## Suggested modules

- User / Authentication
- Event
- Registration
- Payment (test mode)
- Ticket / Attendance
- Notification
- FAQ
- Dashboard / Reports

These are logical modules. They do not all need separate complex package hierarchies.

## API design

Follow the current API style if one already exists. If using REST endpoints, keep routes predictable, for example:

| Purpose | Example route |
|---|---|
| List approved events | `GET /api/events` |
| Event details | `GET /api/events/{id}` |
| Create event | `POST /api/events` |
| Update event | `PUT /api/events/{id}` |
| Delete event | `DELETE /api/events/{id}` |
| Register | `POST /api/events/{id}/registrations` |
| My registrations | `GET /api/registrations/my` |
| Cancel registration | `DELETE /api/registrations/{id}` |
| Admin approval | `PATCH /api/events/{id}/status` |
| Validate/check in ticket | `POST /api/tickets/check-in` |

These are examples, not instructions to break existing working routes. Return useful HTTP status codes and simple JSON responses where appropriate.

## Keep the boundary clear

The browser may validate required form fields for convenience, but Java must validate them again. Java controls user roles, capacity, duplicate registrations, payment status, ticket validity and attendance status. Never trust a role, amount or payment success value sent only by the browser.
