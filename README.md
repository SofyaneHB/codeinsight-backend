# CodeInsight AI

**AI-Powered Java/Jakarta EE Project Quality Analyzer**

CodeInsight AI is a web-based platform that analyzes Java/Jakarta EE projects using static analysis tools and Artificial Intelligence. It detects software defects, security vulnerabilities, and design problems, then generates understandable explanations, improvement recommendations, and a global quality score.

The platform combines **PMD**, **SpotBugs**, and the **Google Gemini API** to help developers understand and improve their code quality.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Problem Statement](#problem-statement)
- [Objectives](#objectives)
- [Features](#features)
- [Technologies](#technologies)
- [System Architecture](#system-architecture)
- [Project Structure](#project-structure)
- [Domain Model](#domain-model)
- [Business Rules](#business-rules)
- [Getting Started](#getting-started)
- [Backend Guide](docs/BACKEND_GUIDE.md)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [API Documentation](#api-documentation)
- [Frontend-to-Backend Connection](#frontend-to-backend-connection)
- [Analysis Workflow](#analysis-workflow)
- [Security](#security)
- [Testing](#testing)
- [Project Scope](#project-scope)
- [Team and Responsibilities](#team-and-responsibilities)
- [Project Status](#project-status)
- [Future Improvements](#future-improvements)
- [Academic Context](#academic-context)

---

## Project Overview

CodeInsight AI provides an automated quality assessment of Java/Jakarta EE projects.

Users can import their projects as ZIP archives and launch an analysis. The platform executes static analysis tools, classifies detected problems by severity, and uses Gemini AI to explain the findings and suggest possible improvements.

At the end of the analysis, users receive:

- A global quality score out of 100.
- A list of detected issues.
- Severity-based issue classification.
- AI-generated explanations.
- Recommendations for improving code quality.
- A downloadable PDF report.
- A QR code for sharing the report.
- An analysis history for each project.

The platform provides a centralized interface for understanding software quality without requiring developers to interpret complex static-analysis output manually.

## Problem Statement

Java/Jakarta EE applications can contain different types of software quality problems, including:

- Programming errors and potential bugs.
- Security vulnerabilities.
- Code complexity and maintainability issues.
- Poor programming practices.
- Design and architectural weaknesses.

Identifying these problems manually can be time-consuming, especially for beginner developers.

Although existing static-analysis tools can detect many issues, their technical output is not always easy to understand.

Furthermore, developers often lack a simple way to evaluate the overall quality of their projects.

**CodeInsight AI addresses these challenges by combining traditional static analysis with AI-powered explanations and recommendations.**

## Objectives

The main objectives are:

1. Automate the static analysis of Java/Jakarta EE projects.
2. Detect and classify software quality issues.
3. Make technical analysis results easier to understand.
4. Provide AI-generated explanations and recommendations.
5. Calculate a global quality score.
6. Maintain an analysis history for each project.
7. Generate professional PDF reports.
8. Provide secure access through authentication and role management.

## Features

### 1. Project Import

- Upload Java/Jakarta EE projects as ZIP archives.
- Validate archive format and project structure.
- Associate imported projects with their owners.
- Store project information in the database.

### 2. Static Code Analysis

Integration of two static-analysis tools:

| Tool | Purpose |
|---|---|
| PMD | Detect code quality problems, bad practices, and maintainability issues. |
| SpotBugs | Detect potential programming bugs and suspicious code patterns. |

### 3. Issue Detection and Classification

Detected problems are classified into four severity levels:

| Severity | Description |
|---|---|
| CRITICAL | Extremely serious problems requiring immediate attention. |
| HIGH | Serious problems that should be addressed quickly. |
| MEDIUM | Problems that can affect maintainability or reliability. |
| LOW | Minor issues and code improvement opportunities. |

Each detected issue contains relevant information such as its description, source file, location, severity, and associated analysis rule.

### 4. AI-Powered Explanations

The Google Gemini API is used to provide:

- Understandable explanations of detected issues.
- Contextual recommendations.
- Suggested approaches for resolving problems.
- A summary of the project's overall quality.

### 5. Quality Score

Each completed analysis produces a global quality score between 0 and 100.

The score is calculated using a severity-based evaluation of detected issues.

The scoring mechanism is implemented in `ScoreService`.

### 6. Analysis History

- View previous analyses.
- Track analysis status.
- Compare results across different analysis sessions.
- Access previous reports.

### 7. PDF Report Generation

Generate downloadable PDF reports containing:

- Project information.
- Analysis summary.
- Global quality score.
- Detected issues.
- Severity classification.
- AI explanations.
- Improvement recommendations.

### 8. QR Code Sharing

Generate a QR code associated with a report, allowing users to access the shared report through its corresponding URL.

### 9. Authentication and Administration

Two application roles are supported:

**Développeur (`DEVELOPPEUR`)**
- Authenticate and manage access to the application.
- Import projects.
- Launch analyses.
- View accessible projects and analysis history.
- Download reports.

**Administrateur (`ADMINISTRATEUR`)**
- Manage users and user accounts.
- Supervise platform activity and analysis operations.

---

## Technologies

### Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Next.js 15 |
| UI Library | React 19 |
| Language | TypeScript |
| Styling | Tailwind CSS |
| Backend | Java 17 |
| Enterprise Framework | Jakarta EE 10 |
| Web Technologies | Servlets, JAX-RS |
| Business Components | EJB |
| Architecture | MVC + Three-Tier Architecture |
| Database | PostgreSQL 16+ |
| Persistence | JPA |
| Application Server | WildFly |
| Static Analysis | PMD |
| Bug Detection | SpotBugs |
| Artificial Intelligence | Google Gemini API |
| PDF Generation | OpenPDF |
| QR Code Generation | ZXing |
| Build Tool | Maven |
| Version Control | Git |
| Repository Hosting | GitHub |

### Development Tools

- IntelliJ IDEA
- Visual Studio Code
- pgAdmin
- Postman
- Git and GitHub
- WildFly Application Server

---

## System Architecture

CodeInsight AI follows an MVC-based architecture organized into three main layers.

### 1. Presentation Layer

Implemented using Next.js, React, TypeScript, and Tailwind CSS.

Responsibilities:

- Display application pages and components.
- Handle user interactions.
- Manage authentication state.
- Display projects and analysis results.
- Communicate with the backend through HTTP requests.

### 2. Business Logic Layer

Implemented using Java 17 and Jakarta EE 10.

Responsibilities:

- Authentication and authorization.
- Project import and validation.
- Static analysis execution.
- AI integration.
- Quality score calculation.
- Analysis management.
- PDF and QR code generation.

### 3. Data Access Layer

Implemented using JPA and PostgreSQL.

Responsibilities:

- Persist application entities.
- Manage relationships between entities.
- Execute database operations.
- Retrieve project and analysis history.

### Architecture Diagram

```text
                  USER
                    |
                    v
          +---------------------+
          |   Next.js Frontend  |
          |  React / TypeScript |
          +---------------------+
                    |
                    | HTTP / JSON
                    | /api/*
                    v
          +---------------------+
          |   Next.js API Proxy |
          +---------------------+
                    |
                    v
          +---------------------+
          |   WildFly Server    |
          |                     |
          |  Jakarta EE 10      |
          |                     |
          |  +---------------+  |
          |  | Controllers   |  |
          |  | Servlets      |  |
          |  | JAX-RS         |  |
          |  +---------------+  |
          |         |           |
          |  +---------------+  |
          |  | Services      |  |
          |  |               |  |
          |  | Auth          |  |
          |  | Analysis      |  |
          |  | Static        |  |
          |  | Gemini AI     |  |
          |  | Score         |  |
          |  | Reports       |  |
          |  +---------------+  |
          |         |           |
          |  +---------------+  |
          |  | DAO / JPA     |  |
          |  +---------------+  |
          +---------------------+
                    |
             +------+------+
             |             |
             v             v
        +---------+   +-------------+
        | PostgreSQL | | External APIs|
        | Database|   | PMD /        |
        +---------+   | SpotBugs /   |
                      | Gemini       |
                      +-------------+
```

---

## Project Structure

Local development uses two sibling workspaces:

- `codeinsight-backend`: Java/Jakarta EE backend.
- `codeinsight-frontend`: Next.js frontend.

### Repository Layout

```text
codeinsight-backend/
│
├── pom.xml
├── README.md
├── .gitignore
│
└── src/
    ├── main/
    │   ├── java/com/codeinsight/
    │   │   │
    │   │   ├── model/
    │   │   │   ├── Utilisateur.java
    │   │   │   ├── Projet.java
    │   │   │   ├── Analyse.java
    │   │   │   ├── ProblemeDetecte.java
    │   │   │   ├── Rapport.java
    │   │   │   └── enums/
    │   │   │       ├── Role.java
    │   │   │       ├── StatusAnalyse.java
    │   │   │       └── Gravite.java
    │   │   │
    │   │   ├── dao/
    │   │   │   ├── GenericDao.java
    │   │   │   ├── UtilisateurDao.java
    │   │   │   ├── ProjetDao.java
    │   │   │   ├── AnalyseDao.java
    │   │   │   ├── ProblemeDetecteDao.java
    │   │   │   └── RapportDao.java
    │   │   │
    │   │   ├── service/
    │   │   │   ├── AuthService.java
    │   │   │   ├── ProjetService.java
    │   │   │   ├── AnalyseJobService.java
    │   │   │   ├── StaticAnalysisService.java
    │   │   │   ├── GeminiService.java
    │   │   │   ├── ScoreService.java
    │   │   │   ├── AnalyseService.java
    │   │   │   └── RapportService.java
    │   │   │
    │   │   ├── api/
    │   │   │   ├── AuthResource.java
    │   │   │   ├── ProjetResource.java
    │   │   │   ├── AnalyseResource.java
    │   │   │   └── AdminResource.java
    │   │   │
    │   │   ├── controller/
    │   │   │   ├── LoginServlet.java
    │   │   │   ├── LogoutServlet.java
    │   │   │   ├── ProjetServlet.java
    │   │   │   ├── ImportProjetServlet.java
    │   │   │   ├── AnalyseServlet.java
    │   │   │   ├── RapportServlet.java
    │   │   │   └── AdminUtilisateursServlet.java
    │   │   │
    │   │   ├── filter/
    │   │   │   └── AuthFilter.java
    │   │   │
    │   │   └── util/
    │   │       ├── PasswordUtil.java
    │   │       └── AppConfig.java
    │   │
    │   ├── resources/
    │   │   └── META-INF/
    │   │       └── persistence.xml
    │   │
    │   └── webapp/
    │       ├── index.jsp
    │       ├── assets/
    │       │   ├── css/style.css
    │       │   └── js/app.js
    │       └── WEB-INF/
    │           └── views/
    │               ├── login.jsp
    │               ├── projets.jsp
    │               ├── import.jsp
    │               ├── analyse.jsp
    │               └── admin/
    │                   └── utilisateurs.jsp
    │
    └── test/
        └── java/com/codeinsight/service/
            └── ScoreServiceTest.java


codeinsight-frontend/
│
├── package.json
├── next.config.mjs
├── tailwind.config.ts
├── postcss.config.mjs
├── tsconfig.json
├── .env.example
├── .gitignore
│
└── src/
    ├── app/
    │   ├── layout.tsx
    │   ├── globals.css
    │   ├── page.tsx
    │   ├── login/
    │   │   └── page.tsx
    │   └── (app)/
    │       ├── layout.tsx
    │       ├── projets/
    │       │   ├── page.tsx
    │       │   ├── nouveau/
    │       │   │   └── page.tsx
    │       │   └── [id]/
    │       │       └── page.tsx
    │       ├── analyses/
    │       │   └── [id]/
    │       │       └── page.tsx
    │       └── admin/
    │           └── utilisateurs/
    │               └── page.tsx
    │
    ├── components/
    │   ├── Navbar.tsx
    │   ├── ScoreGauge.tsx
    │   ├── Badges.tsx
    │   └── ui.tsx
    │
    └── lib/
        ├── api.ts
        ├── types.ts
        └── format.ts
```

---

## Domain Model

The application uses five main entities.

| Entity | Description |
|---|---|
| `Utilisateur` | Represents an authenticated application user. |
| `Projet` | Represents an imported Java/Jakarta EE project. |
| `Analyse` | Represents an analysis execution associated with a project. |
| `ProblemeDetecte` | Represents an issue detected during an analysis. |
| `Rapport` | Represents the PDF report generated from an analysis. |

### Entity Relationships

```text
Utilisateur
    |
    | 1
    |
    | 0..*
    v
  Projet
    |
    | 1
    |
    | 0..*
    v
  Analyse
    |
    | 1
    |
    | 0..*
    v
ProblemeDetecte

Analyse
    |
    | 1
    |
    | 0..1
    v
 Rapport
```

### Enumerations

**Role**

- `ADMINISTRATEUR`
- `DEVELOPPEUR`

**StatusAnalyse**

- `EN_ATTENTE`
- `EN_COURS`
- `TERMINEE`
- `ECHEC`

**Gravite**

- `CRITIQUE`
- `HAUTE`
- `MOYENNE`
- `FAIBLE`

---

## Business Rules

The application follows these main business rules:

1. Only supported Java/Jakarta EE projects can be imported and analyzed.
2. Imported projects must pass ZIP format and project structure validation.
3. Every project belongs to a user.
4. Every analysis belongs to an existing project.
5. An analysis must be completed successfully before its report can be generated.
6. A developer can only access projects and analyses they are authorized to access.
7. Administrators can manage application users.
8. Each detected problem belongs to an analysis.
9. Each analysis can have at most one associated report.
10. Analysis status must reflect its execution state.

---

## Getting Started

Follow the instructions below to configure and run the application locally.

### Prerequisites

Make sure the following tools are installed:

| Requirement | Version |
|---|---|
| Java Development Kit | 17 or later |
| Apache Maven | 3.9 or later |
| PostgreSQL | 16 or later |
| WildFly | Jakarta EE 10 compatible version |
| Node.js | 20 or later |
| npm | Compatible with Node.js |
| Git | Latest stable version |

You also need a valid Google Gemini API key.

### 1. Open the Backend and Frontend Workspaces

For local development, keep both workspaces available as siblings (or adjust
the commands below to their actual locations):

```text
IdeaProjects/
├── codeinsight-backend/
└── codeinsight-frontend/
```

### 2. Configure the Database

Create the PostgreSQL database:

```sql
CREATE DATABASE codeinsight_db;
```

Create a dedicated database user:

```sql
CREATE USER codeinsight_user WITH PASSWORD 'your_secure_password';
GRANT ALL PRIVILEGES ON DATABASE codeinsight_db TO codeinsight_user;

\c codeinsight_db
GRANT ALL ON SCHEMA public TO codeinsight_user;
ALTER SCHEMA public OWNER TO codeinsight_user;
```

### 3. Configure WildFly

Start WildFly:

```bash
cd $WILDFLY_HOME/bin

./standalone.sh -Dcodeinsight.env.file=/absolute/path/to/codeinsight-backend/.env
```

Configure a PostgreSQL datasource named:

```text
java:/jdbc/GestionEtudiantsDS
```

The datasource must use:

- Database: `codeinsight_db`
- Username: `codeinsight_user`
- Password: Your configured database password
- JDBC driver: PostgreSQL JDBC
- JDBC URL: `jdbc:postgresql://localhost:5432/codeinsight_db`

Ensure the PostgreSQL JDBC driver is installed and registered in WildFly.

The datasource configuration must match the JNDI name declared in `persistence.xml`.

### 4. Configure the Gemini API

Obtain an API key from Google AI Studio:

https://aistudio.google.com/apikey

Set the environment variable:

```bash
export GEMINI_API_KEY="your_gemini_api_key"
```

You can also create a `.env` file in the backend project root:

```env
GEMINI_API_KEY=your_gemini_api_key
GEMINI_MODEL=gemini-2.5-flash
POSTGRESQL_JDBC_URL=jdbc:postgresql://localhost:5432/codeinsight_db
POSTGRESQL_USER=codeinsight_user
POSTGRESQL_PASSWORD=your_secure_password
WILDFLY_URL=http://localhost:8080/codeinsight-ai
```

The backend loads `.env` automatically. Real process environment variables
and Java system properties take precedence over `.env`. Use
`-Dcodeinsight.env.file=/absolute/path/to/.env` to load a file from another
location.

Do not commit API keys or other secrets to GitHub.

For persistent configuration, use a secure environment configuration mechanism supported by your deployment environment.

### 5. Build the Backend

From the backend project root, build the project:

```bash
mvn clean package
```

After a successful build, Maven generates:

```text
target/codeinsight-ai.war
```

Deploy the WAR file to WildFly:

```bash
cp target/codeinsight-ai.war \
   $WILDFLY_HOME/standalone/deployments/
```

The backend should be accessible at:

```text
http://localhost:8080/codeinsight-ai
```

### 6. Configure the Frontend

Navigate to the frontend directory:

```bash
cd ../codeinsight-frontend
```

Create the local environment configuration:

```bash
cp .env.example .env.local
```

Configure the backend URL in `.env.local`:

```env
BACKEND_URL=http://localhost:8080/codeinsight-ai
```

Install dependencies:

```bash
npm install
```

### 7. Start the Frontend

Run the development server:

```bash
npm run dev
```

Open your browser:

```text
http://localhost:3000
```

The Next.js application communicates with the backend through its `/api/*` proxy.

This approach avoids requiring a separate CORS configuration and allows the backend session cookie to be preserved through the proxy.

---

## Configuration

### Backend Configuration

The following settings must be configured:

| Variable / Setting | Description |
|---|---|
| `GEMINI_API_KEY` | Google Gemini API key. |
| Datasource JNDI | `java:/jdbc/GestionEtudiantsDS`. |
| Database URL | PostgreSQL database connection URL. |
| Database username | PostgreSQL application username. |
| Database password | PostgreSQL application password. |
| `GITHUB_*` | Optional GitHub import settings; see the [Backend Guide](docs/BACKEND_GUIDE.md#github-repository-import). |

### Frontend Configuration

`.env.example`:

```env
BACKEND_URL=http://localhost:8080/codeinsight-ai
```

The backend URL is used by the Next.js proxy to forward API requests to WildFly.

### Deployment Environment Files

Keep each project's `.env` file out of version control and enter real secrets only
in the deployment environment. The frontend `.env` configures `BACKEND_URL` and
`PUBLIC_APP_URL`; set `PUBLIC_APP_URL` to the externally reachable frontend
origin before generating QR codes intended for other users.

The backend reads `.env` through `AppConfig` only when it is in the JVM working
directory, or when WildFly is started with
`-Dcodeinsight.env.file=/absolute/path/to/codeinsight-backend-main/.env`.
Environment variables and Java system properties take precedence. PostgreSQL
connectivity for the application itself is configured separately in WildFly as
the `java:/jdbc/GestionEtudiantsDS` datasource; `POSTGRESQL_*` in `.env` is for
optional integration tests and does not configure that datasource.

---

## Frontend-to-Backend Connection

The Next.js frontend connects to WildFly through a same-origin `/api` rewrite.
Set `BACKEND_URL` in the frontend's `.env.local`:

```env
BACKEND_URL=http://localhost:8080/codeinsight-ai
```

`next.config.mjs` forwards `/api/:path*` to
`${BACKEND_URL}/api/:path*`. Frontend components should call relative `/api`
routes through the shared API client, which includes session credentials.
This avoids direct browser-to-WildFly CORS requests. Keep Gemini and database
secrets in backend/WildFly configuration, never in the frontend.

`POST /api/projets/{id}/analyses` is asynchronous: it returns `202 Accepted`
with an analysis ID in `EN_ATTENTE` and a `Location` URL. Poll
`GET /api/analyses/{id}` until the status is `TERMINEE` or `ECHEC`. The backend
analysis response nests project details under `projet`; keep frontend types
aligned with that shape. See the [Backend Guide](docs/BACKEND_GUIDE.md#frontend-connection-contract)
for request examples, session handling, and response details.

---

## API Documentation

The frontend communicates with the backend through a REST-style API.

All endpoints are accessed through the Next.js `/api` proxy.

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/login` | Authenticate a user. |
| POST | `/api/auth/logout` | Log out the current user. |
| GET | `/api/auth/me` | Retrieve the authenticated user. |

Browser account registration is available at `/register`. Newly registered
accounts receive the `DEVELOPPEUR` role.

### Projects

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/projets` | Retrieve accessible projects. |
| POST | `/api/projets` | Import a project. |
| POST | `/api/projets/github` | Import a GitHub repository and queue its analysis; returns `202 Accepted`. |
| GET | `/api/projets/{id}` | Retrieve project details. |
| GET | `/api/projets/{id}/analyses` | Retrieve project analysis history. |
| POST | `/api/projets/{id}/analyses` | Queue an analysis; returns `202 Accepted` and a `Location` URL to poll. |

**Project import request**

The import endpoint accepts `multipart/form-data`:

| Field | Type | Description |
|---|---|---|
| `nom` | String | Project name. |
| `archive` | File | Project ZIP archive. |

Example:

```bash
curl -b cookies.txt -c cookies.txt \
  -F "nom=My Java Project" \
  -F "archive=@project.zip" \
  http://localhost:8080/codeinsight-ai/api/projets
```

### Analysis

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/analyses/{id}` | Retrieve analysis results, score, issues, and AI summary. |
| GET | `/api/analyses/{id}/rapport.pdf` | Download the analysis PDF report. |
| GET | `/api/analyses/{id}/qr.png` | Retrieve the report QR code. |

### Administration

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/admin/dashboard` | Platform activity totals, analysis status counts, and up to five recent failures. |
| GET | `/api/admin/utilisateurs` | List application users. |
| DELETE | `/api/admin/utilisateurs/{id}` | Delete a user. |

Administrative endpoints require the `ADMINISTRATEUR` role.
Administrators can also open the backend-rendered supervision page at
`/admin`, which links to `/admin/utilisateurs` for user management.

---

## Analysis Workflow

The analysis process follows these main steps:

```text
        Project ZIP Upload
                |
                v
       Archive Validation
                |
                v
       Project Extraction
                |
                v
       Static Code Analysis
                |
          +-----+-----+
          |           |
          v           v
         PMD       SpotBugs
          |           |
          +-----+-----+
                |
                v
       Issue Aggregation
                |
                v
       Severity Classification
                |
                v
         Gemini AI Analysis
                |
                v
        Quality Score
                |
                v
        Save Analysis Results
                |
                v
          PDF Generation
                |
                v
          QR Code Sharing
```

### Analysis Status

Each analysis has one of the following statuses:

| Status | Meaning |
|---|---|
| `EN_ATTENTE` | Analysis is waiting to start. |
| `EN_COURS` | Analysis is currently running. |
| `TERMINEE` | Analysis completed successfully. |
| `ECHEC` | Analysis failed. |

---

## Security

Security is an important part of CodeInsight AI.

The application implements or plans the following security mechanisms:

- User authentication.
- Role-based authorization.
- Session-based authentication.
- Password hashing.
- Protection of administrative endpoints.
- Project ownership and access validation.
- ZIP archive validation before extraction.
- Protection against ZIP path traversal.
- Secure handling of uploaded files.
- External API key protection.
- Validation of user input.

All sensitive operations must be validated on the backend. Frontend restrictions alone are not sufficient for access control.

---

## Testing

Testing is necessary to ensure the correctness, reliability, and security of the platform.

### Backend Tests

Backend testing uses JUnit.

Important test areas include:

- Quality score calculation.
- Static analysis result processing.
- Severity classification.
- Project archive validation.
- Authentication and authorization.
- Gemini response parsing.
- PDF report generation.

From the backend project root, run backend tests:

```bash
mvn test
```

### Frontend Tests

Frontend testing should cover:

- Authentication pages.
- Project management.
- ZIP import.
- Analysis result visualization.
- Error handling.
- Role-based navigation.
- Report downloads.

### Integration Tests

Integration tests should verify communication between:

- Next.js and WildFly.
- WildFly and PostgreSQL.
- Static analysis services and the analysis workflow.
- Gemini API and the backend.
- Report generation and QR code generation.

Environment-gated integration checks:

```bash
export POSTGRESQL_JDBC_URL="jdbc:postgresql://localhost:5432/codeinsight_db"
export POSTGRESQL_USER="codeinsight_user"
export POSTGRESQL_PASSWORD="your_secure_password"
export WILDFLY_URL="http://localhost:8080/codeinsight-ai"
export GEMINI_API_KEY="your_gemini_api_key"

mvn test
```

The PostgreSQL, WildFly, and Gemini tests are skipped when their
corresponding environment variables are not configured. To run the Maven-backed
known-violation detector test, set `RUN_STATIC_ANALYSIS_INTEGRATION_TESTS=true`.

The complete workflow integration test requires a dedicated existing test
account and these additional settings:

```bash
export WILDFLY_TEST_EMAIL="codeinsight-test@example.com"
export WILDFLY_TEST_PASSWORD="your_test_account_password"
mvn test
```

It logs into WildFly, uploads a generated Java project with a deliberate PMD
violation, runs analysis, then verifies persisted findings, PDF output, and QR
image output. It creates a project in the configured account; use a disposable
test account. The test is skipped unless all required settings, including
`GEMINI_API_KEY`, are configured.

---

## Project Scope

### Included in the First Version

- Java/Jakarta EE project analysis.
- ZIP project import and validation.
- PMD integration.
- SpotBugs integration.
- Issue classification.
- Gemini AI explanations.
- Quality score calculation.
- Analysis history.
- PDF report generation.
- QR code sharing.
- Authentication and role management.

### Out of Scope

The following features are not included in the first version:

- Automatic source code correction.
- Support for programming languages other than Java.
- Automatic deployment of analyzed projects.
- Runtime application analysis.
- Advanced CI/CD integration.

---

## Team and Responsibilities

This project is developed collaboratively by three Software Engineering students.

| Member | Main Responsibilities |
|---|---|
| Habbouch Sofyane | Requirements analysis, feasibility study, technology selection, analysis history, PDF reports, and QR code generation. |
| Ait Bouhdid Yasser | UML design, system architecture, static analysis integration, AI integration, and frontend development. |
| Saadi Rachid | Development environment setup, backend development, integration, testing, and maintenance. |

### Shared Responsibilities

- Backend development.
- System integration.
- Testing and validation.
- Documentation.
- Final presentation.

---

## Project Status

<details>
<summary><strong>Development progress</strong></summary>

| Component | Status |
|---|---|
| Project requirements | Defined |
| Technology selection | Defined |
| System architecture | Designed |
| Backend project structure | Implemented |
| Frontend project structure | Implemented |
| JPA entities | Implemented |
| DAO layer | Implemented |
| Authentication | Implemented; deployment verification required |
| Administration | User management and platform activity/analysis supervision implemented |
| Project import | ZIP import implemented |
| PMD integration | Implemented; scanner failures are reported |
| SpotBugs integration | Implemented; scanner failures are reported |
| Gemini API integration | Implemented; live test requires API key |
| Quality score service | Implemented and unit tested |
| Analysis workflow | Implemented; complete live workflow test is environment-gated |
| REST API resources | Implemented |
| PDF report generation | Implemented and tested |
| QR code generation | Implemented and tested |
| Automated tests | Unit and environment-gated integration tests |

</details>

The end-to-end integration test persists a generated project for its configured
test account; see the integration test instructions above.

---

## Future Improvements

Potential improvements beyond the first version include:

- Support for additional programming languages.
- Historical quality score comparisons.
- Advanced project quality metrics.
- Customizable analysis rules.
- Automatic code correction suggestions.
- CI/CD pipeline integration.
- Team-based project management.
- More detailed security analysis.
- Advanced dashboards and statistics.

---

## Academic Context

**Project:** CodeInsight AI

**Academic Year:** 2026/2027

**Program:** Software Engineering

**Institution:** ENSIASD Taroudant

**Supervisor:** Laassem Brahim

**Authors:**
- Habbouch Sofyane
- Saadi Rachid
- Ait Bouhdid Yasser

---

## License

This project is developed for academic purposes as part of the Software Engineering program at ENSIASD Taroudant.

A formal open-source license can be added if the project is intended for public distribution.

---

<p align="center">
  <strong>CodeInsight AI</strong><br/>
  Making Java Code Quality Easier to Understand.
</p>
