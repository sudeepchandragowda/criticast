# Criticast Backend

Backend service for **Criticast** - a platform where anyone can pitch ideas (content, business, product, creative) and get honest critique from a community of reviewers, with producers able to shortlist the best ones.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 23 |
| Framework | Spring Boot 4.0.1 |
| Database | PostgreSQL (via Docker locally, Render in prod) |
| ORM | JPA / Hibernate |
| Migrations | Flyway |
| Auth | JWT + Google OAuth2 + GitHub OAuth2 |
| Email | JavaMailSender (Gmail SMTP) |
| AI | OpenAI GPT-4o |
| Hosting | Render (backend), Vercel (frontend) |

---

## Architecture

```
criticast-backend/
  src/main/java/com/criticast/
    controller/       REST controllers
    service/          Business logic
    entity/           JPA entities
    entity/enums/     UserRole, IdeaStatus, IdeaCategory
    dto/              Request/response DTOs
    repository/       Spring Data JPA repositories
    security/         JWT filter, OAuth2 handlers
    exception/        Global exception handler
    config/           Security, CORS, OpenAI config
  src/main/resources/
    db/migration/     Flyway SQL migrations (V1–V12)
```

---

## Local Setup

### 1. Start PostgreSQL (Docker)

```bash
docker compose up -d
```

### 2. Configure environment

Copy `.env.example` to `.env` and fill in:

```
DB_URL=jdbc:postgresql://localhost:5432/criticast
DB_USERNAME=postgres
DB_PASSWORD=yourpassword
JWT_SECRET=your-secret-key
GOOGLE_CLIENT_ID=...
GOOGLE_CLIENT_SECRET=...
GITHUB_CLIENT_ID=...
GITHUB_CLIENT_SECRET=...
OPENAI_API_KEY=...
MAIL_USERNAME=your@gmail.com
MAIL_PASSWORD=gmail-app-password
FRONTEND_URL=http://localhost:3000
```

### 3. Run

```bash
./mvnw spring-boot:run
```

API available at `http://localhost:8080`.

---

## Production

- **Backend**: https://api.criticast.com (Render, custom domain via Squarespace CNAME)
- **Frontend**: https://www.criticast.com (Vercel)
- **OAuth redirect URIs** registered in Google Cloud Console: `https://api.criticast.com/login/oauth2/code/google`

---

## Features Built

### Auth
- Email/password registration with email verification (link sent on signup)
- Google OAuth2 and GitHub OAuth2 login
- JWT access tokens + refresh tokens
- Password reset via email

### Ideas
- Four categories: **Content** (videos, podcasts, articles), **Business** (startups, ventures), **Product** (physical or digital products), **Creative** (art, writing, music, film)
- Genre field visible only for Content ideas
- Idea statuses: DRAFT, PENDING_REVIEW, APPROVED, REJECTED
- Creator can submit, edit, delete their own ideas
- Rich idea cards with category badges, star ratings, review counts

### Reviews
- Any verified user (Viewer, Creator, Producer) can review any approved idea
- 1–5 star rating + written critique
- Average rating and total review count tracked on each idea

### AI Features (OpenAI GPT-4o)
- AI-generated critique summary per idea (on demand)
- Smart idea recommendations for Producers based on their shortlist history

### Roles
| Role | How assigned | What they can do |
|---|---|---|
| VIEWER | Self-service signup | Browse and review ideas |
| CREATOR | Self-service signup | Pitch ideas + all Viewer actions |
| PRODUCER | Admin-assigned only | Shortlist ideas + all Viewer actions |
| ADMIN | Server-side only | All actions + admin endpoints |

- Producers cannot self-assign — invite-only enforced at both backend and frontend
- Settings page allows VIEWER/CREATOR to switch between those two roles only

### Shortlists (Producer)
- Each Producer maintains a private shortlist of ideas they are interested in
- Creators receive email notification when their idea is shortlisted
- Shortlisted ideas visible in Browse page (for Producers viewing their own list)

### Browse
- Filter by category (All / Content / Business / Product / Creative)
- Filter by genre (Content only)
- Paginated, sorted by rating then review count

### Discover
- Editorial trending feed of top approved ideas across all categories
- Load more pagination

### Emails
- Email verification on signup
- Password reset
- Shortlist notification to idea creator
- All email links point to the correct page on the frontend

---

## Roadmap

### High priority

- **Admin panel UI** — web interface to grant/revoke Producer access, manage users and ideas. Backend endpoints already exist (`PATCH /api/admin/users/{id}/role`).

- **Fix register page for OAuth users** — users who sign up via Google/GitHub land as VIEWER by default; they need a way to choose CREATOR on first login.

- **In-app notifications** — emails fire on shortlist/review events but there is no in-app notification bell. Needs a `notifications` table, REST endpoint, and frontend indicator.

### AI improvements

- **Category-aware AI insights** — current AI prompts are content-focused. Business ideas should get market size and competition analysis. Product ideas should get feasibility and differentiation. Creative ideas should get narrative and execution feedback.

- **AI critique starter for reviewers** — pre-fill a structured review template per category to reduce blank-page friction when leaving a review.

- **Idea strength score** — AI-generated 1–10 score shown on idea cards so viewers can quickly gauge potential before reading the full idea.

### Creator tools

- **Creator analytics** — view count, unique visitors, review engagement stats per idea, visible only to the idea's creator.

### Producer tools

- **Producer collections** — named shortlist groups (e.g., "Q3 film ideas", "SaaS concepts") so Producers can organize their shortlist.

### Social

- **Follow creators** — subscribe to a creator's new ideas and get notified when they publish.

---

## Database Migrations

| Version | Description |
|---|---|
| V1 | Initial schema (users, ideas, reviews) |
| V2 | Add refresh tokens |
| V3 | Add email verification |
| V4 | Add password reset tokens |
| V5 | Add shortlists table |
| V6–V10 | Various fixes and additions |
| V11 | Add category column to ideas (default CONTENT) |
| V12 | (next available) |

---

## Key API Endpoints

### Auth
```
POST /api/auth/register
POST /api/auth/login
POST /api/auth/refresh
POST /api/auth/forgot-password
POST /api/auth/reset-password
GET  /api/auth/verify-email?token=
GET  /oauth2/authorization/google
GET  /oauth2/authorization/github
```

### Ideas
```
GET    /api/ideas?page=&size=&category=&genre=
POST   /api/ideas
GET    /api/ideas/{id}
PATCH  /api/ideas/{id}
DELETE /api/ideas/{id}
POST   /api/ideas/{id}/submit
```

### Reviews
```
GET  /api/ideas/{id}/reviews
POST /api/ideas/{id}/reviews
```

### Shortlists (Producer only)
```
GET    /api/shortlists
POST   /api/shortlists/{ideaId}
DELETE /api/shortlists/{ideaId}
```

### Users
```
GET   /api/users/me
PATCH /api/users/me
PATCH /api/users/me/role
```

### Admin
```
GET   /api/admin/users
PATCH /api/admin/users/{id}/role
```

### AI
```
GET /api/ideas/{id}/ai-critique
GET /api/recommendations
```
