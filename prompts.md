# IssueFlow – AI Interaction Log

## Model Used
**Claude Sonnet 4.6** (`claude-sonnet-4-6`) via **Claude Code CLI** (v2.1.146)

---

## Instruction Files & Skills Used

| Artifact | Purpose |
|---|---|
| `CLAUDE.md` | Main project instruction file — business rules, API contract, phase order, working method |
| `MEMORY.md` | Persistent memory across sessions — stores feedback and conventions so they survive context resets |
| `/plan` skill | Claude Code plan mode — used before every step to review the design before writing code |
| `src/test/resources/application.yaml` | Separate test config using H2 in-memory DB, isolated from PostgreSQL |

---

## Session Setup

**Prompt 1**
> read all the project files before we start — pom.xml, compose.yml, README.md, application.yaml. understand the stack and what already exists

**Prompt 2**
> also read TDP_issueflow_requirements.pdf and tell me if theres anything there thats not in README.md or conflicts with it

**Prompt 3**
> heres how we're going to work: one phase at a time, in order. we finish a phase, verify it works, then move on

**Prompt 4**
> also — every time we finish something, we restart the app and actually test it. I don't want to build a lot of features and then not know where something broke

**Prompt 5**
> create a CLAUDE.md file that documents everything we need to remember across sessions — project overview, tech stack, full feature list in order, all the business rules, and the database connection details

---

## Phase 1 – Core Domain (Users, Projects, Tickets)

**Prompt 6**
> `/plan Phase 1` — design the entities, DTOs, services and controllers before we write anything. make sure everything matches README.md exactly, especially field names in the responses

**Prompt 7**
> I see CSV export/import in the README. is that part of Phase 1 or do we do it later?

**Prompt 8**
> phase 1 is working. now explain the architecture to me — why DTOs are separate from entities, how JPA derives queries from method names, what @PrePersist does, why LAZY fetching

**Prompt 9**
> there's a lot I don't understand. can you go back to basics — what a DTO actually is and why we need it, the difference between @RestController and @Controller, why @Service and @Repository exist, and how @RequiredArgsConstructor works

---

## Phase 2 – Comments & Audit Log

**Prompt 10**
> `/plan Phase 2` — comments and audit log. comments need a ticket, author, content, optimistic locking, createdAt. audit log is append-only and needs to capture every state-changing action. show how it all fits together

**Prompt 11**
> lets do step 4 first, then add audit logging after — easier to debug one thing at a time

**Prompt 12**
> I'm looking at README.md and the comment delete path should be DELETE /tickets/:ticketId/comments/:commentId. is that what we have? going forward always check README.md before finalising any endpoint

**Prompt 13**
> explain the audit log to me — why append-only, what the difference between AuditActor.USER and AuditActor.SYSTEM is, and how the dynamic filtering works without writing a separate query for every combination

---

## Phase 3 – JWT Authentication

**Prompt 14**
> `/plan Phase 3` — full JWT setup. login endpoint, a filter that validates the token on every request, logout that actually invalidates it, and everything protected except /auth/login. check README.md for the exact paths and response fields

**Prompt 15**
> add this as a permanent rule — always check README.md for the exact endpoint path, method, and response shape before implementing anything. I want exact matches, not approximations

**Prompt 16**
> old process is still on 8080. kill it, restart, then test: login returns a token, the token works, an invalid token gets 401, logout invalidates the token

**Prompt 17**
> explain what actually happens on a request with JWT active — from when the request arrives to when the controller runs. I want to understand the filter, how the userId gets into the SecurityContext, and how SecurityUtils.getCurrentUserId() retrieves it later

---

## Phase 4 – Extended Features (Dependencies, Attachments, CSV)

**Prompt 18**
> `/plan Phase 4 Step 7` — ticket dependencies. a ticket can be blocked by another ticket in the same project. can't block itself, can't add the same dependency twice. and a ticket can't move to DONE if it still has unresolved blockers

**Prompt 19**
> explain the dependency design — why TicketDependency is its own entity and not just @ManyToMany, and how the blocker check works when someone tries to close a ticket

**Prompt 20**
> `/plan Phase 4 Step 8` — file attachments. max 10MB, only image/png, image/jpeg, application/pdf, text/plain. files stored on disk with a UUID prefix. deleting an attachment should remove both the DB record and the file

**Prompt 21**
> why UUID prefix instead of the original filename? and why store the full path in the DB?

**Prompt 22**
> `/plan Phase 4 Step 9` — CSV export and import. export streams tickets for a project to a CSV file. import reads a CSV row by row, creates tickets, keeps going even if some rows fail, and returns how many were created vs failed

**Prompt 23**
> does Apache Commons CSV handle field values that contain commas or quotes? for example a ticket title like "Fix bug, urgent". I need this to work correctly

**Prompt 24**
> update prompts.md with the phase 4 prompts

---

## Phase 5 – Advanced Features (Soft Delete, @Mentions, Auto-Escalation, Auto-Assignment)

**Prompt 25**
> `/plan Phase 5 Step 10` — soft delete for tickets and projects. delete should flip a flag, not remove the row. standard GETs should hide deleted records. deleted records and restore should be ADMIN only

**Prompt 26**
> explain the soft delete — why a boolean flag, how Spring Data filters with isDeletedFalse in the method name, and why the admin check is in the service layer

**Prompt 27**
> `/plan Phase 5 Step 11` — @mention in comments. parse @username from content, store each mention, case-insensitive lookup. on update, replace old mentions. add a paginated endpoint to get all comments where a user was mentioned

**Prompt 28**
> explain how the mention parsing works and why CommentMention is a separate entity. also explain the pagination — I'm confused about the 1-based vs 0-based page difference between the API and Spring

**Prompt 29**
> `/plan Phase 5 Step 12` — auto-escalation. background job that runs on a schedule, finds overdue tickets, bumps their priority one level. CRITICAL stays CRITICAL but gets marked as overdue. each escalation should be logged with actor=SYSTEM. also — does adding a new value to the AuditAction enum update the PostgreSQL CHECK constraint automatically?

**Prompt 30**
> explain the scheduler setup and confirm my understanding about the Hibernate CHECK constraint — we need to manually ALTER TABLE every time we add a new enum value, right?

**Prompt 31**
> `/plan Phase 5 Step 13` — auto-assignment. when creating a ticket with no assigneeId, assign it to the developer with the fewest open tickets in the project. tie-break: oldest registered user. no developers = leave it null, no error. log it as AUTO_ASSIGN with actor=SYSTEM

**Prompt 32**
> explain how the query finds the least-loaded developer without loading everyone into memory, and why we only log AUTO_ASSIGN when a developer was actually found

---

## Cross-Phase Compliance Audit

**Prompt 33**
> before phase 6 — do a full audit against CLAUDE.md and the PDF. check every endpoint against README.md and flag anything missing or wrong. go phase by phase

**Prompt 34**
> the audit found that findTicketOrThrow() in CommentService, AttachmentService, and TicketDependencyService doesn't check isDeleted — so you can still operate on soft-deleted tickets. CsvService has the same gap. and ProjectResponse has a createdAt field that's not in the README. fix all of these

---

## Phase 6 – Tests & Documentation

**Prompt 35**
> `/plan Phase 6 Step 14` — test suite using Spring Boot Test + H2, no real database needed. cover all key behaviors across every phase. use a shared base class that cleans the database before each test and generates JWT tokens directly so we don't need to go through the login endpoint

**Prompt 36**
> the tests so far cover phase 5 but I'm missing the basics — CRUD, validation, dependencies, CSV, attachments. add those test classes, cover the happy path and the main error cases, and run everything. I want 0 failures before we move on

**Prompt 37**
> run mvn test and show me the results

**Prompt 38**
> write run.md with exact steps for installing dependencies, starting the database, building, running, and testing. then actually run each command to make sure it works as written

**Prompt 39**
> update prompts.md for phase 6 and clean up all the prompts so they sound natural — like I wrote them, not an AI. keep the technical substance but make it look realistic
