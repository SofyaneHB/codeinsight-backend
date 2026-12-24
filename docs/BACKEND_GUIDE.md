# CodeInsight AI Backend Guide

This guide covers local backend configuration, deployment, API usage, analysis
behavior, and backend testing. The main [README](../README.md) contains the
overall project description and architecture.

## Implemented Features

This section records the backend functionality implemented in the project.

### Accounts, authentication, and access control

- Browser registration at `/register`, with required name, normalized and
  validated email, password confirmation, duplicate-email rejection, and
  developer role assigned to new accounts.
- Passwords are stored as BCrypt hashes, not plaintext. Registration validates
  password length before hashing.
- Session-based login and logout, including session ID rotation after
  registration.
- Authentication filter protects browser pages, while REST requests are left
  to the API resources to return API-appropriate unauthorized responses.
- Project and analysis access is checked against the signed-in user's
  ownership. Administrative user management requires the administrator role.

### Project import and storage

- Project import is available both from the browser and through the REST
  multipart endpoint.
- ZIP extraction checks normalized paths to reject ZIP path traversal entries.
- Imports are associated with their owner and stored outside the deployment
  archive in the configured upload directory.
- Import validation looks for Java source and a Maven or Gradle build file.
  Analysis currently runs only for Maven projects.

### Static analysis and workflow

- The analysis workflow creates and persists an analysis record, runs PMD and
  SpotBugs, converts their XML reports into categorized findings, calculates a
  score, and saves the completed result.
- Analysis runs in a container-managed asynchronous EJB task instead of
  blocking the initiating HTTP request. New records begin as `EN_ATTENTE`,
  transition to `EN_COURS`, then finish as `TERMINEE` or `ECHEC`. The browser
  analysis page refreshes while work is pending or running.
- Analysis can locate a Maven `pom.xml` beneath a ZIP wrapper directory. It
  skips common generated or metadata directories (`target`, `.git`, `.idea`)
  and reports an error if no unambiguous Maven root exists.
- Scanner command failures, missing reports, missing Maven projects, and
  configuration errors are surfaced as failed analyses instead of being
  silently interpreted as zero findings.
- Failed analyses retain an explanatory message. Completed analyses expose
  their status, findings, score, and AI synthesis.
- Scores start at 100 and subtract 10 for each critical finding, 5 for high, 2
  for medium, and 0.5 for low, with a floor of zero.
- PMD priorities are mapped to the four application severities: priorities 1
  and 2 to high, 3 and 4 to medium, and 5 or unknown values to low. SpotBugs
  priorities 1, 2, and 3 map to high, medium, and low respectively; experimental
  or unknown priorities map to low. A tool's highest priority is not
  automatically called critical.

### Gemini, reports, and APIs

- Gemini API calls use the configured model and key, validate the API response,
  and turn returned candidate text into the analysis synthesis.
- When no static findings exist, a deterministic no-findings synthesis is
  returned without calling Gemini.
- PDF reports include the project name, score, findings, and synthesis. QR
  codes are generated as PNG images.
- REST resources cover authentication, project import/list/detail, analysis
  start/history/detail, PDF and QR retrieval, and administrator user
  operations. The endpoints validate authentication and resource ownership.

### PostgreSQL and application configuration

- PostgreSQL is the configured database; the MySQL dependency/setup was
  replaced. The PostgreSQL JDBC driver and WildFly datasource are expected.
- The analysis entity is mapped to the PostgreSQL-safe `analyses` table name.
- Analysis detail queries eagerly load the project, owner, findings, and report
  so result views can render after the persistence context closes. Fetch joins
  use strict-JPQL-compatible syntax.
- `.env` loading supports process environment variables and Java properties as
  overrides. The Gemini model, API key, test connection settings, and upload
  directory can be configured without putting secrets in source code.

### Regression and integration coverage

The test suite includes unit tests for authentication/registration, project
validation, scoring, empty Gemini results, scanner failures, nested Maven root
discovery, and report generation. Environment-gated integration tests cover
PostgreSQL, WildFly, Gemini, known PMD detection, and the complete upload to
analysis to report workflow. See [Testing](#testing) for how to enable them.

## Requirements

- Java 17 or later
- Maven 3.9 or later
- PostgreSQL 16 or later
- WildFly compatible with Jakarta EE 10
- A Google Gemini API key for AI explanations when findings are present

The analysis process also invokes Maven inside the WildFly server process.
Install Maven on the server and make the `mvn` executable available on its
`PATH`.

## Configuration

### PostgreSQL / WildFly datasource

Create a PostgreSQL database and application user, then configure a WildFly
datasource with the JNDI name:

```text
java:/jdbc/GestionEtudiantsDS
```

The JDBC URL, database name, user, and password must match the database
configuration. Install and register the PostgreSQL JDBC driver with WildFly.
The persistence unit references this datasource.

### Environment variables and `.env`

Create a `.env` file in the backend project directory:

```dotenv
GEMINI_API_KEY=replace_with_your_key
GEMINI_MODEL=gemini-2.5-flash
POSTGRESQL_JDBC_URL=jdbc:postgresql://localhost:5432/codeinsight_db
POSTGRESQL_USER=codeinsight_user
POSTGRESQL_PASSWORD=replace_with_your_password
WILDFLY_URL=http://localhost:8080/codeinsight-ai
```

The PostgreSQL and WildFly variables are used by integration tests; WildFly's
datasource credentials are configured separately in WildFly. Do not commit the
`.env` file or share its contents. Restrict its file permissions for local
development:

```bash
chmod 600 /absolute/path/to/.env
```

The backend reads environment values in this order:

1. Process environment variable
2. Java system property with the same name
3. Value from `.env`

If WildFly starts from its `bin` directory, point it to the backend `.env` file
when starting the server. For example:

```bash
cd "$WILDFLY_HOME/bin"
JAVA_OPTS="$JAVA_OPTS -Dcodeinsight.env.file=/absolute/path/to/codeinsight-backend/.env" ./standalone.sh
```

This option must be present on the WildFly JVM before the application loads
configuration. Restart WildFly after changing JVM options or the `.env` file.
The default Gemini model is `gemini-2.5-flash` when `GEMINI_MODEL` is unset.

Uploaded projects are stored below
`$WILDFLY_HOME/standalone/data/codeinsight-uploads` by default, using WildFly's
persistent `jboss.server.data.dir`. Outside WildFly, storage defaults to
`~/.codeinsight/uploads`. Override the location with the JVM property
`-Dcodeinsight.upload.dir=/absolute/path/to/uploads`. Avoid temporary
directories such as `/tmp` for persistent project uploads: if the uploaded
files disappear, the database project record remains but the project must be
re-imported before it can be analyzed again.

## Build and deploy

From the backend project root:

```bash
mvn clean package
```

Deploy `target/codeinsight-ai.war` to WildFly:

```bash
cp target/codeinsight-ai.war "$WILDFLY_HOME/standalone/deployments/"
```

The application context is normally:

```text
http://localhost:8080/codeinsight-ai
```

Create a user from the web application's `/register` page. Newly registered
accounts receive the developer role.

## Analysis behavior

1. The user uploads a ZIP archive containing Java source and a Maven build.
2. The backend extracts the archive into its configured upload directory.
3. Analysis locates the nearest Maven project root inside the extracted
   archive, including a project nested inside a wrapper folder.
4. PMD and SpotBugs are run against that Maven project.
5. The findings are saved, assigned severities, and used to calculate the
   score. Each critical finding subtracts 10 points, high subtracts 5, medium
   subtracts 2, and low subtracts 0.5; the score cannot fall below zero.
6. Gemini generates explanations when findings exist. With no findings, the
   backend uses a fixed no-findings summary and does not call Gemini.
7. The user can retrieve the saved result, download a PDF, or retrieve a QR
   code image.

The ZIP importer can recognize Gradle build files, but static analysis
currently requires a Maven `pom.xml`; Gradle-only projects are not yet supported
for analysis. Scanner or build failures mark the analysis as failed instead of
presenting it as a clean result. Analysis findings are advisory and do not
modify the uploaded source.

## REST API

The API uses the `/api` prefix under the application context. Authentication
uses the servlet session cookie.

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/auth/login` | Sign in with JSON fields `email` and `motDePasse` |
| `POST` | `/api/auth/logout` | End the current session |
| `GET` | `/api/auth/me` | Get the signed-in user |
| `GET` | `/api/projets` | List the signed-in user's projects |
| `POST` | `/api/projets` | Upload a project as multipart form data |
| `POST` | `/api/projets/github` | Import a GitHub repository and queue its analysis; returns `202 Accepted` and a `Location` URL to poll |
| `GET` | `/api/projets/{id}` | Get project details |
| `GET` | `/api/projets/{id}/analyses` | List a project's analyses |
| `POST` | `/api/projets/{id}/analyses` | Queue an analysis; returns `202 Accepted` and a `Location` URL to poll |
| `GET` | `/api/analyses/{id}` | Get analysis details, findings, and summary |
| `GET` | `/api/analyses/{id}/rapport.pdf` | Download the analysis PDF |
| `GET` | `/api/analyses/{id}/qr.png` | Download the report QR code |
| `GET` | `/api/admin/dashboard` | Platform activity totals, analysis counts by status, and up to five recent failures (administrator only) |
| `GET` | `/api/admin/utilisateurs` | List users (administrator only) |
| `DELETE` | `/api/admin/utilisateurs/{id}` | Delete a user (administrator only) |

The administrator can also visit `/admin` for a backend-rendered supervision
page and use `/admin/utilisateurs` to manage user accounts. The dashboard API
returns `nombreUtilisateurs`, `nombreProjets`, `nombreAnalyses`,
`analysesParStatut` (including zero counts), and `echecsRecents`. Each recent
failure includes the analysis ID and date, project ID and name, and recorded
failure detail. The endpoint requires an authenticated user with the
`ADMINISTRATEUR` role; unauthenticated callers receive `401`, and other roles
receive `403`.

Project upload uses multipart fields `nom` (project name) and `archive` (ZIP
file). After logging in, a basic command-line upload can use a cookie jar:

```bash
BASE_URL=http://localhost:8080/codeinsight-ai

curl -c cookies.txt -b cookies.txt \
  -H 'Content-Type: application/json' \
  -d '{"email":"developer@example.com","motDePasse":"your_password"}' \
  "$BASE_URL/api/auth/login"

curl -c cookies.txt -b cookies.txt \
  -F 'nom=My Java Project' \
  -F 'archive=@project.zip' \
  "$BASE_URL/api/projets"
```

The upload response contains the project ID. Start an analysis with
`POST /api/projets/{id}/analyses`. The response contains the new analysis in
`EN_ATTENTE` state and a `Location` header such as
`/codeinsight-ai/api/analyses/42`. Poll that URL until the status is `TERMINEE`
or `ECHEC`, then use the analysis endpoints above to view findings or retrieve
reports.

### GitHub repository import

`git` 2.31 or later must be on the `PATH` of the WildFly process.
The JSP project import page at `/projets/import` now offers both ZIP upload and
GitHub cloning. Submitting a GitHub repository validates it, queues its first
analysis, and redirects to the analysis status page.

```bash
curl -i -b cookies.txt -H 'Content-Type: application/json' \
  -d '{"url":"https://github.com/owner/repo","branche":"main"}' \
  "$BASE_URL/api/projets/github"
```

Only `url` is required. `branche` accepts a branch or tag, and `nom` defaults
to `owner/repo`. The request checks access and lists the repository files
without downloading their contents, then returns the same `202` response as
`POST /api/projets/{id}/analyses`. The analysis job makes a shallow clone in a
temporary directory and always deletes it when the scanners finish. Starting
another analysis of the project clones the repository again.

Errors contain `error` (message) and `code`:

| HTTP | `code` |
|---|---|
| `400` | `URL_INVALIDE`, `REFERENCE_INVALIDE`, `PROJET_INVALIDE` (not a Java project) |
| `404` | `DEPOT_INACCESSIBLE` (missing or private), `REFERENCE_INTROUVABLE` |
| `413` | `DEPOT_TROP_VOLUMINEUX` |
| `500` | `GIT_INDISPONIBLE` |
| `502` | `AUTHENTIFICATION_REFUSEE` (server token rejected), `CLONAGE_ECHOUE` |
| `504` | `DELAI_DEPASSE` |

A failure after the `202` response is reported as an `ECHEC` analysis.

| Variable | Default | Purpose |
|---|---|---|
| `GITHUB_CLONE_TOKEN` | none | Read-only token for private repositories |
| `GITHUB_TEMP_DIR` | `codeinsight-github` in the JVM temporary directory | Parent of the temporary clones |
| `GITHUB_CLONE_TIMEOUT_SECONDS` | `60` | Time limit for each git command |
| `GITHUB_MAX_SIZE_MB` | `200` | Disk limit while cloning, including `.git` |
| `GITHUB_MAX_FILES` | `20000` | File count limit |

Every signed-in user can analyze any repository that `GITHUB_CLONE_TOKEN` can
read. Use a fine-grained token limited to the intended repositories. Analysis
runs the project's Maven build on the server, so allow only trusted users or
isolate the server.

## Frontend connection contract

The Next.js frontend should call the backend through its same-origin `/api`
proxy, not by calling WildFly directly from browser code. In
`codeinsight-frontend/.env.local`, configure:

```dotenv
BACKEND_URL=http://localhost:8080/codeinsight-ai
```

The frontend's `next.config.mjs` forwards `/api/:path*` to
`${BACKEND_URL}/api/:path*`. Restart Next.js after changing this value. This
keeps browser requests same-origin and avoids requiring browser-side CORS
configuration. Do not put `GEMINI_API_KEY` in frontend configuration.

Use the shared `src/lib/api.ts` client with paths relative to `/api`:

```ts
await api.post<Utilisateur>("/auth/login", { email, motDePasse });
const user = await api.get<Utilisateur>("/auth/me");

const form = new FormData();
form.append("nom", projectName);
form.append("archive", zipFile);
const project = await api.upload<Projet>("/projets", form);
```

The client includes browser credentials. Do not manually set
`Content-Type: multipart/form-data`; the browser must add the boundary for
`FormData`. After a successful login, verify `/api/auth/me` returns `200`;
`401` means the session cookie was not sent, the session expired, or the user
is not signed in. Authenticated requests without a session return `401`, and
requests for another user's project or analysis return `403`.

Starting an analysis is asynchronous. `POST /api/projets/{id}/analyses`
returns `202 Accepted` immediately with an analysis object containing its `id`
and initial `EN_ATTENTE` status, plus a `Location` header for the detail URL.
Poll `GET /api/analyses/{id}` until the status is `TERMINEE` or `ECHEC`; the
frontend currently refreshes the analysis page while it is pending or running.
Only show score, findings, PDF, and QR output after `TERMINEE`.

The backend analysis response currently embeds project information under
`projet` (for example `projet.id` and `projet.nom`); it does not return flat
`projetId` / `projetNom` fields. Keep the frontend `Analyse` type and project
link rendering aligned with this wire shape. Error responses commonly use an
`error` JSON field; the frontend API helper should display that field alongside
`message` and `erreur`.

## Testing

Run unit tests and any configured environment-backed checks:

```bash
mvn test
```

Connectivity tests use the configured PostgreSQL connection, `WILDFLY_URL`,
and `GEMINI_API_KEY`; they are skipped when their required configuration is
absent.

To run PMD against a generated Java project with a known violation:

```bash
RUN_STATIC_ANALYSIS_INTEGRATION_TESTS=true mvn -Dtest=StaticAnalysisDetectionIntegrationTest test
```

The full import-to-analysis-to-report workflow test requires a disposable
WildFly test account:

```bash
WILDFLY_TEST_EMAIL=codeinsight-test@example.com \
WILDFLY_TEST_PASSWORD=your_test_account_password \
mvn -Dtest=CompleteAnalysisWorkflowIntegrationTest test
```

It also requires `WILDFLY_URL` and `GEMINI_API_KEY`. The test creates a project
under that account and verifies import, analysis findings, persisted analysis,
PDF generation, and QR output. Use a disposable account because the test
project remains stored.

## Troubleshooting

| Symptom | Check |
|---|---|
| `GEMINI_API_KEY n'est pas configure` | Confirm the key is non-empty and that WildFly was started with the correct `-Dcodeinsight.env.file=...` option; restart the server. |
| `Aucun pom.xml Maven trouve` | Ensure the ZIP contains a Maven `pom.xml`. A wrapper directory is supported; Gradle-only projects are not. |
| `Les sources importees ne sont plus disponibles` | The database record points to missing uploaded files. Re-import the project; new imports are stored in WildFly's persistent data directory by default. |
| Scanner reports a Maven/plugin error | Run `mvn` as the WildFly operating-system user and confirm it can access the project directory and Maven repositories. |
| Analysis status is `ECHEC` | Read the synthesis for the reported cause and check the WildFly server log for the full exception. |
| API returns `401` | Sign in first and send the returned session cookie with subsequent requests. |
