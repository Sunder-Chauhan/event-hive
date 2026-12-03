# EventHive — Project Overview

## Project

**EventHive** is a web-based College Event Management System. It helps students discover campus events and register, helps club organisers manage events and participants, and gives administrators oversight of users and events.

## Intended level

This is a BSc-level full-stack college project. It should demonstrate the connection between a browser interface, Java backend and relational MySQL database. It should be achievable by a student who is still learning backend development and should be straightforward to demonstrate and explain in a viva.

## Main technology stack

- Frontend: HTML5, CSS3 and plain JavaScript.
- Backend: Java and Spring Boot.
- API: Spring Web / Spring MVC, following the pattern already used in the repository.
- Database: MySQL.
- Database access: Spring Data JPA / Hibernate.
- Build: Maven.

Use the dependencies already present in `pom.xml` where possible. Add a dependency only when a specific feature needs it.

## User roles

1. **Student** — creates an account, browses events, registers, sees tickets and registrations, and cancels where allowed.
2. **Club Organizer** — creates and manages their own events and views participants. New events can wait for admin approval if the approval workflow is enabled.
3. **Admin** — manages users and events, approves/rejects submitted events, scans tickets at entry and views summary analytics.

## Product principles

- Simple before clever.
- Working features before extra features.
- Clear screens and forms before decorative effects.
- Explainable Java before advanced abstractions.
- Real database operations instead of mock-only screens.
- Sandbox integrations for a safe college demonstration.

## Scope boundaries

Do not add social feeds, chat between users, complex recommendation engines, machine learning, multiple payment providers, mobile apps, microservices, distributed queues or production-scale infrastructure unless the project requirements specifically change.

## Existing repository is the source of truth

The current GitHub repository has had an early Spring Boot skeleton, and separate local frontend work has also been discussed. Always inspect the checked-out branch and local files. Do not assume that the public branch, a ZIP upload and the running website contain identical code.
