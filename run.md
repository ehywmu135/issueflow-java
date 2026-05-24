# IssueFlow – Run Guide

## Prerequisites

| Tool | Version | Notes |
|------|---------|-------|
| Java | 21 | JDK required |
| Maven | 3.9+ | Or use the included `mvnw` / `mvnw.cmd` wrapper |
| Docker | any recent | For running the PostgreSQL database |
| Docker Compose | V2 (bundled with Docker Desktop) | `docker compose` command |

---

## 1. Install Dependencies

All Java dependencies are managed by Maven and downloaded automatically on first build.

```bash
mvn dependency:resolve
```

Or with the Maven wrapper (no Maven installation required):

```bash
# Linux / macOS
./mvnw dependency:resolve

# Windows
mvnw.cmd dependency:resolve
```

---

## 2. Start the Database

The application requires a PostgreSQL instance. A `compose.yml` file is included at the project root.

```bash
docker compose up -d
```

This starts a PostgreSQL container with:

| Setting  | Value      |
|----------|------------|
| Host     | `localhost` |
| Port     | `5432`     |
| Database | `issueflow` |
| Username | `issueflow` |
| Password | `issueflow` |

To stop the database:

```bash
docker compose down
```

To stop and wipe all data:

```bash
docker compose down -v
```

> **Note:** Hibernate manages the schema automatically (`ddl-auto=update`). No manual SQL migration is needed on first start. Tables are created on application startup.

---

## 3. Build the Project

Compile and package the application (skipping tests):

```bash
mvn clean package -DskipTests
```

The compiled JAR is placed at:

```
target/issueflow-0.0.1-SNAPSHOT.jar
```

---

## 4. Run the Application

### Option A — Maven (recommended during development)

```bash
mvn spring-boot:run
```

### Option B — JAR

```bash
java -jar target/issueflow-0.0.1-SNAPSHOT.jar
```

The application starts on **http://localhost:8080**.

> **First-time startup:** Hibernate will create all tables automatically. No seed data is loaded by default.

### Verify the application is running

```bash
curl -s http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret"}' 
```

Expected response with a valid user: `{"accessToken":"...","expiresIn":3600}`

### Stopping the application

Press `Ctrl+C` in the terminal, or find and kill the process:

```bash
# Find the PID
netstat -ano | findstr :8080     # Windows
lsof -ti:8080                    # Linux / macOS

# Kill it
taskkill /PID <pid> /F           # Windows
kill <pid>                       # Linux / macOS
```

---

## 5. Run the Tests

Tests use an **H2 in-memory database** and do not require Docker or any running application instance.

### Run all tests

```bash
mvn test
```

### Run a specific test class

```bash
mvn test -Dtest=TicketStatusLifecycleTest
mvn test -Dtest=AutoAssignmentTest
```

### Run a specific test method

```bash
mvn test -Dtest=TicketStatusLifecycleTest#forwardTransitionAllowed
```

### Expected output

```
[INFO] Tests run: 81, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## Test Coverage Summary

| Test Class | Tests | What Is Verified |
|---|:---:|---|
| `UserTest` | 8 | User CRUD, duplicate username/email → 409, missing field → 400 |
| `ProjectTest` | 8 | Project CRUD, duplicate name → 409, ADMIN-only endpoints, workload |
| `TicketCrudTest` | 7 | Ticket CRUD, validation, filtering soft-deleted records |
| `TicketStatusLifecycleTest` | 5 | Forward-only transitions, DONE immutable, blocker blocks DONE |
| `TicketDependencyTest` | 7 | Add/remove blockers, self-block → 400, cross-project → 400, duplicate → 409 |
| `SoftDeleteTest` | 6 | Soft delete hides records, restore works, non-ADMIN restore → 403 |
| `AutoAssignmentTest` | 5 | Least-loaded DEVELOPER chosen, explicit override respected, system audit log |
| `AutoEscalationTest` | 6 | Priority escalation per cycle, CRITICAL → isOverdue, system audit log |
| `MentionTest` | 4 | @mention stored, case-insensitive, paginated retrieval, update replaces |
| `AuthTest` | 7 | Login, wrong credentials → 400, no token → 401, logout invalidates token |
| `AuditLogTest` | 5 | CREATE/UPDATE/DELETE entries logged, filter endpoint |
| `CsvTest` | 5 | Export content, import creates tickets, partial failure continues |
| `AttachmentTest` | 7 | Allowed types upload, disallowed → 400, soft-deleted ticket → 404 |
| **Total** | **81** | |

---

## Configuration Reference

All application settings live in `src/main/resources/application.yaml`:

| Property | Default | Description |
|---|---|---|
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/issueflow` | Database URL |
| `jwt.secret` | see file | Must be ≥ 32 characters |
| `jwt.expiration` | `3600` | Token lifetime in seconds |
| `attachment.upload-dir` | `uploads/attachments` | File storage directory |
| `escalation.interval-ms` | `60000` | Auto-escalation schedule interval |

Test configuration is in `src/test/resources/application.yaml` and uses an H2 in-memory database — no changes needed.
