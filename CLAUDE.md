# IssueFlow – Ticket Management Backend Platform

## Project Overview

IssueFlow is a RESTful backend API for a lightweight project and issue tracking platform.
Built as a TDP 2026 home assignment using the provided Spring Boot Java skeleton.

The system manages users, projects, tickets (issues), comments, audit logs, ticket dependencies,
file attachments, and bulk CSV import/export.

---

## Technologies

| Technology | Version |
|---|---|
| Java | 21 |
| Spring Boot | 3.4.2 |
| PostgreSQL | latest (via Docker) |
| Spring Data JPA (Hibernate) | managed by Spring Boot |
| Lombok | managed by Spring Boot |
| Apache Commons CSV | 1.10.0 |
| H2 | test scope only |

**Key Spring Boot starters:** `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`

---

## Database Connection

### Production (PostgreSQL via Docker Compose)
- **Host:** `localhost`
- **Port:** `5432`
- **Database:** `issueflow`
- **Username:** `issueflow`
- **Password:** `issueflow`
- **JDBC URL:** `jdbc:postgresql://localhost:5432/issueflow`
- **DDL:** `spring.jpa.hibernate.ddl-auto=update`
- **SQL init mode:** `always`

### Test (H2 in-memory)
- **JDBC URL:** `jdbc:h2:mem:db;MODE=PostgreSQL;DB_CLOSE_ON_EXIT=FALSE`
- **Username:** `sa`
- **Password:** `password`

Start the database with:
```bash
docker compose up -d
```

---

## Features to Implement (in order)

### Phase 1 – Core Domain
1. **User Management** – CRUD for users with `username`, `email`, `fullName`, `role` (ADMIN / DEVELOPER)
2. **Project Management** – CRUD for projects with `name`, `description`, `ownerId`
3. **Ticket Management** – CRUD for tickets with `title`, `description`, `status`, `priority`, `type`, `projectId`, optional `assigneeId`, optional `dueDate`

### Phase 2 – Comments & Audit
4. **Comment Management** – CRUD for comments on tickets with `content`, `authorId`
5. **Audit Log** – Append-only log of all state-changing actions, filterable GET endpoint

### Phase 3 – Authentication
6. **JWT Authentication** – `POST /auth/login`, `POST /auth/logout`, `GET /auth/me`; all endpoints protected

### Phase 4 – Extended Features
7. **Ticket Dependencies** – Blocker relationships between tickets in the same project
8. **Attachment Management** – File uploads (max 10 MB, allowed types: PNG, JPEG, PDF, plain text)
9. **CSV Export/Import** – Bulk export and import of tickets per project

### Phase 5 – Advanced Features
10. **Soft Delete** – Soft delete + restore for tickets and projects (ADMIN only)
11. **@Mention Mechanism** – Parse `@username` in comments, persist associations, paginated retrieval
12. **Auto-Escalation** – Background scheduler escalates overdue ticket priorities
13. **Auto-Assignment** – Auto-assign new tickets to least-loaded DEVELOPER in the project

### Phase 6 – Delivery
14. **Tests** – Key behavior coverage using Spring Boot Test + H2
15. **run.md** – Setup, build, run, and test instructions
16. **prompts.md** – AI interaction log with model name stated

---

## Key Business Rules

### Status Lifecycle (forward only)
```
TODO → IN_PROGRESS → IN_REVIEW → DONE
```
- Backward transitions are **not allowed**
- A ticket **cannot be updated** once its status is `DONE`
- A ticket **cannot transition to DONE** if it has unresolved blocker dependencies

### Priority Enum
`LOW` → `MEDIUM` → `HIGH` → `CRITICAL`

### Type Enum
`BUG`, `FEATURE`, `TECHNICAL`

### Role Enum
`ADMIN`, `DEVELOPER`

### Soft Delete
- Tickets and projects are **never hard-deleted** through the API
- Soft-deleted records are hidden from all standard GET responses
- Only `ADMIN` users can list soft-deleted records or restore them

### JWT Protection
- **All API endpoints** are protected by JWT
- `POST /auth/login` is the only public endpoint
- Logout invalidates the token via a server-side deny-list

### Concurrency Control
- Tickets use **optimistic locking** (`@Version`) — simultaneous updates by two users are rejected
- Comments use the same mechanism — simultaneous edits are rejected

### Audit Log
- Every state-changing action is recorded (create, update, delete, restore)
- Both **user-initiated** and **system-initiated** actions are logged
- System actions use `actor = SYSTEM` (e.g., `AUTO_ASSIGN`, `AUTO_ESCALATE`)

### Auto-Escalation Rules
- Runs on a background schedule
- Only tickets with a `dueDate` that is now in the past are evaluated
- Priority promoted one level per cycle: `LOW → MEDIUM → HIGH → CRITICAL`
- `CRITICAL` is never escalated further (idempotent)
- When CRITICAL and overdue: `isOverdue = true` (visible in all GET responses)
- A manual `PATCH` to `priority` resets `isOverdue` and restarts the escalation cycle

### Auto-Assignment Rules
- Triggered only on ticket **creation** when `assigneeId` is absent
- Assigns to the `DEVELOPER` in the project with the fewest non-DONE tickets
- Tie-break: oldest registered user first
- If no DEVELOPERs exist in the project: `assigneeId = null`, no error
- Recorded in Audit Log with `actor = SYSTEM`, `action = AUTO_ASSIGN`

### Attachment Constraints
- Max file size: **10 MB**
- Allowed MIME types: `image/png`, `image/jpeg`, `application/pdf`, `text/plain`

### Dependency Constraints
- Both tickets in a dependency must **exist** and belong to the **same project**

---

## Package Structure Convention

```
com.att.tdp.issueflow
├── controller      # REST controllers
├── service         # Business logic
├── repository      # Spring Data JPA repositories
├── entity          # JPA entities
├── dto             # Request/response DTOs
├── enums           # Status, Priority, Type, Role, etc.
├── exception       # Custom exceptions + global error handler
├── security        # JWT filter, auth config
└── scheduler       # Auto-escalation background job
```

---

## Working Method

This project is built **phase by phase** with explicit instructions per phase.
No feature is implemented ahead of schedule. Each phase is completed and reviewed before the next begins.

**IMPORTANT — API Contract:** Before implementing any endpoint, always consult `README.md` for the exact endpoint path, HTTP method, request body, and response body. The README is the authoritative API specification. Implementation must match it exactly (path, method, field names, response structure).

**IMPORTANT — prompts:** after every phase, insert only relevant prompts i gave you to prompts.md in order to show and record the main core prompts which helped build this project.


