# EasySchedule

A scheduling and business management system developed individually, designed to simplify appointment management and organize the daily operations of service-based businesses.

The project provides an integrated management experience for clients, professionals, services, appointments, and financial information through a modern interface with a dark visual identity, combining black and purple elements.

---

## Overview

EasySchedule is a business management and appointment scheduling solution developed to centralize essential operational activities in a single system.

The project was developed in two separate implementations:

- **Web Application:** A React-based application developed with TypeScript, featuring a responsive interface and local browser storage.
- **Java Application:** A standalone implementation using Spring Boot, Spring Data JPA, and MySQL.

Both implementations address the same business domain but have different architectures, execution environments, and implementation details.

## Features

### Dashboard & User Interface

- Dark interface with a black and purple visual identity.
- Dashboard with business indicators and appointment summaries.
- Sidebar navigation and organized management sections.
- Reusable interface components.
- Responsive layout adaptations for different screen sizes.
- Notifications and confirmation dialogs for user interactions.

### Appointment Management

- Appointment creation through a multi-step workflow.
- Daily, weekly, and monthly calendar views.
- Appointment listing with filtering and pagination.
- Appointment status management.
- Automatic availability calculation based on professional schedules and service duration.
- Prevention of conflicting appointments.
- Validation of professional availability and service eligibility.
- Cancellation tracking with date and time records.

### Client Management

- Client registration and editing.
- Client search and listing.
- Active and inactive registration status.
- Appointment history.
- Customer loyalty tracking based on completed appointments.
- Email, telephone, and registration validation.
- Prevention of duplicate client email addresses.

### Professional Management

- Professional registration and editing.
- Specialty and contact information management.
- Association between professionals and available services.
- Weekly availability configuration.
- Active and inactive professional status.
- Direct access to the professional's appointment calendar.

### Service Management

- Service registration and editing.
- Service categories and descriptions.
- Price and duration configuration.
- Active and inactive service status.
- Category-based filtering.
- Validation of service prices and durations.

### Financial Management

- Daily and monthly revenue indicators.
- Average transaction value (average ticket).
- Loyalty discounts and additional fees.
- Revenue analysis by professional.
- Revenue and service volume by category.
- Centralized financial calculations.
- Payment status tracking.

### Reports & Configuration

- Daily and monthly reports.
- Appointment and cancellation history.
- CSV report export.
- Browser-based printing.
- Business information configuration.
- Loyalty program settings.
- Customizable fees and discounts.
- Appointment time interval configuration.
- Demo data restoration.

---

## Technologies

### Web Application

| Technology | Application |
|---|---|
| React | Component-based user interface |
| TypeScript | Static typing and application logic |
| TanStack Start | Application framework and routing |
| Tailwind CSS | Responsive styling and visual design |

### Java Application

| Technology | Application |
|---|---|
| Java 21 | Core application development |
| Spring Boot 3.5.0 | Application framework |
| Spring MVC | Web and request handling |
| Spring Data JPA | Data persistence |
| Hibernate | Object-relational mapping |
| Spring Security | Authentication and security |
| BCrypt | Password hashing |
| Spring Validation | Input validation |
| Thymeleaf | Server-side page rendering |
| Bootstrap | Interface styling |
| MySQL | Relational database |
| H2 | Testing database |
| Maven | Dependency and build management |
| Flyway | Database migration management |
| JUnit & Mockito | Automated testing |

---

## Deployment

The Java implementation is a server-rendered Spring Boot application. It must run as a long-lived Java process with access to a relational database, so it is not deployable directly as a standard Vercel static site or Vercel function.

The repository includes a [Dockerfile](./Dockerfile) for container-capable platforms such as Render, Railway, Fly.io, Azure Container Apps, or Google Cloud Run. Configure these required environment variables in the hosting platform:

- `DB_URL`
- `DB_USER`
- `DB_PASS`
- `ADMIN_PASSWORD`
- `CLIENT_PASSWORD` (opcional; padrão inicial: `@Client123!`)
- `CLIENT_EMAIL` (opcional; padrão: `client@easyschedule.app`)
- `APP_ZONE` (optional; defaults to `America/Sao_Paulo`)
- `PORT` (optional; defaults to `8080`)

If Vercel is used for a separate frontend, configure that frontend to call the deployed Spring Boot service URL. A Vercel `NOT_FOUND` response for this repository means the request was handled by Vercel without reaching Spring Boot; it is not caused by the `/` controller route.

The administrator uses `admin@easyschedule.app` and has access to the management panel. The client account uses `client@easyschedule.app` and is redirected to its own area, where it can request appointments and view only its own appointments. Set `CLIENT_PASSWORD` in the hosting provider before deployment.

---

## Project Architecture

The project follows a modular organization, separating business rules, data management, interface components, and application functionality.

### Web Application

The codebase is organized into:

- Domain models and business entities.
- Appointment scheduling rules.
- Financial calculation modules.
- Appointment status management.
- Local data storage.
- Reusable interface components.
- Application pages and navigation.

### Java Application

The Java implementation follows a layered architecture, organized into:

- Configuration
- Controllers
- DTOs
- Exceptions
- Models
- Repositories
- Services

The application includes entities for users, clients, professionals, services, availability, appointments, and business configurations.

---

## Appointment Status Workflow

The system implements four appointment statuses:

| Status | Description |
|---|---|
| Pending | Appointment awaiting confirmation |
| Confirmed | Appointment confirmed |
| Cancelled | Appointment cancelled |
| Completed | Service successfully completed |

Supported transitions:

```text
Pending
   |
   +----> Confirmed
   |         |
   |         +----> Completed
   |         |
   |         +----> Cancelled
   |
   +----> Cancelled
```

Completed and cancelled appointments cannot transition to another status.

---

## Financial Rules

The financial module centralizes the calculation of:

- Original service price.
- Customer loyalty discounts.
- Percentage-based fees.
- Fixed fees.
- Final appointment value.

In the web application, only completed and paid appointments are included in recognized revenue.

Financial values are rounded to two decimal places.

---

## Testing & Validation

The web application includes automated tests covering its main business rules and application routes.

### Automated Test Results

| Module | Passed Tests |
|---|---:|
| Appointment Scheduling | 9 |
| Financial Calculations | 7 |
| Appointment Statuses | 5 |
| Registrations & Settings | 8 |
| Application Routes | 10 |
| **Total** | **39** |

All five web application test files passed during the November 17, 2026 validation.

The tests cover:

- Appointment availability and scheduling conflicts.
- Appointment cancellation.
- Financial calculations and loyalty discounts.
- Appointment status transitions.
- Registration validations.
- Application route definitions.

The Java implementation also includes service and application context tests, although their execution has not yet been confirmed.

---

## Technical Considerations

The two implementations have different execution environments and are not yet fully equivalent.

**Web Application:**
- Uses local browser storage.
- Includes demonstration administrative access.
- Does not currently use a shared cloud database.
- Does not provide production-grade authentication.

**Java Application:**
- Uses Spring Boot and a relational database architecture.
- Includes authentication, data persistence, validation, and security components.
- Requires independent execution and validation.

The project is a development and demonstration implementation. Additional integration, security, end-to-end testing, and deployment work is necessary before production use.

---

## Project Goals

The main objectives behind this project were to:

- Develop a complete appointment scheduling and management solution.
- Centralize client, professional, and service management.
- Apply business rules to appointment availability and scheduling.
- Implement financial calculations and customer loyalty features.
- Explore different application architectures using React and Java.
- Apply object-oriented programming and layered architecture principles.
- Develop maintainable and reusable software components.
- Strengthen practical skills in frontend and backend development.

---

## Developed By

<div align="center">

  <a href="https://github.com/giselleandrade1">
    <img src="https://avatars.githubusercontent.com/u/187031179" width="150" alt="Giselle Andrade"/>
  </a>

  ### Giselle Andrade

  **Full Stack Developer in Progress | Backend Focus | Java & JavaScript**

  Independently designed and developed, with attention to business logic, software architecture, usability, and maintainability.

  [![GitHub](https://img.shields.io/badge/GitHub-giselleandrade1-181717?style=for-the-badge&logo=github)](https://github.com/giselleandrade1)

</div>
