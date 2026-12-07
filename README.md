# HireFlow - Hiring Tracker with Resume Matching

HireFlow connects HR teams and candidates. HR posts jobs with required skills. Candidates apply with a PDF resume,
and the system **reads the resume and scores how well it matches the job**. HR sees the best-matching applicants first
and moves each one through a hiring pipeline.

> Built with Java 17, Spring Boot 3, Spring Security + JWT, JPA/Hibernate, MySQL, React and Docker.

## Features

- **Two roles** with role-based access: `HR` and `CANDIDATE`
- **JWT authentication** (stateless, BCrypt-hashed passwords)
- HR: post jobs, close jobs, see applicants **ranked by resume match**, download resumes, update status
- Candidate: browse and search jobs, apply with a PDF, see an instant match breakdown (skills found / missing), track status
- **Hiring pipeline:** Applied -> Shortlisted -> Interview -> Selected / Rejected
- **Resume-to-job matching:** PDF text is extracted with Apache PDFBox and compared with the job's required skills
  (whole-word, case-insensitive). This is keyword matching, not machine learning.
- Email notifications on apply and status change (written to the log in the demo; easy to swap for real email)
- Object-level security: an HR user can only manage jobs they created
- Validation, clean JSON error responses, one application per candidate per job
- Swagger / OpenAPI docs, JUnit tests, GitHub Actions CI, Docker Compose

## Architecture

```
React (Vite)  --/api-->  Spring Boot REST API  -->  MySQL (H2 in-memory for quick start)
                              |
                              +-- JWT filter -> Spring Security (roles)
                              +-- Resume PDFs stored on disk (random file names)
```

Backend packages: `controller` -> `service` -> `repository` -> `model`, plus `dto`, `security`, `config`, `exception`.

## Run it

### Option 1: Docker (one command)

```bash
docker compose up --build
```

- App: http://localhost:3000
- Swagger: http://localhost:8080/swagger-ui/index.html

### Option 2: Without Docker (no database setup needed)

Needs Java 17+ and Node 18+.

```bash
# terminal 1 - backend (uses in-memory H2 database)
cd backend
mvn spring-boot:run

# terminal 2 - frontend
cd frontend
npm install
npm run dev
```

Open http://localhost:5173

To use MySQL instead of H2: `mvn spring-boot:run -Dspring-boot.run.profiles=mysql`
(set `DB_URL`, `DB_USER`, `DB_PASSWORD` if your MySQL differs from root/root).

### Demo accounts

| Role      | Email                    | Password        |
|-----------|--------------------------|-----------------|
| HR        | hr@hireflow.dev          | Hr@12345        |
| Candidate | candidate@hireflow.dev   | Candidate@123   |

### Try the flow

1. Log in as **Candidate**, open "Java Full Stack Developer", upload a text-based PDF resume.
2. See the match score and which skills were found or missing.
3. Log out, log in as **HR**, open the dashboard, see the applicant ranked by match, download the resume, change status.
4. Log back in as Candidate and see the updated status under "My applications".

## API overview

| Method | Endpoint                          | Who        | What                                  |
|--------|-----------------------------------|------------|---------------------------------------|
| POST   | /api/auth/register                | Public     | Create a candidate account            |
| POST   | /api/auth/login                   | Public     | Get a JWT                             |
| GET    | /api/jobs                         | Public     | List open jobs                        |
| POST   | /api/jobs                         | HR         | Post a job                            |
| GET    | /api/jobs/mine                    | HR         | Jobs I posted                         |
| PATCH  | /api/jobs/{id}/close              | HR (owner) | Close a job                           |
| POST   | /api/jobs/{id}/apply              | Candidate  | Apply with a PDF resume (multipart)   |
| GET    | /api/jobs/{id}/applications       | HR (owner) | Applicants, best match first          |
| GET    | /api/applications/me              | Candidate  | My applications                       |
| PATCH  | /api/applications/{id}/status     | HR (owner) | Move through the pipeline             |
| GET    | /api/applications/{id}/resume     | HR (owner) | Download resume                       |

## Tests

```bash
cd backend && mvn test
```

- `MatchServiceTest`: the matching logic (for example, "java" must not match inside "javascript")
- `AuthAndAccessIntegrationTest`: login, registration, duplicate email, and role-based access with MockMvc

## Possible next steps

- Real email through Spring Mail
- Pagination for jobs and applicants
- Refresh tokens
- Deploy: React on Vercel, API on Render, MySQL on Aiven

## Screenshots

_Add screenshots of the Jobs page, apply result, and HR dashboard here._
