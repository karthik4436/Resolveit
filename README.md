RESOLVE-AI-POWERED IT INCIDENT HELPDESK

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-brightgreen)
![React](https://img.shields.io/badge/React-Frontend-61DAFB)
![MySQL](https://img.shields.io/badge/MySQL-Database-blue)
![Docker](https://img.shields.io/badge/Docker-Containerized-2496ED)
![Gemini](https://img.shields.io/badge/Google-Gemini%20AI-4285F4)
![CI](https://github.com/karthik4436/Resolveit/actions/workflows/ci.yml/badge.svg)

## Project Overview

ResolveIT is an AI-powered, full-stack IT incident management and helpdesk platform designed to simplify the process of reporting, tracking, assigning and resolving technical issues within an organization.

The application provides dedicated workflows for employees, technicians and administrators. It integrates Google Gemini AI through Spring AI to deliver intelligent troubleshooting assistance, helping users identify and resolve common IT issues.

The application is containerized using Docker, integrates automated testing through GitHub Actions and is deployed on Render with a cloud-hosted MySQL database.

## Live Demo

- **Live Application:** https://resolveit-xf8g.onrender.com/
- **GitHub Repository:** [ResolveIT](https://github.com/karthik4436/Resolveit)

> The application is hosted on a free cloud instance. Initial loading may take longer after periods of inactivity.

## Problem Statement

Traditional IT support systems often involve manual ticket handling, delayed responses, inefficient task assignments and limited self-service troubleshooting capabilities.

ResolveIT addresses these challenges by providing a centralized incident management platform with structured ticket workflows, role-based access control and AI-powered technical assistance.

## Key Features

### Employee Module

- Secure account registration and login.
- Create and submit IT incidents.
- View and track incident status.
- Edit or delete open incidents.
- Close resolved incidents.
- Access AI-powered troubleshooting assistance.
- Personalized dashboard with incident statistics.

### Technician Module

- View assigned incidents.
- Update incident status.
- Resolve technical issues.
- Manually escalate complex incidents.
- Manage assigned workloads.

### Administrator Module

- Manage user roles.
- Promote eligible users to technicians.
- Assign incidents to technicians.
- Reassign escalated incidents.
- Escalate critical issues.
- Monitor incident management activities.

### AI Knowledge Assistant

- Powered by Google Gemini AI.
- Integrated using Spring AI.
- Provides contextual IT troubleshooting guidance.
- Generates responses to technical questions.
- Supports self-service problem-solving.
- Displays formatted AI-generated responses.

### User Interface

- Responsive React-based interface.
- Modern dashboard design.
- Light and dark mode support.
- Dedicated incident management and AI assistant sections.
- Quick navigation and incident statistics.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, Vite, JavaScript, HTML, CSS |
| Backend | Java 21, Spring Boot 3.4.5 |
| API | REST APIs, JSON, Axios |
| Security | Spring Security, JWT, BCrypt |
| Database | MySQL, Spring Data JPA, Hibernate |
| Database Migration | Flyway |
| Artificial Intelligence | Spring AI, Google Gemini |
| Build Tools | Maven, npm |
| Testing | JUnit, Spring Boot Test, H2, Testcontainers |
| Containerization | Docker, Docker Compose |
| CI | GitHub Actions |
| Application Hosting | Render |
| Database Hosting | Filess.io |
| Version Control | Git, GitHub |

## System Architecture

```mermaid
flowchart TD
    U[Employee / Technician / Administrator]
    U -->|HTTPS| F[React Frontend]
    subgraph Render Cloud - Docker Container
        F -->|REST API / JSON| B[Spring Boot Backend]
        B --> S[Spring Security and JWT]
        B --> T[Incident Management Services]
        B --> A[Spring AI]
        B --> J[Spring Data JPA]
    end
    J -->|JDBC| D[(Filess.io MySQL Database)]
    A -->|API Request| G[Google Gemini AI]
    G -->|AI Response| A
```

The production Docker image builds the React frontend and packages its static assets inside the Spring Boot application. Both frontend and backend are served from the same origin.

## Incident Management Workflow

```mermaid
flowchart TD
    A[Employee Creates Incident] --> B[OPEN]
    B --> C[Admin Assigns Technician]
    C --> D[IN_PROGRESS]
    D --> E[RESOLVED]
    E --> F[CLOSED]
    D --> G[ESCALATED]
    B --> G
    G --> H[Admin Reassigns Incident]
    H --> D
```

Escalated incidents are assigned CRITICAL priority. Escalation is performed manually by authorized users.

## Project Structure

```text
Resolveit/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/helpdesk/
│   │   │   └── resources/
│   │   │       ├── application.properties
│   │   │       └── db/migration/
│   │   └── test/
│   ├── pom.xml
│   └── Dockerfile
├── frontend/
│   ├── src/
│   ├── package.json
│   └── Dockerfile
├── .github/
│   └── workflows/
├── .env.example
├── .gitignore
├── .dockerignore
├── compose.yaml
├── Dockerfile
└── README.md
```

## Getting Started

### Prerequisites

Install the following tools:

- Git
- Docker Desktop
- Java 21 and Maven (for local backend development)
- Node.js and npm (for local frontend development)
- Google Gemini API key

### 1. Clone the Repository

```bash
git clone https://github.com/karthik4436/Resolveit.git
cd Resolveit
```

### 2. Configure Environment Variables

On Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Update the environment file with the required database credentials, administrator credentials, JWT secret and Gemini API key.

| Variable | Description |
|---|---|
| DB_URL | MySQL JDBC connection URL |
| DB_USERNAME | Database username |
| DB_PASSWORD | Database password |
| JWT_SECRET | Secure JWT signing secret |
| JWT_EXPIRATION_MS | JWT expiration time in milliseconds |
| ADMIN_EMAIL | Administrator email |
| ADMIN_PASSWORD | Administrator password |
| GEMINI_API_KEY | Google Gemini API key |
| GEMINI_MODEL | Configured Gemini model |
| CORS_ALLOWED_ORIGINS | Allowed frontend origins |
| DDL_AUTO | Hibernate schema validation mode |

The JWT secret must be at least 32 bytes. The administrator password must contain at least eight characters; a longer, unique password is recommended.

Ensure the Docker Compose environment configuration passes the required variables to the backend.

Never commit actual credentials or private environment files to GitHub.

### 3. Run Using Docker Compose

```bash
docker compose up --build -d
```

View backend logs:

```bash
docker compose logs -f backend
```

Open the application:

http://localhost:8080

Stop the application:

```bash
docker compose down
```

## Database Management

ResolveIT uses MySQL for persistent application data.

- Spring Data JPA handles database operations.
- Hibernate performs object-relational mapping.
- Flyway manages version-controlled database migrations.
- Hibernate validates the database schema.
- Cloud-hosted MySQL provides persistent storage for the deployed application.

For fresh databases, Flyway automatically applies the required migrations.

For existing databases created using Hibernate, back up and verify the schema before explicitly baselining it. Do not baseline an unknown schema or delete existing data.

## Testing and Quality Assurance

The application includes automated backend tests and frontend build validation.

### Backend Testing

```bash
cd backend
mvn test
```

Testing technologies include:

- JUnit
- Spring Boot Test
- H2 in-memory database
- MySQL Testcontainers
- API integration testing

MySQL Testcontainers tests require Docker to be running.

**Testing milestone:** 50 backend tests successfully passed during local development.

### Frontend Build Validation

```bash
cd frontend
npm ci
npm run build
```

## Continuous Integration

GitHub Actions automates backend testing and frontend build validation when code changes are pushed.

```mermaid
flowchart LR
    A[Developer] --> B[Git Push]
    B --> C[GitHub Actions]
    C --> D[Backend Tests]
    C --> E[Frontend Build]
    D --> F[CI Results]
    E --> F
    F -. Deployment verification .-> G[Render]
```

View workflow results in the [GitHub Actions tab](https://github.com/karthik4436/Resolveit/actions).

## Cloud Deployment

ResolveIT is deployed using the following infrastructure:

| Component | Platform |
|---|---|
| Frontend and Backend | Render |
| Production Container | Docker |
| MySQL Database | Filess.io |
| AI Services | Google Gemini API |
| Source Code | GitHub |
| Continuous Integration | GitHub Actions |

The production Dockerfile uses a multi-stage build to compile the frontend, package the Spring Boot backend and create a Java runtime container.

Production credentials are configured through Render environment variables rather than being embedded in the source code.

### Build the Production Image

```bash
docker build -t resolveit-production .
```

### Run the Production Container

Create a private `.env.production` file containing the required production environment variables, including `PORT=10000`.

```bash
docker run -d --name resolveit-prod --env-file .env.production -p 10000:10000 resolveit-production
```

Open:

http://localhost:10000

## Security Features

- JWT-based stateless authentication.
- BCrypt password hashing.
- Role-based access control.
- Backend-enforced authorization.
- Input validation.
- Centralized exception handling.
- Configurable CORS policy.
- Environment-based secret management.
- Incident ownership and access restrictions.
- Time-limited authentication tokens.

JWT access tokens are stored in browser memory and expire after 15 minutes by default. Refreshing the page or token expiration requires the user to log in again.

## Screenshots

Add screenshots of the following application pages:

- Login and registration.
- Employee dashboard.
- Incident management.
- Technician dashboard.
- Administrator dashboard.
- AI knowledge assistant.
- Dark mode interface.

## Current Limitations

- Escalation is manual rather than automated through SLA scheduling.
- AI responses depend on external API availability and usage limits.
- Persistent knowledge-base retrieval is not implemented.
- Refresh-token functionality is not implemented.
- Free-tier hosting may introduce cold-start delays and resource limitations.
- A comprehensive production security audit has not yet been performed.

Users should not submit confidential organizational information, credentials or sensitive personal data to the AI assistant.

## Future Enhancements

- Automated SLA monitoring and escalation.
- Email and real-time notifications.
- AI-powered incident classification.
- Intelligent technician recommendations.
- Retrieval-Augmented Generation (RAG) using organizational knowledge bases.
- Advanced analytics and reporting.
- Refresh-token authentication.
- Improved audit logging.
- Enterprise single sign-on integration.

## Learning Outcomes

This project demonstrates practical experience in:

- Object-oriented programming using Java.
- Full-stack application development.
- RESTful API design.
- Relational database management.
- Authentication and authorization.
- AI API integration.
- Automated software testing.
- Containerization and cloud deployment.
- Git-based version control and continuous integration.

## Author

**Karthik Madepalli**

Java Full-Stack Development | Artificial Intelligence | Cloud Deployment

GitHub: [@karthik4436](https://github.com/karthik4436)

---

ResolveIT — Simplifying IT support through intelligent incident management.
