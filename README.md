# DevConnect API — Lab 01 (Spring Boot)

**Group:** B  
**Starter repository:** https://github.com/ayushsharmasst/DevConnectGroupB  
**Student repository:** https://github.com/udayasri25bcs10741/DevConnect  
**Course scope:** Spring Boot through Lecture 6 (DTO section)

---

## 1. Project overview

DevConnect is a layered Spring Boot REST API for managing **developers**, **projects**, and the **skills** that connect them. This submission completes both required modules:

- **Developer module:** create, list all, get by ID, full update (PUT), partial update (PATCH), search by skill.
- **Project module:** create, list all, get by ID, full update (PUT), partial update (PATCH), search by skill, projects by developer ID.

The API follows the Group B package/entity/layer structure. Controllers accept and return DTOs only; JPA entities stay inside the service and repository layers. All data is persisted through Spring Data JPA.

A small **Skill** module (`/api/v1/skills`) was added as supporting functionality so a reviewer can create and discover skill IDs without editing the database manually. Developer and project requests reference skills by ID.

---

## 2. Technologies used

| Item | Version / choice |
|---|---|
| Language level | Java 17 (`<java.version>17</java.version>`) |
| Verified JDK | Java 27.0.1 (compiles with `--release 17`) |
| Spring Boot | 4.1.2 |
| Web | Spring MVC (`spring-boot-starter-webmvc`) |
| Persistence | Spring Data JPA + Hibernate ORM 7.4.13 |
| Database (default) | H2 2.4.240, **file-based** and persistent |
| Database (optional) | PostgreSQL (driver 42.7.14, `postgres` Spring profile) |
| Build | Maven Wrapper 3.3.4 / Maven 3.10.0 |
| JSON | Jackson (included by Spring Boot) |
| API checks | `scripts/api-checks.ps1` and `postman/DevConnect.postman_collection.json` |

Bean Validation, authentication, pagination and global exception handling are intentionally **not** part of this lab. Validation that is necessary for correct HTTP behaviour (required fields, unknown IDs, duplicate values) is performed in the service layer.

---

## 3. Project structure

```
src/main/java/com/devconnect/DevConnect/
├── controller/
│   ├── DeveloperController.java
│   ├── HealthController.java
│   ├── ProjectController.java
│   └── SkillController.java
├── dto/
│   ├── developer/   (create/update/patch requests, response, summary)
│   ├── project/     (create/update/patch requests, response)
│   └── skill/       (request, response)
├── exception/
│   ├── DuplicateResourceException.java   -> HTTP 409
│   ├── InvalidRequestException.java      -> HTTP 400
│   └── ResourceNotFoundException.java    -> HTTP 404
├── model/
│   ├── Developer.java
│   ├── Project.java
│   ├── ProjectMember.java
│   ├── Skill.java
│   ├── MemberRole.java
│   └── ProjectStatus.java
├── repository/
│   ├── DeveloperRepository.java
│   ├── ProjectRepository.java
│   └── SkillRepository.java
└── service/
    ├── DeveloperService.java
    ├── ProjectService.java
    ├── SkillService.java
    └── Impl/
        ├── DeveloperServiceImpl.java
        ├── ProjectServiceImpl.java
        ├── SkillServiceImpl.java
        └── SkillResolver.java
```

The original Group B package `com.devconnect.DevConnect` and the `service.Impl` package name were retained.

---

## 4. Database setup

### 4.1 Default: file-based H2 (works out of the box)

The default `application.properties` uses a **persistent file-based H2 database**, not an in-memory database:

```properties
spring.datasource.url=jdbc:h2:file:./data/devconnect;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

- The database file is created under `./data/` on first run.
- `ddl-auto=update` creates/updates the schema.
- Records survive application restarts.
- `./data/` and `*.mv.db` are ignored by Git.
- H2 console: `http://localhost:8080/h2-console`  
  JDBC URL: `jdbc:h2:file:./data/devconnect`, user `sa`, blank password.

No database password or credential is committed to the repository.

### 4.2 PostgreSQL profile (starter-compatible)

A PostgreSQL profile is provided in `src/main/resources/application-postgres.properties`. It reads credentials from environment variables:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/devconnect}
spring.datasource.username=${DB_USERNAME:devconnect}
spring.datasource.password=${DB_PASSWORD:}
```

Create the database and user first, for example:

```sql
CREATE USER devconnect WITH PASSWORD 'change-me';
CREATE DATABASE devconnect OWNER devconnect;
```

Then set the environment variables and start with the profile:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/devconnect"
$env:DB_USERNAME = "devconnect"
$env:DB_PASSWORD = "change-me"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

or, with the packaged jar:

```powershell
java -jar target\DevConnect-0.0.1-SNAPSHOT.jar --spring.profiles.active=postgres
```

The default H2 profile is used because it guarantees a runnable, persistent setup on a reviewer machine without requiring a separately installed database server. The PostgreSQL profile preserves the starter's original database choice.

---

## 5. Prerequisites and startup

**Prerequisites**

- JDK 17 or newer (JDK 27 was used for verification).
- No separate Maven installation is required; the Maven Wrapper is committed.
- Optional: PostgreSQL 14+ if using the `postgres` profile.

**Run from the project root (Windows PowerShell):**

```powershell
.\mvnw.cmd spring-boot:run
```

**Or build and run the jar:**

```powershell
.\mvnw.cmd clean package
java -jar target\DevConnect-0.0.1-SNAPSHOT.jar
```

The API starts on **http://localhost:8080**.

Health check:

```powershell
curl.exe http://localhost:8080/health
# Devconnect backend is LIVE and HEALTHY!!!
```

---

## 6. API endpoints

### Developer module

| Method | Path | Success | Description |
|---|---|---|---|
| POST | `/api/v1/developers` | 201 Created | Create a developer from `CreateDeveloperRequestDTO` |
| GET | `/api/v1/developers` | 200 OK | List all developers (empty list if none) |
| GET | `/api/v1/developers/{id}` | 200 OK | Get one developer; 404 if unknown |
| PUT | `/api/v1/developers/{id}` | 200 OK | Full replacement from `UpdateDeveloperRequestDTO` |
| PATCH | `/api/v1/developers/{id}` | 200 OK | Partial update from `PatchDeveloperRequestDTO` |
| GET | `/api/v1/developers/search?skill=Java` | 200 OK | Case-insensitive exact skill search (empty list if none) |

### Project module

| Method | Path | Success | Description |
|---|---|---|---|
| POST | `/api/v1/projects` | 201 Created | Create a project from `CreateProjectRequestDTO` |
| GET | `/api/v1/projects` | 200 OK | List all projects (empty list if none) |
| GET | `/api/v1/projects/{id}` | 200 OK | Get one project; 404 if unknown |
| PUT | `/api/v1/projects/{id}` | 200 OK | Full replacement from `UpdateProjectRequestDTO` |
| PATCH | `/api/v1/projects/{id}` | 200 OK | Partial update from `PatchProjectRequestDTO` |
| GET | `/api/v1/projects/search?skill=Java` | 200 OK | Case-insensitive exact tech-stack search |
| GET | `/api/v1/projects/developer/{developerId}` | 200 OK | Projects owned by the developer; 404 if developer unknown |

### Supporting skill module

| Method | Path | Success | Description |
|---|---|---|---|
| POST | `/api/v1/skills` | 201 Created | Create a skill (name must be unique, case-insensitive) |
| GET | `/api/v1/skills` | 200 OK | List all skills |
| GET | `/api/v1/skills/{id}` | 200 OK | Get one skill; 404 if unknown |

### Health

| Method | Path | Success | Description |
|---|---|---|---|
| GET | `/health` | 200 OK | Plain-text health message |
| GET | `/api/v1/status` | 200 OK | JSON service status |

---

## 7. DTO contracts

### 7.1 Developer requests

`CreateDeveloperRequestDTO` (POST) and `UpdateDeveloperRequestDTO` (PUT) contain the same client-permitted fields. IDs and timestamps are server-controlled and cannot be supplied.

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | string | Yes | Non-blank |
| `email` | string | Yes | Unique |
| `phoneNumber` | string | Yes | Unique |
| `bio` | string | Yes | Non-blank |
| `city` | string | No | Nullable |
| `yearsOfExperience` | number | Yes | Must be >= 0 |
| `gitHubUrl` | string | No | Unique when present; blank is stored as null |
| `linkedInUrl` | string | No | Unique when present; blank is stored as null |
| `skillIds` | array of long | No | IDs resolved through `SkillRepository`; omitted/empty means no skills |

`PatchDeveloperRequestDTO` contains the same fields, all optional.

**PATCH rules**

- Omitted fields stay unchanged.
- An explicit JSON `null` is mapped by Jackson to the same `null` value as an omitted field, so **`null` means "no change"**.
- `skillIds`:
  - omitted or `null` -> skill set unchanged;
  - `[]` -> clears all skills;
  - non-empty -> replaces the skill set.
- To clear a nullable URL field with PATCH, send an empty string (`""`), which is normalized to `null`.
- To clear non-nullable fields or to reset all optional fields, use PUT.

### 7.2 Developer response

`DeveloperResponseDTO`:

| Field | Type | Notes |
|---|---|---|
| `developerId` | long | Server-generated |
| `name`, `email`, `phoneNumber`, `bio`, `city` | string | Profile data |
| `yearsOfExperience` | number | |
| `gitHubUrl`, `linkedInUrl` | string | |
| `skills` | array of `SkillResponseDTO` | Bounded summaries, not entities |
| `createdAt`, `updatedAt` | ISO-8601 timestamp | Server-managed |

`SkillResponseDTO`: `skillId`, `name`, `category`.

### 7.3 Project requests

`CreateProjectRequestDTO` (POST) and `UpdateProjectRequestDTO` (PUT):

| Field | Type | Required | Notes |
|---|---|---|---|
| `title` | string | Yes | Non-blank |
| `description` | string | Yes | Non-blank |
| `status` | enum string | No | `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; defaults to `OPEN` |
| `ownerId` | long | Yes | Resolved through `DeveloperRepository`; 404 if unknown |
| `skillIds` | array of long | No | Resolved through `SkillRepository`; 400 if any ID is unknown |

`PatchProjectRequestDTO` contains the same fields, all optional. PATCH semantics are the same as for developers:

- omitted/`null` -> unchanged;
- `skillIds: []` -> clears the tech stack;
- `skillIds: [1,2]` -> replaces the tech stack;
- `status` omitted -> unchanged.

PUT is a full replacement: omitted optional fields are cleared, and a missing `status` becomes `OPEN`.

### 7.4 Project response

`ProjectResponseDTO`:

| Field | Type | Notes |
|---|---|---|
| `projectId` | long | Server-generated |
| `title`, `description` | string | |
| `status` | enum string | |
| `owner` | `DeveloperSummaryDTO` | `{ "developerId": ..., "name": ... }` |
| `skills` | array of `SkillResponseDTO` | Project tech stack |
| `createdAt`, `updatedAt` | ISO-8601 timestamp | Server-managed |

The response deliberately does **not** include `ownedProjects`, `enrolledProjects`, `members`, or any nested entity graph, so there is no recursive JSON.

### 7.5 Skill request/response

`SkillRequestDTO`: `name` (required), `category` (required).  
`SkillResponseDTO`: `skillId`, `name`, `category`.

---

## 8. Relationships and repository queries

### Entity relationships

- `Developer.skills` — `@ManyToMany` through `developer_skills`.
- `Project.owner` — `@ManyToOne` through `owner_id`.
- `Project.techStack` — `@ManyToMany` through `project_tech_stack`. The Group B starter's `Project` entity did not have a project-skill relationship, but the lab requires project skill search. This relationship was added using the same `ManyToMany` pattern as `Developer.skills`.
- `Project.members` / `ProjectMember` — retained from the starter, but no member-enrollment endpoints are required by this lab, so members are not exposed in responses.
- `Developer.ownedProjects` and `Developer.enrolledProjects` — retained as inverse relationships and excluded from JSON with `@JsonIgnore`.

### Repository methods

**DeveloperRepository**

- `findByEmail`, `findByPhoneNumber`, `findByGithubUrl`, `findByLinkedInUrl`
- `existsByEmail`, `existsByPhoneNumber`
- `findDevelopersBySkill` — JPQL:
  ```jpql
  SELECT DISTINCT d FROM Developer d JOIN d.skills s
  WHERE LOWER(s.name) = LOWER(:skillName)
  ```
  `DISTINCT` prevents duplicate developers when the join matches multiple rows.

**ProjectRepository**

- `findByOwner_DeveloperId` — derived query for projects owned by a developer.
- `findProjectsBySkill` — JPQL:
  ```jpql
  SELECT DISTINCT p FROM Project p JOIN p.techStack s
  WHERE LOWER(s.name) = LOWER(:skillName)
  ```

**SkillRepository**

- `findByNameIgnoreCase`, `existsByNameIgnoreCase`
- Inherited `findAll`, `findById`, `findAllById`, `save`.

Standard CRUD and ID lookups use `JpaRepository` methods. All joins use entity/property names, not table/column names.

---

## 9. Duplicate and conflict rules

| Resource | Rule | Result |
|---|---|---|
| Developer | Email already used by another developer | 409 Conflict |
| Developer | Phone number already used by another developer | 409 Conflict |
| Developer | GitHub URL already used by another developer | 409 Conflict |
| Developer | LinkedIn URL already used by another developer | 409 Conflict |
| Skill | Name already exists (case-insensitive) | 409 Conflict |
| Project | No unique constraint exists in the model | No project-specific 409 is generated |
| Project | Unknown owner ID | 404 Not Found |
| Project | Unknown skill ID in `skillIds` | 400 Bad Request |
| Any | Unknown path ID | 404 Not Found |
| Any | Missing required field / blank required field | 400 Bad Request |

Updates exclude the current record from duplicate checks, so saving an unchanged email/phone/URL succeeds.

---

## 10. Example requests and responses

### Create a developer

```http
POST /api/v1/developers
Content-Type: application/json

{
  "name": "Riya Sharma",
  "email": "riya@example.com",
  "phoneNumber": "9876500001",
  "bio": "Backend developer",
  "city": "Bengaluru",
  "yearsOfExperience": 3.5,
  "gitHubUrl": "https://github.com/riya",
  "linkedInUrl": "https://linkedin.com/in/riya",
  "skillIds": [1, 2]
}
```

`201 Created`:

```json
{
  "developerId": 1,
  "name": "Riya Sharma",
  "email": "riya@example.com",
  "phoneNumber": "9876500001",
  "bio": "Backend developer",
  "city": "Bengaluru",
  "yearsOfExperience": 3.5,
  "gitHubUrl": "https://github.com/riya",
  "linkedInUrl": "https://linkedin.com/in/riya",
  "skills": [
    { "skillId": 1, "name": "Java", "category": "Programming" },
    { "skillId": 2, "name": "Spring Boot", "category": "Framework" }
  ],
  "createdAt": "2026-01-01T10:00:00",
  "updatedAt": "2026-01-01T10:00:00"
}
```

### Partial update a developer

```http
PATCH /api/v1/developers/1
Content-Type: application/json

{
  "name": "Riya S. Sharma",
  "city": "Mysuru"
}
```

All omitted fields (email, phone, bio, years, skills) remain unchanged.

### Create a project

```http
POST /api/v1/projects
Content-Type: application/json

{
  "title": "DevConnect API",
  "description": "Developer and project modules",
  "status": "OPEN",
  "ownerId": 1,
  "skillIds": [1, 3]
}
```

`201 Created`:

```json
{
  "projectId": 1,
  "title": "DevConnect API",
  "description": "Developer and project modules",
  "status": "OPEN",
  "owner": { "developerId": 1, "name": "Riya S. Sharma" },
  "skills": [
    { "skillId": 1, "name": "Java", "category": "Programming" },
    { "skillId": 3, "name": "PostgreSQL", "category": "Database" }
  ],
  "createdAt": "2026-01-01T10:05:00",
  "updatedAt": "2026-01-01T10:05:00"
}
```

### Search

```http
GET /api/v1/developers/search?skill=Java
GET /api/v1/projects/search?skill=Java
GET /api/v1/projects/developer/1
```

Search is a case-insensitive exact match. A non-matching skill returns `200 OK` with `[]`.

---

## 11. Verification performed

### Build

```powershell
.\mvnw.cmd test
.\mvnw.cmd -DskipTests package
```

Results:

- `BUILD SUCCESS`
- Context test: 1 test, 0 failures/errors.
- Hibernate created/validated the schema and both JPQL queries during startup.

### HTTP checks

The application was started and `scripts/api-checks.ps1` was executed. It creates skills, a developer, and a project, then exercises every required operation.

**Final result: `PASS=71 FAIL=0`.**

Checks included:

**Developer**
- Create (201), retrieve by ID (200), list all (200).
- PUT full update (200) and verified changed fields.
- PATCH partial update (200) and verified omitted email, phone, city, years, and skills remained unchanged.
- PATCH with explicit `null` verified as "no change".
- Skill search with `Java` found the developer; `COBOL` returned an empty list.
- Duplicate email, phone, GitHub URL, and LinkedIn URL each returned 409.
- Unknown developer ID returned 404.

**Project**
- Create (201), retrieve by ID (200), list all (200).
- PUT full update (200) and verified changed title, status, and skills.
- PATCH partial update (200) and verified omitted title, status, owner, and skills remained unchanged.
- PATCH with explicit `null` verified as "no change".
- Skill search with `Spring Boot` found the project; `COBOL` returned an empty list.
- Projects by developer ID returned the owner's project.
- Unknown project ID and unknown developer ID each returned 404.
- Unknown owner ID returned 404; unknown skill ID returned 400; missing title returned 400.

**Persistence**
- The application was stopped and restarted.
- `GET /api/v1/developers/{id}` and `GET /api/v1/projects/{id}` returned `200 OK` with the same data after restart.

**Response shape**
- Developer JSON contained no `ownedProjects`, `enrolledProjects`, `members`, or password fields.
- Project JSON contained no recursive entity graph and represented the owner as a bounded summary.

### Reproducing the checks

1. Start the application.
2. Optionally run `GET /api/v1/skills` first to populate skill variables in Postman.
3. Run the PowerShell script (it is idempotent for skills and uses a timestamped developer/project identity):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\api-checks.ps1
```

4. Or import `postman/DevConnect.postman_collection.json` into Postman and run the folders in order: **Skills -> Developers -> Projects**.

The PowerShell script is the executable request checklist; the Postman collection is the same checklist in Postman form.

---

## 12. Completed functionality

- [x] Developer create, list, get by ID, PUT, PATCH, skill search.
- [x] Project create, list, get by ID, PUT, PATCH, skill search, projects by developer ID.
- [x] Request DTOs for create, full update, and partial update.
- [x] Response DTOs for single objects and lists.
- [x] No persistence entities at controller boundaries.
- [x] Server-controlled IDs and timestamps.
- [x] Related entities resolved through repositories.
- [x] Service-layer DTO/entity mapping.
- [x] JPA persistence (no in-memory stores).
- [x] Derived queries and custom JPQL with parameter binding.
- [x] `DISTINCT` used in collection-join searches.
- [x] Correct HTTP methods and status codes (200/201/400/404/409).
- [x] Duplicate rules for developer unique fields and skill names.
- [x] Persistent database (H2 file) and optional PostgreSQL profile.
- [x] README, Postman collection, and executable API check script.
- [x] Verified persistence across application restart.

---

## 13. Known limitations / notes

- **Project skill relation:** the Group B starter's `Project` entity had no project-skill relation. A `techStack` `@ManyToMany` was added because the lab requires project skill search. No existing relationship was removed.
- **Projects by developer** means projects where the developer is the **owner**. The `ProjectMember` enrollment relationship is retained in the model but has no endpoints in this lab, so enrolled (non-owner) projects are not included.
- **PATCH null handling:** a plain DTO cannot distinguish an omitted field from an explicit JSON `null`; both are `null`, so both mean "no change". Use PUT for full replacement. Optional URL fields can be cleared with PATCH by sending `""`.
- **No project duplicate 409:** the `Project` entity has no unique constraint, so no project duplicate rule was invented.
- **Bean Validation** annotations are not used. Required-field and reference checks are implemented in the service layer to keep the API behaviour predictable.
- **Authentication, pagination, and global exception handling** are outside the lab scope and are not implemented.
- The default database is **file-based H2** for portability. PostgreSQL is available through the `postgres` profile; it requires a running server and environment-variable credentials.
- H2 identity values may skip numbers after failed unique inserts; this is normal database behaviour and does not affect correctness.

---

## 14. Submission notes

- The repository contains the completed source, README, Postman collection, and executable API check script.
- No passwords or credentials are committed. The PostgreSQL profile reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from the environment.
- The default H2 database directory (`data/`) and build output (`target/`) are ignored by Git.
