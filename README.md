# RenoFlow

**A homeowner-reviewed renovation brief for the first contractor callback.**

A homeowner can describe a kitchen in everyday language, change the scope, leave a budget open and review the result before saving. An estimator can open the same project in a company dashboard and see the requested work in order.

> **Local prototype · fictional data only.** The current dashboard uses one configured company and has no contractor sign-in. Keep it on loopback. Do not expose it through a public URL or tunnel.

![Sample kitchen before renovation on the left and after renovation on the right](src/main/resources/static/kitchen.png)

*The studio’s built-in comparison, shown in full. Drag the divider in the app to compare the original oak cabinets with the white finish.*

**Example conversation**

> **Homeowner** — “I’d like white cabinets and a wood floor.”  
> **Homeowner** — “Actually, keep the cabinets. Just replace the floor.”

The homeowner can check that only the flooring remains on the task list before confirming the inquiry.

## A quick tour

| Homeowner | Contractor |
| --- | --- |
| Describe the renovation and answer follow-up questions. | See new inquiries, pipeline counts and completion percentage. |
| Correct a budget, replace a task or remove work from the scope. | Browse paginated requests, newest first. |
| Check the draft, give a contact method and confirm. | Open a detail drawer with contact information, scope, tasks and reference. |

The customer’s budget is free text. RenoFlow does not issue quotes, book jobs or notify a contractor automatically. The image comparison is illustrative. Selecting a photo previews it locally. Live image editing, cost overlays and 3D rendering are future work.

![Recent inquiries with fictional homeowners, scopes and budgets](docs/inquiries.png)

## How it works

```mermaid
flowchart TD
    A["Homeowner studio"] --> B["Session-scoped ChatService"]
    B --> C["Local Ollama chat and extraction"]
    C --> D["LeadMemory and editable LeadDraft"]
    D --> E{"Homeowner confirms?"}
    E -->|Edit| D
    E -->|Yes| F["Transactional InquiryService"]
    F --> G[("PostgreSQL")]
    G --> H["Company-scoped dashboard queries"]
    H --> I["Contractor dashboard"]
```

- **Intake.** The session retains up to ten conversation turns alongside structured lead memory. Task edits can be handled directly. AI extraction can omit or misclassify information, so the review is important.
- **Confirmation.** A temporary preview ID identifies a draft. The response contains a permanent project UUID. The latest identical retry in the same live session returns the saved ID. This is not durable deduplication. Separate submissions can create separate customer records.
- **Storage.** A transaction creates a customer, a project and ordered renovation tasks under a configured company. Task positions are positive and unique per project. Composite foreign keys constrain cross-company references. Authorization is a separate requirement.
- **Dashboard.** Java records expose selected fields for statistics, summaries and project details. The visible page refreshes statistics and inquiries every 30 seconds. The completion chart counts completed projects divided by all projects. The details endpoint returns contact data.

## Local setup

Development stack: Java 21, Maven 3.9, Spring Boot 3.5, Spring Data JPA, Flyway, PostgreSQL, Ollama with `qwen2.5:3b`, HTML, CSS and JavaScript. Check `pom.xml` for the pinned dependencies. Commands assume Windows PowerShell in the folder containing the POM.

### 1. Check prerequisites

```powershell
java -version
mvn -version
ollama --version
ollama pull qwen2.5:3b
ollama list
```

Use Java 21 for both Maven and IntelliJ. Start the Ollama desktop app or run `ollama serve` in a separate terminal if the local service is stopped. The model download needs network access. Local inference time depends on the computer.

### 2. Create an empty local database

For a fresh PostgreSQL 18 installation, adjust the executable path if needed.

```powershell
$psql = "C:\Program Files\PostgreSQL\18\bin\psql.exe"
& $psql -h localhost -p 5432 -U postgres -d postgres
```

Run the following once in psql. Skip creation for existing roles and databases. The password prompt keeps the password out of the SQL command.

```sql
CREATE ROLE renovateflow_user LOGIN;
\password renovateflow_user
CREATE DATABASE renovateflow OWNER renovateflow_user;
CREATE DATABASE renovateflow_test OWNER renovateflow_user;
\q
```

At startup, `DatabaseConnectionTest` verifies the exact database and role names. The internal names retain the earlier RenovateFlow spelling. The application role needs permission to create tables in the public schema. Avoid using an administrator account for the app.

### 3. Configure and run

Check these entries in `src/main/resources/application.properties`. Keep the actual password outside source control.

```properties
spring.application.name=RenoFlow
server.address=127.0.0.1
server.port=8082
spring.datasource.url=jdbc:postgresql://localhost:5432/renovateflow
spring.datasource.username=renovateflow_user
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=none
spring.jpa.open-in-view=false
spring.sql.init.mode=never
renovateflow.company-id=11111111-1111-4111-8111-111111111111
renoflow.dashboard.enabled=true
```

Enable the dashboard only on a trusted local machine for a demo. Disable it elsewhere. The flag controls the API, not direct delivery of static HTML.

In IntelliJ set `DB_PASSWORD` in the local run configuration, then launch `com.aibusiness.RenovateFlowApplication`. Alternatively, in PowerShell use the following session-only prompt. The environment value is available to child processes until cleared.

```powershell
$credential = Get-Credential -UserName 'renovateflow_user' -Message 'Local PostgreSQL password'
$env:DB_PASSWORD = $credential.GetNetworkCredential().Password
try {
    mvn spring-boot:run
} finally {
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Variable credential -ErrorAction SilentlyContinue
}
```

Spring Boot runs Flyway on startup. V1 creates companies, V2 customers, V3 projects and V4 renovation tasks. Keep applied migrations intact and add new versions for schema changes. The observed Flyway 11.7.2 build warned that PostgreSQL 18.7 exceeded its tested range. Verify compatibility before deployment.

### 4. Seed the local demo company

After the first successful startup, connect from a second terminal and run the SQL in psql.

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h localhost -U renovateflow_user -d renovateflow
```

```sql
INSERT INTO public.companies (id, name)
VALUES ('11111111-1111-4111-8111-111111111111', 'RenoFlow')
ON CONFLICT (id) DO NOTHING;
SELECT version, description, success FROM public.flyway_schema_history ORDER BY installed_rank;
```

The seeded ID must match the configuration. An empty database alone is not enough for confirmation.

## Reproduce the workflow

1. Open [the studio](http://127.0.0.1:8082/) and send “I’m Jules. My kitchen is in Warsaw. In March I want to repaint the walls and replace the cabinets. My budget is undecided.”
2. After the reply, open **Review inquiry**. Correct the scope and use `jules@example.com`. Leave phone and budget blank.
3. Confirm once and copy the returned reference. This writes a persistent demo record.
4. Open [the dashboard](http://127.0.0.1:8082/dashboard.html), refresh, select Jules and match the reference and ordered tasks.

## HTTP interface

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/health` | Application status |
| POST | `/api/chat` | Send a JSON message and receive a reply |
| POST | `/api/leads/preview` | Get a preview ID, draft and manual review flag |
| POST | `/api/leads/confirm` | Submit id, reviewed draft and confirmed=true. Returns the project id |
| GET | `/api/dashboard/stats` | Customer and project counts by status |
| GET | `/api/dashboard/inquiries?page=0&size=10` | Zero-based pages with sizes from 1 to 100 |
| GET | `/api/dashboard/projects/{projectId}` | Contact details, project and ordered tasks |

Keep the same session cookie across chat, preview and confirmation. A changed or expired preview can return 409. Invalid form data can return 400. A project outside the configured company should return 404. Treat uncertain saves carefully and check the dashboard before submitting a fresh inquiry.

## Tests

Use a dedicated **local test database**. The JPA tests use a real PostgreSQL connection. IntelliJ JUnit configurations need their own environment variables. Set `DB_PASSWORD` and `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/renovateflow_test`.

```powershell
$credential = Get-Credential -UserName 'renovateflow_user' -Message 'Local test database password'
$env:DB_PASSWORD = $credential.GetNetworkCredential().Password
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/renovateflow_test'
try {
    mvn clean test
} finally {
    Remove-Item Env:DB_PASSWORD,Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue
    Remove-Variable credential -ErrorAction SilentlyContinue
}
```

The development record reports 42 passing tests across eight separately run suites. Re-run the suite on your checkout. Compilation alone does not run tests. Coverage includes entity relationships, duplicate task positions, rollback, scoped lookups, paging, optional fields and dashboard counts. A negative test intentionally produces a unique-constraint error. Check the JUnit result.

## Source map

- `src/main/java/com/aibusiness/` — application entry point, chat controller, Ollama clients, extraction, memory and confirmation.
- `entity/`, `repository/`, `dto/`, `service/`, `controller/` under that package — persistence, projections, transactions and dashboard API.
- `src/main/resources/db/migration/` — versioned PostgreSQL schema.
- `src/main/resources/static/` — studio, dashboard, inquiry list and project drawer.
- `src/test/java/` — repository and service tests.

## Release boundaries

This snapshot has read-only contractor endpoints. The status-update service is still planned. Confirm the implementation and test concurrent edits before advertising status changes. Before handling real customers add sign-in, company membership enforcement on every request, CSRF defenses, request limits, durable idempotency, privacy and deletion controls, TLS, backups and recovery checks. Review model behavior and latency under real load. Never commit leads, contact records, IDE settings, credentials or database dumps.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| No DataSource | Reload Maven, verify JDBC/JPA and PostgreSQL driver dependencies |
| Authentication failed | Check the run configuration for the application or the specific test |
| Chat unavailable | Start Ollama and verify the model tag |
| Incorrect confirmation | Compare the project UUID with the saved row. Preview and project IDs differ |
| CSS looks stale | Rebuild resources, check the stylesheet URL and hard-refresh |
| Dashboard 404 | Verify the dashboard flag and server port |

Maintainer: Anas Abdellatif. No open-source license is granted by this README.
