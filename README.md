# DevConnect API

A layered Spring Boot REST API for managing developers, projects, and the skills that connect them.

[![Java](https://img.shields.io/badge/Java-17-orange)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F)](https://spring.io/projects/spring-boot)
[![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-Hibernate%207.4-59666C)](https://spring.io/projects/spring-data-jpa)
[![H2](https://img.shields.io/badge/H2-2.4.240-blue)](https://www.h2database.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-supported-336791)](https://www.postgresql.org/)
[![Maven](https://img.shields.io/badge/Maven-3.10.0-C71A36)](https://maven.apache.org/)
[![API checks](https://img.shields.io/badge/API%20checks-119%20passing-brightgreen)](#testing-and-verification)

---

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Configuration](#configuration)
- [API Reference](#api-reference)
- [Data Contracts](#data-contracts)
- [Domain Model](#domain-model)
- [Repository Queries](#repository-queries)
- [Error Handling](#error-handling)
- [Usage Examples](#usage-examples)
- [Testing and Verification](#testing-and-verification)
- [Design Notes and Limitations](#design-notes-and-limitations)
- [Academic Context](#academic-context)

---

## Overview

DevConnect is a course project that implements the **Developer** and **Project** modules of a developer-collaboration platform. It exposes a REST API backed by Spring Data JPA, with a strict separation between the HTTP layer and the persistence model.

The API is built on the Group B starter structure and retains its package layout (`com.devconnect.DevConnect`, `service.Impl`), entity model, and layered design. A small supporting **Skill** module was added so that skill IDs can be created and discovered over HTTP instead of being inserted directly into the database.

**Key characteristics**

- Controllers exchange DTOs only; JPA entities never cross the controller boundary.
- Server-managed identifiers and timestamps; clients cannot override them.
- Record creation and updates are persisted through repositories, with related entities resolved by ID.
- Search operations use parameterized JPQL with `DISTINCT` to avoid duplicate results.
- The default database is persistent and requires no external server; PostgreSQL is available as an opt-in profile.

---

## Features

**Developer module**

- Create a developer profile.
- List all developers.
- Retrieve a developer by ID.
- Replace a developer with `PUT`.
- Partially update a developer with `PATCH`.
- Find developers by skill.

**Project module**

- Create a project with an owner and a technology stack.
- List all projects.
- Retrieve a project by ID.
- Replace a project with `PUT`.
- Partially update a project with `PATCH`.
- Find projects by technology.
- List the projects owned by a given developer.

**Supporting module**

- Create, list, and retrieve skills.
- Skill-name uniqueness enforced case-insensitively.

**Cross-cutting behaviour**

- Consistent status codes: `200`, `201`, `400`, `404`, `409`.
- Validation of required fields, unknown references, and duplicate values in the service layer.
- No recursive JSON: inverse relationships are excluded and project owners are returned as bounded summaries.

---

## Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java (`<java.version>17</java.version>`) | 17 |
| Runtime used for verification | OpenJDK | 27.0.1 |
| Framework | Spring Boot | 4.1.2 |
| Web | Spring MVC (`spring-boot-starter-webmvc`) | — |
| Persistence | Spring Data JPA / Hibernate ORM | 7.4.13 |
| Default database | H2, file-based and persistent | 2.4.240 |
| Optional database | PostgreSQL (driver) | 42.7.14 |
| Build | Maven Wrapper / Maven | 3.3.4 / 3.10.0 |
| JSON | Jackson | via Spring Boot |

---

## Architecture

```text
HTTP client
    │
    ▼
Controller layer        DTO in / DTO out, HTTP semantics only
    │
    ▼
Service layer           validation, DTO↔entity mapping, transactions
    │
    ▼
Repository layer        Spring Data JPA derived queries + JPQL
    │
    ▼
JPA / Hibernate  ───►   H2 (default)  or  PostgreSQL (profile)
```

Design rules enforced throughout the codebase:

- **DTO boundary.** Controllers accept `Create*`, `Update*`, and `Patch*` DTOs and return `*ResponseDTO` objects. No entity is serialized.
- **Single responsibility.** Controllers delegate; services own business rules and mapping; repositories own data access.
- **Explicit references.** Related IDs (`ownerId`, `skillIds`) are resolved through repositories inside the service layer.
- **Server-managed timestamps.** `createdAt` and `updatedAt` are assigned by the server; clients cannot send them. `createdAt` never changes. `updatedAt` advances on every successful `PUT`/`PATCH`, including updates that only change a relationship such as `skillIds` or `ownerId`.
- **No hidden state.** There are no in-memory maps or hardcoded responses; every read and write goes through JPA.

---

## Project Structure

```text
DevConnect/
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
├── postman/
│   └── DevConnect.postman_collection.json
├── scripts/
│   └── api-checks.ps1
└── src/
    ├── main/
    │   ├── java/com/devconnect/DevConnect/
    │   │   ├── DevConnectApplication.java
    │   │   ├── controller/    Developer, Project, Skill, Health
    │   │   ├── dto/           developer/ project/ skill/
    │   │   ├── exception/     400 / 404 / 409 exceptions
    │   │   ├── model/         entities and enums
    │   │   ├── repository/    JPA repositories
    │   │   └── service/       interfaces + Impl/
    │   └── resources/
    │       ├── application.properties
    │       └── application-postgres.properties
    └── test/java/...          Spring context test
```

---

## Getting Started

### Prerequisites

- JDK 17 or newer.
- No system Maven installation; the Maven Wrapper is included.
- PostgreSQL 14+ only if you intend to use the `postgres` profile.

### Run the application

```powershell
# From the repository root
.\mvnw.cmd spring-boot:run
```

Or build a jar and run it:

```powershell
.\mvnw.cmd clean package
java -jar target\DevConnect-0.0.1-SNAPSHOT.jar
```

The API listens on **http://localhost:8080**.

### Verify the service

```powershell
curl.exe http://localhost:8080/health
# Devconnect backend is LIVE and HEALTHY!!!
```

### API checks

With the application running:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\api-checks.ps1
```

Alternatively, import `postman/DevConnect.postman_collection.json` and run the folders in order: **Skills → Developers → Projects → Health**.

---

## Configuration

### Default: file-based H2

The default profile is self-contained and persistent, so no database server is required.

```properties
spring.datasource.url=jdbc:h2:file:./data/devconnect;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

| Property | Value |
|---|---|
| Database file | `./data/devconnect` |
| Schema management | `ddl-auto=update` |
| Data across restarts | Persisted |
| H2 console | `http://localhost:8080/h2-console` |
| JDBC URL / user | `jdbc:h2:file:./data/devconnect` / `sa` |

The `data/` directory and `*.mv.db` files are excluded from version control.

The H2 console is part of the application. Spring Boot 4 split its autoconfiguration into a separate `org.springframework.boot:spring-boot-h2console` module, so `pom.xml` declares that dependency alongside `spring.h2.console.enabled=true`; without it the documented URL would not be mapped. Open `http://localhost:8080/h2-console` and use the JDBC URL and user above with an empty password.

> **Why H2 is the default.** The Group B starter connected to PostgreSQL with hardcoded `localhost:5432/devconnectB` credentials committed in `application.properties`. This project keeps PostgreSQL as an opt-in profile but defaults to file-based H2 so the API runs without a database server and without committing secrets. No starter credentials were copied.

### PostgreSQL profile

`application-postgres.properties` reads all connection settings from environment variables, so no credentials are committed.

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/devconnectB` |
| `DB_USERNAME` | `devconnect_b` |
| `DB_PASSWORD` | *(empty)* |

The database and user names match the starter so an existing starter database can be reused; the starter's hardcoded password is intentionally not carried over.

```sql
CREATE USER devconnect_b WITH PASSWORD 'change-me';
CREATE DATABASE "devconnectB" OWNER devconnect_b;
```

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/devconnectB"
$env:DB_USERNAME = "devconnect_b"
$env:DB_PASSWORD = "change-me"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
```

The packaged jar accepts the same profile:

```powershell
java -jar target\DevConnect-0.0.1-SNAPSHOT.jar --spring.profiles.active=postgres
```

---

## API Reference

**Base URL:** `http://localhost:8080`  
**Content type:** `application/json`

### Developer endpoints

| Method | Endpoint | Success | Description |
|---|---|---|---|
| `POST` | `/api/v1/developers` | `201 Created` | Create a developer. |
| `GET` | `/api/v1/developers` | `200 OK` | List all developers; `[]` when empty. |
| `GET` | `/api/v1/developers/{id}` | `200 OK` | Retrieve one developer; `404` if unknown. |
| `PUT` | `/api/v1/developers/{id}` | `200 OK` | Full replacement. |
| `PATCH` | `/api/v1/developers/{id}` | `200 OK` | Partial update. |
| `GET` | `/api/v1/developers/search?skill=Java` | `200 OK` | Case-insensitive exact skill match; `[]` when none. |

### Project endpoints

| Method | Endpoint | Success | Description |
|---|---|---|---|
| `POST` | `/api/v1/projects` | `201 Created` | Create a project. |
| `GET` | `/api/v1/projects` | `200 OK` | List all projects; `[]` when empty. |
| `GET` | `/api/v1/projects/{id}` | `200 OK` | Retrieve one project; `404` if unknown. |
| `PUT` | `/api/v1/projects/{id}` | `200 OK` | Full replacement. |
| `PATCH` | `/api/v1/projects/{id}` | `200 OK` | Partial update. |
| `GET` | `/api/v1/projects/search?skill=Java` | `200 OK` | Case-insensitive exact tech-stack match. |
| `GET` | `/api/v1/projects/developer/{developerId}` | `200 OK` | Projects owned by the developer; `404` if the developer is unknown, `[]` if none exist. |

### Skill endpoints

| Method | Endpoint | Success | Description |
|---|---|---|---|
| `POST` | `/api/v1/skills` | `201 Created` | Create a skill; `409` if the name already exists. |
| `GET` | `/api/v1/skills` | `200 OK` | List all skills. |
| `GET` | `/api/v1/skills/{id}` | `200 OK` | Retrieve one skill; `404` if unknown. |

### Health endpoints

| Method | Endpoint | Success | Description |
|---|---|---|---|
| `GET` | `/health` | `200 OK` | Plain-text liveness message. |
| `GET` | `/api/v1/status` | `200 OK` | JSON service status. |

---

## Data Contracts

All request and response classes live under `dto/`. Identifiers and timestamps are read-only from the client's perspective.

### Developer request

Used by `CreateDeveloperRequestDTO` and `UpdateDeveloperRequestDTO`; `PatchDeveloperRequestDTO` exposes the same fields as optional.

| Field | Type | Required | Constraints |
|---|---|---|---|
| `name` | string | Yes | Non-blank |
| `email` | string | Yes | Unique |
| `phoneNumber` | string | Yes | Unique |
| `bio` | string | Yes | Non-blank |
| `city` | string | No | Nullable |
| `yearsOfExperience` | number | Yes | `>= 0` |
| `gitHubUrl` | string | No | Unique when present; blank stored as `null` |
| `linkedInUrl` | string | No | Unique when present; blank stored as `null` |
| `skillIds` | array of long | No | Resolved via `SkillRepository`; empty means no skills |

### Developer response

| Field | Type | Notes |
|---|---|---|
| `developerId` | long | Server-generated |
| `name`, `email`, `phoneNumber`, `bio`, `city` | string | Profile data |
| `yearsOfExperience` | number | |
| `gitHubUrl`, `linkedInUrl` | string | Nullable |
| `skills` | array of `SkillResponseDTO` | Bounded summaries |
| `createdAt`, `updatedAt` | ISO-8601 timestamp | Server-managed |

### Project request

Used by `CreateProjectRequestDTO` and `UpdateProjectRequestDTO`; `PatchProjectRequestDTO` exposes the same fields as optional.

| Field | Type | Required | Constraints |
|---|---|---|---|
| `title` | string | Yes | Non-blank |
| `description` | string | Yes | Non-blank |
| `status` | enum string | No | `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; defaults to `OPEN` |
| `ownerId` | long | Yes | Must reference an existing developer (`404` otherwise) |
| `skillIds` | array of long | No | Must reference existing skills (`400` otherwise) |

### Project response

| Field | Type | Notes |
|---|---|---|
| `projectId` | long | Server-generated |
| `title`, `description` | string | |
| `status` | enum string | |
| `owner` | `DeveloperSummaryDTO` | `{ "developerId": 1, "name": "..." }` |
| `skills` | array of `SkillResponseDTO` | Project technology stack |
| `createdAt`, `updatedAt` | ISO-8601 timestamp | Server-managed |

### Skill

`SkillRequestDTO`: `name` (required), `category` (required).  
`SkillResponseDTO`: `skillId`, `name`, `category`.

### Update semantics

| Request | `PUT` | `PATCH` |
|---|---|---|
| Field omitted | Cleared / reset to default | Left unchanged |
| Field set to `null` | Treated as omitted | Left unchanged* |
| `skillIds: []` | No skills | Clears all skills |
| `skillIds: [1, 2]` | Replaces the set | Replaces the set |
| `status` omitted | Defaults to `OPEN` | Left unchanged |

\* Jackson maps an explicit JSON `null` and an omitted field to the same Java `null`, so the service cannot distinguish them. `null` therefore means "no change". Use `PUT` to clear values, or send `""` to clear an optional URL field with `PATCH`.

---

## Domain Model

| Relationship | Mapping | Join table / column | Exposed in API |
|---|---|---|---|
| `Developer.skills` | `@ManyToMany` | `developer_skills` | Yes |
| `Project.owner` | `@ManyToOne` | `owner_id` | Yes, as summary |
| `Project.techStack` | `@ManyToMany` | `project_tech_stack` | Yes |
| `Project.members` | `@OneToMany` (`ProjectMember`) | `project_members` | No |
| `Developer.ownedProjects` | `@OneToMany` inverse | `projects.owner_id` | No (`@JsonIgnore`) |
| `Developer.enrolledProjects` | `@ManyToMany` inverse | `project_members` | No (`@JsonIgnore`) |

`Project.techStack` was introduced for this lab: the starter's `Project` entity had no project–skill relationship, which project skill search requires. No existing relationship was removed or changed.

---

## Repository Queries

Standard CRUD and identifier lookups use inherited `JpaRepository` methods. Skills and owners are resolved through dedicated repository calls.

**Derived queries**

- `DeveloperRepository`: `findByEmail`, `findByPhoneNumber`, `findByGithubUrl`, `findByLinkedInUrl`, `existsByEmail`, `existsByPhoneNumber`
- `ProjectRepository`: `findByOwner_DeveloperId`
- `SkillRepository`: `findByNameIgnoreCase`, `existsByNameIgnoreCase`

**JPQL**

```jpql
SELECT DISTINCT d
FROM Developer d
JOIN d.skills s
WHERE LOWER(s.name) = LOWER(:skillName)
```

```jpql
SELECT DISTINCT p
FROM Project p
JOIN p.techStack s
WHERE LOWER(s.name) = LOWER(:skillName)
```

`DISTINCT` prevents duplicate rows when a collection join matches multiple entries. Both queries use named parameter binding and entity property names, not raw SQL identifiers.

---

## Error Handling

Errors are raised as typed exceptions annotated with `@ResponseStatus`, so no controller contains error-handling logic.

| Condition | Status |
|---|---|
| Invalid or missing required field | `400 Bad Request` |
| `skillIds` contains an unknown ID | `400 Bad Request` |
| Unknown developer, project, or skill ID | `404 Not Found` |
| Project references an unknown owner | `404 Not Found` |
| Duplicate developer email, phone, GitHub URL, or LinkedIn URL | `409 Conflict` |
| Duplicate skill name (case-insensitive) | `409 Conflict` |

Duplicate checks exclude the record being updated, so re-saving unchanged values succeeds. The `Project` model has no unique constraint, so no project-level duplicate rule is enforced.

---

## Usage Examples

### Create a developer

```http
POST /api/v1/developers
Content-Type: application/json
```

```json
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

Response `201 Created`:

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

### Partially update a developer

```http
PATCH /api/v1/developers/1
Content-Type: application/json
```

```json
{
  "name": "Riya S. Sharma",
  "city": "Mysuru"
}
```

Every omitted field — email, phone, bio, experience, skills — remains unchanged.

### Create a project

```http
POST /api/v1/projects
Content-Type: application/json
```

```json
{
  "title": "DevConnect API",
  "description": "Developer and project modules",
  "status": "OPEN",
  "ownerId": 1,
  "skillIds": [1, 3]
}
```

Response `201 Created`:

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

Skill matching is case-insensitive and exact. A non-matching skill returns `200 OK` with an empty array.

---

## Testing and Verification

### Build

```powershell
.\mvnw.cmd clean test package
```

| Check | Result |
|---|---|
| Build | `BUILD SUCCESS` |
| Spring context test | 1 test, 0 failures, 0 errors |
| Schema and JPQL validation | Passed during startup |
| Executable jar | `target\DevConnect-0.0.1-SNAPSHOT.jar` |

### End-to-end API checks

`scripts/api-checks.ps1` creates skills, developers, and a project, then exercises every endpoint and verification rule against the running application.

**Result: 119 checks passed, 0 failed.**

| Area | Coverage |
|---|---|
| Developer | Create, list, get, `PUT`, `PATCH`, explicit `null`, skill search, skill-only `PATCH`, duplicate email/phone/GitHub/LinkedIn, unknown ID |
| Project | Create, list, get, `PUT`, `PATCH`, explicit `null`, skill search, skill-only `PATCH`, owner change, projects by developer, unknown project/developer/owner/skill, missing title |
| Timestamps | `updatedAt` advances after every `PUT`/`PATCH` (field updates, skill-only updates, and owner changes); `createdAt` never changes; a fresh `GET` reports the same values as the write response |
| H2 console | `/h2-console` returns the login page and executes a SQL query against the live database |
| Persistence | Records created before a restart are returned unchanged, including timestamps, after the application is restarted |
| Response shape | No recursive graphs, no inverse collections, no credential fields |

Reproduce with:

```powershell
# Terminal 1
.\mvnw.cmd spring-boot:run

# Terminal 2
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\api-checks.ps1
```

The script is idempotent for skills and generates timestamped developer/project identities, so it can be run repeatedly against the same database.

---

## Design Notes and Limitations

- **Project skill relation.** `Project.techStack` was added because the starter model lacked a project–skill relationship and the lab requires project skill search. It follows the same `@ManyToMany` pattern as `Developer.skills`.
- **Scope of "projects by developer".** The endpoint returns projects the developer **owns**. `ProjectMember` enrollment is retained in the model but has no endpoints in this lab.
- **`PATCH` and `null`.** A plain DTO cannot distinguish an omitted field from an explicit JSON `null`; both mean "no change". Use `PUT` for full replacement, or send `""` to clear an optional URL field.
- **No project duplicate rule.** The `Project` entity has no unique constraint, so a conflict rule was not invented.
- **Service-layer validation.** Bean Validation annotations are not used; required-field, reference, and uniqueness checks are explicit in the service layer.
- **Out of scope.** Authentication, authorization, pagination, and global exception handling are not part of this lab.
- **Database portability.** H2 is the default to keep the project runnable anywhere. PostgreSQL remains available through the `postgres` profile with environment-supplied credentials.
- **`updatedAt` on relationship-only updates.** Hibernate's `@PreUpdate` callback only fires when the entity's own row is dirty, so replacing a `@ManyToMany` collection (skills, tech stack) or changing `ownerId` alone would not refresh the timestamp. Both entities expose `markUpdated()`, which the service layer calls before `saveAndFlush(...)`. This forces the parent row update and returns the new timestamp in the response. `@PreUpdate` remains as a fallback for any other dirty-row update.
- **Timestamp precision.** Timestamps are truncated to microseconds, matching the precision of the H2 and PostgreSQL `timestamp` columns, so a response and a subsequent `GET` always report identical values.
- **Identity gaps.** H2 may skip identity values after failed unique inserts; this is normal database behaviour and does not affect correctness.

---

## Academic Context

| Item | Detail |
|---|---|
| Coursework | Spring Boot through Lecture 6 (DTO section) |
| Group | B |
| Starter repository | [ayushsharmasst/DevConnectGroupB](https://github.com/ayushsharmasst/DevConnectGroupB) |
| Submission repository | [udayasri25bcs10741/DevConnect](https://github.com/udayasri25bcs10741/DevConnect) |

No passwords or credentials are committed. The PostgreSQL profile reads `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` from the environment, and the local H2 database directory and build output are ignored by Git.
