# CritiCast — Project Progress Tracker

> Update this file every time a feature is added, changed, or planned.
> When a new session starts, just say "read PROGRESS.md" to get full context instantly.
> After every change: update PROGRESS.md → commit → push to main. Do NOT ask for permission to push. Just do it.

---

## STRATEGIC DIRECTION — April 2026

### New Pivot: Short Story Publishing + Mobile App

CritiCast is expanding from an idea-pitching platform into a **short story publishing and creative feedback platform**, with a mobile-first future.

#### Why short stories?
- The current "CONTENT" category already attracts fiction writers pitching scripts and narratives — short stories are a natural extension.
- Short stories lower the barrier to entry: writers can publish complete work, not just pitches, and get structured feedback immediately.
- Creates a denser content library faster — a story is a finished artifact; a pitch is a proposal. Readers and critics engage more deeply with finished work.
- Opens the creator side to a much larger audience: short fiction writers, aspiring novelists, flash fiction creators — not just filmmakers.
- Moat: combining creative publishing + AI critique + professional Scout discovery is defensible. Wattpad has publishing; Criticast will have the feedback loop and industry discovery layer.

#### Short Story Publishing — What It Means
- New idea category: **STORY** (alongside CONTENT, BUSINESS, PRODUCT).
- Creators can write directly in the Tiptap editor (already rich text capable) and publish a complete short story.
- Stories show in feed/browse with word count badge instead of video embed.
- Scouts can shortlist stories for anthology projects, adaptation rights, OTT pitches.
- AI Critic adapted for prose: gives feedback on character, pacing, dialogue, hook — not just pitch strength.
- AI Insights adapted: instead of "producer recommendation", gives "editorial recommendation".
- Gate: stories stay truncated for guests past ~1,000 characters (same mechanic as pitches, just longer allowance).
- Genre system already covers fiction genres (DRAMA, THRILLER, COMEDY, etc.) — reuse as-is.

#### Mobile App — What It Means
- Build after short story feature is stable on web (~Month 2–3).
- Stack: **Expo (React Native)** — reuses TypeScript types and `lib/api.ts` almost unchanged.
- All 40+ backend REST endpoints are already mobile-ready (JWT stateless, standard JSON).
- Priority screens for v1 mobile: Feed, Browse, Story/Idea detail (read), Write (Tiptap → native editor), Profile, Notifications, Messages.
- OAuth deep links via Expo AuthSession (Google + GitHub; Facebook/X after validation).
- Push notifications via Expo Notifications + FCM (replaces 3-second polling).
- **When to build:** after 100+ active web users and short story publishing is live. Don't build mobile before product-market fit — web iterates 10× faster.

#### Revised North Star
| Phase | Focus |
|---|---|
| Now → Month 1 | Ship short story publishing (new STORY category, adapted AI prompts, word count UI) |
| Month 2 | Seed platform with 20–30 short stories + launch to writers communities |
| Month 3 | Begin Expo mobile app — Feed + Read + Write screens |
| Month 4–5 | Mobile beta (TestFlight / Play Store internal) |
| Month 6 | Mobile public launch + Scout Pro paywall |

---

## DEPLOYMENT

| Item | Value |
|---|---|
| Backend URL | https://api.criticast.com (AWS EC2 t3.micro + Nginx + RDS PostgreSQL, ap-south-1) |
| Frontend URL | https://www.criticast.com (Vercel) |
| Backend local | ~/Desktop/criticast-backend |
| Frontend local | ~/Developer/criticast-frontend |
| Backend repo | https://github.com/sudeepchandragowda/criticast |
| Frontend repo | https://github.com/sudeepchandragowda/criticast-frontend |

---

## AWS SETUP — New Account (EC2 Free Tier)

**Architecture:** EC2 t3.micro + Nginx (reverse proxy) + RDS db.t3.micro + Let's Encrypt SSL
**Region:** ap-south-1 (Mumbai)
**Free tier expires:** ~183 days from setup (account created April 2026)
**Scale-up path when free tier ends:** EC2 → ECS Fargate, Nginx → ALB

### AWS Account (new — support@criticast.com)
| Item | Value |
|---|---|
| Account ID | 834551938346 |
| Root email | support@criticast.com |
| Region | ap-south-1 (Mumbai) |

### EC2
| Item | Value |
|---|---|
| Instance type | t3.micro (free tier eligible in ap-south-1) |
| Public IP | 13.205.250.246 (Elastic IP — stable) |
| SSH key | ~/.ssh/criticast-key.pem |
| OS | Amazon Linux 2023 |
| Java | Amazon Corretto 23 |
| App JAR | /home/ec2-user/app.jar |
| Env file | /home/ec2-user/.env |
| Service | systemd: criticast.service (auto-restart on boot) |

### RDS
| Item | Value |
|---|---|
| Instance | criticast-db · db.t3.micro · PostgreSQL 16 · 20GB gp2 |
| Endpoint | criticast-db.cr0eu4q8e2i1.ap-south-1.rds.amazonaws.com |
| DB name | criticastdb |
| Master user | criticast |
| Password | Criticast2026!Secure |

### Nginx
- Reverse proxy: port 80/443 → localhost:8080
- SSL: Let's Encrypt via Certbot (auto-renews)
- Config: /etc/nginx/conf.d/criticast.conf
- Passes X-Forwarded-Proto: $scheme header (required for OAuth redirect URI to use https://)

### DNS
- Squarespace: A record `api` → 13.205.250.246 (replaced old ALB CNAME)

### Google OAuth
- Authorized redirect URI: https://api.criticast.com/login/oauth2/code/google ✅
- Authorized JavaScript origin: https://www.criticast.com ✅
- Spring Boot: SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_REDIRECT__URI set in .env

### Deploy Steps (when updating backend)
1. Local: `./mvnw clean package -DskipTests -q`
2. Local: `scp -i ~/.ssh/criticast-key.pem target/criticast-backend-0.0.1-SNAPSHOT.jar ec2-user@13.205.250.246:~/app.jar`
3. EC2: `sudo systemctl restart criticast`

### Pending
- ✅ AI features active — using Groq (llama-3.3-70b-versatile, free tier) via GROQ_API_KEY in ~/.env
- ✅ ANTHROPIC_API_KEY in ~/.env — kept for future switch back to Anthropic when going live
- ⬜ Facebook OAuth credentials → add to ~/.env on EC2
- ⬜ X (Twitter) OAuth credentials → add to ~/.env on EC2

### Old AWS Account (471112903118) — PAUSED
- ECS: 0 tasks, RDS: stopped (data intact), ALB: deleted
- Old data (users/ideas/reviews) is in old RDS — new DB started fresh

---

## TECH STACK

**Backend:** Spring Boot 4.0.1 · Java 23 · PostgreSQL 16 · Spring Security 7 (JWT stateless + OAuth2) · Spring Data JPA / Hibernate 7 · JJWT 0.12.6 · SpringDoc OpenAPI 2.6.0 · RestClient · Groq API (llama-3.3-70b-versatile, free tier) · Bucket4j 8.10.1 (rate limiting) · Testcontainers 1.20.4 · Resend (email) · Flyway 10

**Frontend:** Next.js 16.2.1 · React 19 · TypeScript · Tailwind CSS v4 · Axios · Tiptap (rich text editor) · shadcn/ui · Framer Motion v12 · App Router (NOT Pages Router)

---

## DATABASE — Flyway Migrations (22 total)

| Migration | What it does |
|---|---|
| V31 | ✅ Done — UPDATE ideas SET category='CONTENT' WHERE category='CREATIVE' (removes CREATIVE category) |
| V30 | ✅ Done — Add characters_json TEXT + characters_generated_at TIMESTAMP to ideas (AI character extraction cache) |
| V29 | ✅ Done — Add critiscore DOUBLE PRECISION + critiscore_label VARCHAR(20) to ideas (cached CritiScore) |
| V28 | ⬜ PENDING — Add originality_score INT + originality_analysis TEXT + originality_checked_at TIMESTAMP to ideas |
| V27 | ✅ Done — story_sessions table (id, idea_id FK, role VARCHAR(10), content TEXT, created_at TIMESTAMP) + index on idea_id |
| V26 | Add ai_usage table (user_id, feature, usage_date, count) — daily limits per AI feature |
| V25 | Add word_count INT to ideas (auto-computed from HTML content on create/update) |
| V24 | Reset genre=OTHER on all non-CONTENT ideas (Business/Product/Creative had stale DRAMA values) |
| V23 | Add scout_requests table (id, user_id, message, status PENDING/APPROVED/REJECTED, created_at) |
| V22 | Add visual_pitch_json TEXT + visual_pitch_generated_at TIMESTAMP to ideas |
| V21 | Rename roles: VIEWER→CRITIC, PRODUCER→SCOUT. Drops old role check constraint, updates all rows, re-adds constraint with CREATOR/CRITIC/SCOUT/ADMIN |
| V20 | Add skills TEXT to users + collaborations table (user_id, idea_id, role, unique per trio) |
| V19 | Add strength_score INT to ai_insights |
| V1 | Init schema: users, ideas, reviews, ai_insights, refresh_tokens |
| V2 | Refresh tokens cascade delete |
| V3 | Cascade + indexes |
| V4 | shortlisted_status + script_url on ideas |
| V5 | Fix status constraint |
| V6 | email_verified + verification_token on users |
| V7 | review.updated_at |
| V8 | OAuth support: auth_provider + provider_id on users |
| V9 | video_url on ideas |
| V10 | Revert SHORTLISTED status → only DRAFT/PUBLISHED; create shortlists table (producer_id, idea_id) |
| V11 | Add category column to ideas |
| V12 | Add notifications table |
| V13 | Add view_count column to ideas (default 0) |
| V14 | Add conversations + messages tables (direct messaging) |
| V15 | Add bio + social URL columns to users + follows table |
| V16 | Add actor_id column to notifications |
| V17 | Add avatar BYTEA + avatar_content_type VARCHAR(50) to users |
| V18 | Add feed_score DOUBLE, last_reviewed_at TIMESTAMP, shortlist_count INT to ideas + index on feed_score |

---

## ENTITIES & ENUMS

**Entities:** User · Idea · Review · AiInsight · RefreshToken · Shortlist · Notification · Conversation · Message · Follow

**UserRole:** CREATOR · CRITIC · SCOUT · ADMIN *(renamed in V21: VIEWER→CRITIC, PRODUCER→SCOUT)*

**IdeaStatus:** DRAFT · PUBLISHED *(SHORTLISTED was removed in V10)*

**IdeaCategory:** CONTENT · BUSINESS · PRODUCT · STORY *(CREATIVE removed — V31 migration migrates existing rows to CONTENT)*

**IdeaGenre:** DRAMA · THRILLER · COMEDY · ACTION · ROMANCE · HORROR · SCI_FI · FANTASY · MYSTERY · CRIME · ADVENTURE · OTHER

**NotificationType:** SHORTLISTED · REVIEWED · NEW_IDEA · FOLLOWED

---

## BACKEND — All API Endpoints

### Auth `/api/auth`
- `POST /register` — email+password signup, sends verification email
- `POST /login` — returns JWT (120-min) + refresh token (7-day)
- `POST /refresh` — rotate refresh token, get new JWT
- `POST /logout` — revoke refresh token
- `GET /verify-email?token=` — verify email from link
- `POST /resend-verification` — resend verification email (authenticated)
- `GET /mobile-oauth?provider=&callbackUrl=` — initiates server-side OAuth2 flow for mobile; stores `callbackUrl` (must be `criticast://` or `exp://` scheme) in session; `OAuthSuccessHandler` deep-links back with `?token=&refreshToken=&userId=&role=&isNewUser=`. `AuthResponseDto` includes `userId` + `role` fields (added alongside mobile OAuth)

**Security:** BCrypt passwords · JWT stateless · single-session refresh token rotation · RateLimitFilter 20 req/min per IP on `/api/auth/**`

### Users `/api/users`
- `GET /me` — own profile
- `PATCH /me` — update name
- `PATCH /me/role` — self-service role change (CRITIC ↔ CREATOR only; SCOUT and ADMIN cannot be self-assigned)
- `POST /me/request-scout` — authenticated: send Scout access request email to admin (requires non-blank message body)
- `GET /{id}/ideas` — public, paginated list of creator's published ideas
- `GET /{id}/followers` — public, list of {id, name} of all followers
- `GET /{id}/following` — public, list of {id, name} of everyone the user follows
- `POST /me/avatar` — upload profile picture (image/*, max 5MB, multipart)
- `DELETE /me/avatar` — remove profile picture
- `GET /{id}/avatar` — serve avatar bytes with content-type (public, 24h cache)
- `GET /` — ADMIN only: list all users
- `GET /{id}` — ADMIN only: get user by ID
- `PATCH /{id}/role` — ADMIN only: assign any role including ADMIN
- `DELETE /{id}` — ADMIN only: delete user + cascade (refresh tokens, reviews, ideas, follows, conversations)

### Ideas — admin-only
- `GET /api/ideas/admin/all` — ADMIN only: all ideas (any status), optional `search` param, paginated

### Ideas `/api/ideas`
- `POST /` — create DRAFT (CREATOR · SCOUT · ADMIN)
- `PUT /{id}` — update idea (owner or ADMIN, works on published too)
- `DELETE /{id}` — delete DRAFT (owner or ADMIN)
- `PATCH /{id}/publish` — DRAFT → PUBLISHED (owner or ADMIN)
- `GET /my` — own ideas including drafts (authenticated)
- `GET /` — browse published: params: search · genre · category · page · size (public)
- `GET /{id}` — single idea; unauthenticated users get description truncated at 600 chars
- `GET /genre/{genre}` — filter by genre (public)
- `GET /top` — by feed_score DESC (public)
- `GET /following` — published ideas from creators the user follows, sorted by feed_score (authenticated)
- `GET /recommendations` — AI-personalized recommendations based on review history (authenticated)
- `GET /{id}/reviews/summary` — rating breakdown (public)
- `POST /{id}/reviews` — upsert review, no self-review, recalculates avgRating (authenticated)
- `GET /{id}/reviews` — paginated reviews (public)
- `DELETE /{id}/reviews/{reviewId}` — delete own review (authenticated)

### Shortlists `/api/shortlists` — SCOUT · ADMIN only
- `POST /{ideaId}` — add idea to private shortlist + notify creator (email + in-app)
- `DELETE /{ideaId}` — remove from shortlist
- `GET /{ideaId}/status` — boolean: is this idea shortlisted by me?
- `GET /` — my full shortlist
- `GET /idea/{ideaId}/producers` — list of {id, name} of Scouts who shortlisted this idea (creator or ADMIN only, 403 otherwise)

### AI `/api/ideas/{id}/insights`, `/api/ai`, `/api/ideas/{id}/visual-pitch`
- `POST /api/ideas/{id}/insights` — generate: summary · sentiment JSON · keyThemes JSON · producerRecommendation · strengthScore 1–10 (SCOUT · ADMIN only)
- `GET /api/ideas/{id}/insights` — cached; `isStale=true` if new reviews since last generation
- `POST /api/ai/assist` — AI writing assistant: polish HTML pitch text. Usage tracked: AI_POLISH (10/day)
- `POST /api/ai/transcribe` — audio transcription via Groq Whisper (whisper-large-v3-turbo); multipart file upload, returns `{ "text": "..." }`
- `POST /api/ai/story-chat` — multi-turn factual research assistant. Body: `{ storyTitle, genre, storyContent, message, history[] }`. Returns `{ reply }`. Usage tracked: STORY_CHAT (20/day). System prompt is a pure factual research tool — answers science/history/geography/tech questions accurately; uses story context only to calibrate depth.
- `GET /api/ai/usage` — returns `{ STORY_CHAT: { used, limit }, AI_CRITIC: { used, limit }, AI_POLISH: { used, limit }, VISUAL_PITCH: { used, limit }, AI_INSIGHTS: { used, limit } }` (authenticated)
- `POST /api/ideas/{id}/visual-pitch` — generate + cache category-specific slide deck JSON. Usage tracked: VISUAL_PITCH (3/day)
- `GET /api/ideas/{id}/visual-pitch` — serve cached visual pitch (public)
- `POST /api/ideas/{id}/characters` — extract 2–5 characters from story/content using AI; caches in ideas.characters_json. Usage tracked: CHARACTER_EXTRACT (3/day). Blocked on DRAFT, BUSINESS, PRODUCT.
- `GET /api/ideas/{id}/characters` — serve cached character list (public)
- `POST /api/ideas/{id}/ai-critic` — 3-perspective critique (harshCritic, producer, investor). Usage tracked: AI_CRITIC (5/day). STORY uses prose labels (Literary Critic / Publisher / Adaptation Scout)
- `GET /api/ideas/{id}/co-write` — get persistent co-write session history (owner only) ✅ Done
- `POST /api/ideas/{id}/co-write` — send message in co-write session; AI returns `{ notes, improved }` ✅ Done
- `GET /api/ideas/{id}/co-write/assemble` — compile "prose"-role session fragments into full story text ✅ Done
- ⬜ PENDING: `POST /api/ideas/{id}/originality` — trigger/re-trigger AI originality check
- ⬜ PENDING: `GET /api/ideas/{id}/originality` — return stored originality result

**AI Daily Limits (AiUsageService):**
| Feature | Daily Limit |
|---|---|
| STORY_CHAT | 20 |
| AI_CRITIC | 5 |
| AI_POLISH | 10 |
| VISUAL_PITCH | 3 |
| AI_INSIGHTS | 3 |
| CHARACTER_EXTRACT | 3 |
| PITCH_BUILDER | 5 |
| PRE_PUBLISH_REVIEW | 3 |

### Follows `/api/follows`
- `POST /{creatorId}` — follow a creator (authenticated, cannot follow yourself)
- `DELETE /{creatorId}` — unfollow
- `GET /{creatorId}/status` — is authenticated user following this creator?

### Messages `/api/messages`
- `POST /conversations?ideaId=&producerId=` — start or get existing conversation (Scout must have shortlisted the idea; caller must be Scout or creator of idea)
- `GET /conversations` — list all my conversations with last message preview + unread count
- `POST /conversations/{id}/messages` — send a message (must be a participant)
- `GET /conversations/{id}/messages` — get thread, marks incoming messages as read
- `GET /unread-count` — total unread message count across all conversations

### Stats `/api/stats`
- `GET /` — public: returns `{ publishedIdeas, totalReviews }`

### Notifications `/api/notifications`
- `GET /` — list all notifications for current user (authenticated)
- `GET /unread-count` — count of unread notifications
- `POST /read-all` — mark all as read

---

## BACKEND — Key Files

| File | Purpose |
|---|---|
| `security/OAuthSuccessHandler.java` | Handles OAuth login → creates/finds user → issues JWT → redirects to frontend with token + isNewUser flag |
| `security/SecurityConfig.java` | Spring Security config: public vs protected routes, OAuth2 setup. Custom `OAuth2AuthorizationRequestResolver` adds `prompt=select_account` for Google (forces account picker, prevents auto-login to last account). |
| `security/RateLimitFilter.java` | 20 req/min per IP on /api/auth/** |
| `service/EmailService.java` | Resend integration: verification email + shortlist notification. Fails silently if RESEND_API_KEY not set |
| `service/NotificationService.java` | Creates in-app notifications on shortlist and review events |
| `service/AiClient.java` | Shared AI HTTP client (Groq API, OpenAI-compatible). Injected by all AI services. |
| `service/AiInsightService.java` | Calls AI to generate insights; caches result; stale detection |
| `service/AiRecommendationService.java` | AI-personalized idea recommendations |
| `service/AiWritingAssistantService.java` | AI polish endpoint for Tiptap editor |
| `controller/MobileOAuthController.java` | `GET /api/auth/mobile-oauth` — initiates OAuth2 for mobile, stores deep link callback in session |
| `service/VisualPitchService.java` | Generates category-specific slide JSON (CONTENT/BUSINESS/PRODUCT/STORY prompts); caches in ideas table |
| `service/CharacterExtractionService.java` | Extracts 2–5 characters (name, role, description, traits[], keyScene, arc) from STORY/CONTENT ideas using Groq; caches in ideas.characters_json |
| `controller/CharacterController.java` | POST (auth, usage-tracked) + GET (public) for /api/ideas/{id}/characters |
| `dto/CharacterDto.java` | Record: name, role, description, traits[], keyScene, arc |
| `service/FeedScoreService.java` | Composite ranking: bayesian_avg × log(engagement) × freshness + producer_signal + velocity. Triggered on review/shortlist events. Nightly @Scheduled decay at 03:00. |
| `config/FlywayConfig.java` | Explicit Flyway config (auto-config disabled) |

---

## FRONTEND — All Pages

| Route | Page | What it does |
|---|---|---|
| `/` | Home | Full-page snap-scroll landing (4 sections): (1) Hero — headline + subtitle + CTA buttons + abstract paint artwork with floating mock idea cards; (2) "What can you pitch?" — 4 clickable category cards (whileInView stagger animations) linking to /browse?category=; (3) "How it works" — 3 steps with icons; (4) Final CTA + footer. Bouncing scroll indicator on hero. Auth-aware redirect to /feed if logged in. |
| `/login` | Login | Email/password + Google + GitHub + Facebook + X (Twitter) OAuth buttons |
| `/register` | Register | Signup with role selection (CRITIC or CREATOR only — Scout excluded from self-signup, must request via Settings). Cloudflare Turnstile CAPTCHA required to submit. |
| `/auth/callback` | CallbackContent | Reads token/refreshToken/userId/isNewUser from URL params → stores in localStorage → routes to /onboarding if isNewUser=true, else /feed |
| `/onboarding` | Onboarding | Role picker for new OAuth users (CRITIC · CREATOR only, Scout is request-only) → calls PATCH /api/users/me/role → redirects to /feed |
| `/feed` | Feed | Three tabs: For you (category pills + infinite scroll) · ✦ Recommended (AI-personalized, lazy-loaded, reason shown per card) · Following. Sidebar: top picks + pitch CTA. |
| `/browse` | Browse | Search bar + genre/category filters + paginated results |
| `/ideas/[id]` | Idea detail | Full pitch: video embed · rich text description (600 char truncation + gradient gate for guests) · `✦ Visual Pitch →` link button (authenticated) · reviews · AI insights · shortlist button (Scouts) · edit (owner) |
| `/ideas/[id]/pitch` | Visual Pitch (full-screen) | Immersive cinematic presentation outside app layout. Framer Motion v12: directional slide-in/out with y+blur, staggered children, spring-physics dot resize, mouse parallax + 3D tilt via useMotionValue/useSpring/useTransform. Film grain SVG (seed mutated every 80ms via direct DOM, no re-renders). Typewriter effect on title slide. Per-category radial glow blob wanders between slides. Dot nav, keyboard/swipe, creator can generate here. Fixed overlay covers root layout. |
| `/ideas/[id]/characters` | Characters (full-screen) | AI-extracted character showcase. Same cinematic Framer Motion setup as pitch page. Shows role label → name → description → animated trait pills → arc + key scene per character. Creator generates via POST /api/ideas/{id}/characters (usage-tracked). STORY + CONTENT only. Fixed overlay. |
| `/dashboard` | Dashboard | Creator: my ideas list + create idea form (Tiptap editor + AI polish + video URL). Producer: shortlisted ideas section. |
| `/messages` | Messages | List of conversations with other-party name, idea title, last message, unread badge |
| `/messages/[id]` | Conversation | Chat thread: bubbles (mine right, theirs left), auto-scroll, send form |
| `/profile/[id]` | User Profile | Medium-style two-column layout. Left: large name heading + rich idea cards (excerpt, time ago, rating, views). Right sidebar: sticky — avatar, name, follower/following counts (clickable → modal), bio, social links, Follow/Edit button, following preview. Modal shows full follower/following list with profile links. |
| `/settings` | Settings | Update name · bio · social links · skills (AI-validated) · self-service role change (CRITIC/CREATOR) · Scout access request (textarea + send button, emailed to admin) · profile picture upload/crop/remove (circular crop modal with zoom slider) |
| `/admin` | Admin panel | ADMIN only: four tabs — Users (search, role change, force-verify email, delete) + Ideas (search by title, status badge, Unpublish published ideas, delete) + Scout Requests (approve/reject with amber badge) + Reviews (enter Idea ID → list reviews → delete any) |
| `/browse` | Discover | Search + 4 category tabs (Content/Business/Product/Creative, no All tab) + genre chips (Content only) + feed_score sorted results |
| `/discover` | — | Redirects to /browse |
| `/about` | Mission | Primary mission page — Creator/Critic/Scout roles, all 4 categories (Content/Business/Product/Story), AI features section (Critic, Insights, Visual Pitch, Writing Assistant, Recommendations), mobile app mention. Last rewritten 2026-05-01. |
| `/mission` | — | Redirects to /about |
| `/terms` | Terms of Use | Usage rules, content ownership, AI disclaimer, liability |
| `/privacy` | Privacy Policy | Data collection, Anthropic/Claude usage, JWT storage, user rights |
| `/help` | Help | 10 FAQs covering all main features + contact support card |
| `/verify-email` | Verify email | Handles email verification token from link |

### Auth Flow
- JWT stored in `localStorage` (token, refreshToken, userId)
- Axios interceptor in `lib/api.ts` attaches `Bearer token` on every request
- Protected pages check token on mount → redirect to `/login` if missing
- OAuth redirect: backend → `/auth/callback?token=...&refreshToken=...&userId=...&isNewUser=true/false`
- Post-login redirect: if user came from an idea page (truncation gate), they are sent back to that idea after login. Works for email/password and all OAuth providers via `?redirect=` param + `sessionStorage.oauthRedirect`.

---

## FRONTEND — Key Components

| Component | Purpose |
|---|---|
| `components/Navbar.tsx` | Sticky · auth-aware · notification bell with unread count badge · messages icon with unread badge · mobile hamburger (unauthenticated users only — auth users use bottom nav) · sidebar toggle button (≡) next to wordmark (desktop, logged-in only) · avatar dropdown (Medium-style) with profile/settings/help/admin links and masked email |
| `components/Avatar.tsx` | Reusable avatar: shows uploaded photo (GET /{id}/avatar) or initials fallback in gray-900 circle. Size prop controls dimensions. |
| `components/AppSidebar.tsx` | Fixed sidebar (doesn't scroll with page) · collapse/expand via navbar toggle · state persisted in localStorage · nav items: Home, My ideas, Discover, Profile, Settings · user avatar + name at bottom · category filter on /feed when expanded · desktop-only (md:flex) |
| `components/BottomNav.tsx` | Mobile-only (md:hidden) fixed bottom tab bar · shown only when logged in · tabs: Home, Browse, Ideas, Messages (unread badge), Profile · active-tab indicator line at top |
| `app/(app)/layout.tsx` | Client component · listens to sidebar-toggle event · shifts content margin · checks emailVerified on mount: no token = guest (pass through), token + unverified = VerifyEmailWall, token + verified = normal app |
| `RichTextEditor` (in dashboard) | Tiptap: bold/italic/lists/blockquotes/headings + AI polish button |
| `VideoEmbed` | YouTube/Vimeo iframe from URL |
| `ReviewForm` | 5-star picker + textarea, create + edit mode |
| `IdeaCard` | Clean list layout: creator avatar · title · excerpt · genre/category badge · star rating + review count. No poster box. |
| `IdeaActions` | Edit button (creator/admin) · shortlist toggle (producer/admin) |
| `BrowseContent` | Search bar · 4 category underline tabs · genre chips (Content only) · feed_score sorted results · load-more |

---

## FRONTEND — All API Functions (`lib/api.ts`)

`getTopIdeas` · `getIdeaById` · `getIdeasByGenre` · `login` · `register` · `getMe` · `getMyIdeas` · `createIdea` · `updateIdea` · `publishIdea` · `addShortlist` · `removeShortlist` · `checkShortlist` · `getMyShortlists` · `getIdeaShortlisters` · `deleteIdea` · `browseIdeas` · `getFollowingFeed` · `getNotifications` · `getUnreadCount` · `markAllNotificationsRead` · `avatarUrl` · `uploadAvatar` · `deleteAvatar` · `getUserProfile` · `updateProfile` · `followUser` · `unfollowUser` · `checkFollowStatus` · `getUserFollowers` · `getUserFollowing` · `startOrGetConversation` · `getConversations` · `getMessageThread` · `sendMessage` · `getMessageUnreadCount` · `adminGetAllUsers` · `adminSetRole` · `adminDeleteUser` · `assistWriting` · `assistWritingSelection` · `generateVisualPitch` · `getVisualPitch` · `getRecommendations` · `getMyScoutRequest` · `adminGetScoutRequests` · `adminApproveScoutRequest` · `adminRejectScoutRequest` · `getAiCritic` · `adminUnpublishIdea` · `adminForceVerify` · `adminGetReviewsByIdea` · `adminDeleteReview`

---

## OAUTH PROVIDERS

| Provider | Status | Notes |
|---|---|---|
| Google | ✅ Active | Credentials in ~/.env on EC2. Authorized JS origin: https://www.criticast.com. Redirect URI: https://api.criticast.com/login/oauth2/code/google |
| GitHub | ✅ Active | Credentials in ~/.env on EC2 |
| Facebook | ⚠️ Built, needs credentials | Create app at developers.facebook.com → add to ~/.env on EC2 as FACEBOOK_CLIENT_ID + FACEBOOK_CLIENT_SECRET. Redirect URI: https://api.criticast.com/login/oauth2/code/facebook |
| X (Twitter) | ⚠️ Built, needs credentials | Create app at developer.twitter.com → add to ~/.env on EC2 as TWITTER_CLIENT_ID + TWITTER_CLIENT_SECRET. Note: Twitter does not return email — synthetic placeholder used. Redirect URI: https://api.criticast.com/login/oauth2/code/twitter |

---

## EMAIL (Resend)

- From: noreply@criticast.com
- **Verification email** — sent on register, 24h token link → `https://criticast.com/verify-email?token=`
- **Shortlist notification** — sent to creator when a Scout shortlists their idea, links to idea page
- **Scout access request** — sent to support@criticast.com when a user requests Scout role via settings
- Fails silently if `RESEND_API_KEY` not set

---

## IN-APP NOTIFICATIONS

- Bell icon in Navbar with unread count badge
- Shows all notifications in dropdown; clicking bell marks all as read
- Triggered on: idea shortlisted (SHORTLISTED) · idea reviewed (REVIEWED) · creator followed (FOLLOWED) · creator publishes idea and notifies followers (NEW_IDEA)
- Backend: NotificationController + NotificationService + Notification entity

---

## INTEGRATION TESTS (27 passing)

- `AbstractIntegrationTest` — singleton Testcontainers PostgreSQL, TRUNCATE before each test
- `AuthControllerTest` (10 tests)
- `IdeaControllerTest` (10 tests)
- `ReviewControllerTest` (6 tests)
- `AppTests` (1 test)

---

## KNOWN ISSUES / TYPE INCONSISTENCIES

- ~~`types/index.ts` — `Idea.status` typed as `string`~~ — fixed: now `"DRAFT" | "PUBLISHED"`. `AiInsight` interface added.

---

## UI REDESIGN — May 2026

Shipped 2026-05-29/30. Full blue brand accent pass across all pages.

### Brand
- Primary color: `blue-600 → indigo-500` gradient (buttons, active states, accents)
- All black buttons (`bg-black`) replaced with blue gradient
- All user avatar initials circles: `bg-blue-600`
- Active tabs/pills: `blue-600` text + border
- Unread badges (messages, notifications, bottom nav): `blue-600`
- Radio/checkbox accents: `accent-blue-600`
- Sidebar active nav item: `bg-blue-50 text-blue-700`

### Landing Page (full redesign — updated June 3 2026)
- 4-section snap-scroll on all viewports (`100dvh`, `scroll-snap-stop: always`)
- Section 1: Hero — line-by-line clip-path headline reveal + floating mock idea cards over CSS gradient
- Section 2: "What Criticast offers" — 3 pillar cards (whileInView stagger)
- Section 3: "Four categories" — 2×2 grid with 3D spring tilt on hover
- Section 4: "How it works" — 3 steps + CTA + footer, vertically centered
- No Three.js — all animations CSS/Framer Motion, no WebGL
- Bouncing scroll hint arrow on hero
- **June 3:** Hero headline font changed to `5.5vw` on mobile (was `text-4xl`/36px) — each of the 2 headline lines now fits on a single row instead of wrapping to 4 visual rows
- **June 3:** Section centering switched from flexbox `justify-content:center` to CSS grid `align-content:center`; footer pinned to bottom of last section

### Co-Write — Undo Last Append (June 3 2026)
- "Clear" button in the Story panel replaced with "↩ Undo last" on both web and mobile
- Only appears after clicking "+ Add to story"; restores story to pre-append state and disappears (single-level undo)
- No more risk of accidentally wiping the entire story — direct edits to the textarea are unaffected
- Web: `app/(app)/write/story/[id]/page.tsx` · Mobile: `app/co-write/[id].tsx`

### Files Updated
`app/page.tsx` · `components/HeroCTA.tsx` · `components/Navbar.tsx` · `components/AppSidebar.tsx` · `components/BottomNav.tsx` · `components/IdeaCard.tsx` · `components/ReviewForm.tsx` · `app/(app)/feed/page.tsx` · `app/(app)/browse/BrowseContent.tsx` · `app/(app)/dashboard/page.tsx` · `app/(app)/settings/page.tsx` · `app/(app)/ideas/[id]/IdeaContent.tsx` · `app/about/page.tsx` · `app/help/page.tsx` · `app/onboarding/page.tsx` · `app/login/email/page.tsx` · `app/register/email/page.tsx`

---

## WHAT IS NOT BUILT YET (Backlog)

| Feature | Priority | Notes |
|---|---|---|
| ~~Onboarding — category interest picker~~ | ✅ Done | 2-step flow: step 1 = role picker, step 2 = category interest (Everything/Content/Business/Product/Creative). Category saved to localStorage, redirects to /feed?category= on finish. |
| ~~Creator analytics~~ | ✅ Done | view_count on Idea entity (incremented on each getIdeaById). IdeaResponseDto includes viewCount + shortlistCount. Dashboard shows summary stats bar (total views/reviews/shortlists) + per-idea counts inline. |
| ~~Direct messaging~~ | ✅ Done | Conversation + Message entities, V14 migration, 5 backend endpoints. Frontend: /messages list + /messages/[id] thread, chat icon in navbar with unread badge, Message button on shortlisted ideas in dashboard. |
| ~~Follow creators~~ | ✅ Done | Follow entity, V15 migration, FollowService + FollowController. Publish notifies followers (NEW_IDEA). Frontend: follow/unfollow on profile page. |
| ~~User profiles~~ | ✅ Done | Bio + social links (website/YouTube/Instagram/Facebook/X) on users. GET /api/users/{id}/profile public. /profile/[id] page. Settings extended with bio + socials. Creator name on idea page links to profile. |
| Scout role via self-signup | Decided: request-only | Scout is excluded from register + onboarding. Users request via Settings "Become a Scout" section — email sent to admin for review. |
| ~~Admin delete user~~ | ✅ Done | Trash icon per row with confirmation. Cascades: refresh tokens → reviews → ideas → user (DB cascades rest). Cannot delete own account. |
| ~~Feed score ranking~~ | ✅ Done | Composite score: bayesian_avg × log(engagement) × freshness + producer_signal + velocity. V18 migration. Nightly decay job at 03:00. |
| ~~Admin panel — idea moderation~~ | ✅ Done | Ideas tab in admin panel: list all ideas (any status), search by title, delete any idea (DRAFT or PUBLISHED). Backend: GET /api/ideas/admin/all (ADMIN only) + admin bypasses DRAFT-only restriction on delete. |
| ~~CritiScore Rating System~~ | ✅ Done | Bayesian weighted score (Scout = 1.3×) cached in ideas.critiscore + critiscore_label. Labels: Acclaimed / Divisive (null if < 2 reviews). Recalculated on every review. V29 migration. CritiScoreService. |
| ~~AI Co-Write Feature~~ | ✅ Done | `/write` entry page + `/write/story/[id]` co-write screen. 3 AI modes: (1) grammar fix → + Add to story, (2) modify instruction → + Add to story, (3) remove/delete instruction → ↺ Replace story. storyContent sent with every message. Persistent sessions (V27). Mobile: `/co-write/[id]`. Edit mode picker on both web and mobile. |
| **Android Play Store Launch** | **Priority** | $25 Google Play Console one-time fee → EAS production AAB build → store listing (icon, feature graphic, screenshots, description) → submit. Code is ready. See Android Launch Prep section below. |
| ~~Terminology Renames (web)~~ | ✅ Done June 10 2026 | "reviews"→"critiques" across all counts, labels, role descriptions, about/help copy. "Pitch an idea"→"Create"/"Share"/"Post" in all CTA/nav/copy. Category-aware description labels, "Edit idea"→"Edit", "Short Story"→"Story" all already done previously. 9 files, frontend commit 620860f pushed to Vercel. |
| **Originality Score** | **Next** | AI checks story/idea against known works. Score 0–100, labels Original/Inspired/Derivative. 10% weight in CritiScore. STORY + CONTENT only. Auto-runs on publish. Creator sees breakdown + "Help me rewrite this" suggestions. V28 migration. |
| Video/script file upload | Low | Currently only YouTube/Vimeo URLs supported. No file upload. |
| ~~AI idea strength score~~ | ✅ Done (needs ANTHROPIC_API_KEY in ECS) | AI-generated 1–10 score stored in ai_insights.strength_score (V19). Color-coded badge on idea pages. Add ANTHROPIC_API_KEY to task-definition.json to activate. |
| ~~Collaboration system~~ | ✅ Done (needs ANTHROPIC_API_KEY) | V20 migration: skills TEXT on users, collaborations table. AI validates skills (CollaborationService calls Claude API). Non-creators can express interest with a role (free text, AI-validated). Creator sees private collaborator list. Collaboration count shown on idea cards. |
| ~~Bot protection~~ | ✅ Done | Cloudflare Turnstile CAPTCHA on /register page. Site key hardcoded (env var wasn't reaching runtime). Server-side verified via siteverify API in AuthService. Free tier 1M checks/month. |
| ~~Email verification enforcement~~ | ✅ Done | Backend: EmailVerificationFilter blocks authenticated unverified users on protected endpoints (returns 403 EMAIL_NOT_VERIFIED). CustomUserDetails carries emailVerified flag — no extra DB query. Frontend: AppLayout shows a full-screen VerifyEmailWall with resend button for logged-in unverified users. Guests pass through freely to see truncated idea previews. |
| ~~Role rename~~ | ✅ Done | VIEWER→CRITIC, PRODUCER→SCOUT across full stack. V21 migration. Scout is request-only (email to admin). About page updated with Creator/Critic/Scout descriptions. |
| Custom Scout collections | Low | Multiple shortlists/collections per Scout. Currently one global shortlist per Scout. |
| Custom email inbox | ✅ Done (free tier) | support@criticast.com set up via ImprovMX (forwarding) + Gmail Send As. Used for Scout request notifications and AWS account. |
| ~~Activate Facebook OAuth~~ | ✅ Done | App created at developers.facebook.com (App ID: 758533433893864). Facebook Login use case, redirect URI set, credentials added to EC2 .env. Working in dev mode — needs App Review + Business Verification to go public. |
| ~~Activate X (Twitter) OAuth~~ | ✅ Done | App created at developer.twitter.com. OAuth 2.0 enabled, callback URI set, Client ID + Secret added to EC2 .env. Working in development mode. |
| ~~GitHub OAuth~~ | ✅ Done | OAuth App already existed, updated callback URL from old Render URL to https://api.criticast.com/login/oauth2/code/github. New client secret generated, credentials updated on EC2. |
| ~~Visual Pitch Builder~~ | ✅ Done | AI generates a category-specific animated slide deck from idea content. POST /api/ideas/{id}/visual-pitch (generates + caches), GET /api/ideas/{id}/visual-pitch (serve). Frontend: `✦ Visual Pitch →` link on idea page → full-screen immersive page at `/ideas/[id]/pitch` with Framer Motion v12 (directional slide transitions + blur, staggered children, spring dot resize, mouse parallax, 3D tilt, film grain, typewriter on title). V22 migration. |
| ~~AI Character Extraction~~ | ✅ Done | Reads story/content text → extracts 2–5 characters (name, role, description, traits[], keyScene, arc) via Groq. Cached in ideas.characters_json (V30). POST /api/ideas/{id}/characters (auth, CHARACTER_EXTRACT 3/day) + GET (public). Frontend: `◈ Characters →` link on idea page (STORY/CONTENT only) → full-screen cinematic character showcase at `/ideas/[id]/characters`. |
| ~~CREATIVE category removed~~ | ✅ Done | CREATIVE retired across full stack. V31 migrates existing ideas to CONTENT. IdeaCategory enum updated. VisualPitchService switch updated. All frontend pages/components/filters/palettes cleaned (16 web files, 6 mobile files). |
| ~~Recommendations on feed~~ | ✅ Done | New "✦ Recommended" tab on /feed. Calls GET /api/ideas/recommendations (lazy-loaded, cached per session). Shows AI reason below each card in indigo italic. Empty state prompts user to review ideas first. |
| ~~Scout request — DB + admin panel~~ | ✅ Done | ScoutRequest entity + V23 migration. Requests saved to DB on submit (duplicate guard: one PENDING per user). GET /api/users/me/scout-request returns current status. Admin: GET /api/users/admin/scout-requests (filter by ALL/PENDING/APPROVED/REJECTED), POST approve/reject (approve also sets role to SCOUT). Frontend: "Scout Requests" tab in admin panel with amber badge for pending count + approve/reject buttons. Settings shows "Request pending review" badge instead of form if already submitted. |
| ~~Medium-style Tiptap editor~~ | ✅ Done | BubbleMenu on text selection (Bold, Italic, H2, H3, Quote, ✦ Polish) + FloatingMenu on empty lines (Heading, Subheading, Bullet, Numbered, Quote, Divider). Word count at bottom. "✦ Polish all" in footer. Selection-based AI polish (200-word guard). Imported from `@tiptap/react/menus` (v3). Floating UI options not Tippy. |
| ~~Selection-based AI polish~~ | ✅ Done | assistWritingSelection() in api.ts sends `selectionOnly: true` flag. Backend selects shorter 1500-token prompt with phrase-level instructions. 200-word guard alerts user to use "Polish all" for long selections. |
| ~~AI prompts — Indian industry~~ | ✅ Done | Both AI writing prompts updated to target Indian film/OTT industry (Netflix India, Prime Video, Hotstar, ZEE5, SonyLIV). AI Critic and other prompts follow same convention. |
| ~~Story-aware AI polish~~ | ✅ Done | STORY category uses dedicated prose-editor prompt (not pitch prompt) + 8000 token output limit (was 2048 — full stories were truncated). category field added to AssistRequestDto; passed from both dashboard and EditIdeaForm. |
| ~~Short Story Publishing~~ | ✅ Done | New STORY IdeaCategory. V25 migration: word_count column. Backend auto-computes word count from HTML on create/update. Genre filter works for STORY same as CONTENT. AI Critic for STORY uses prose prompts: Literary Critic / Publisher / Adaptation Scout (Indian literary market). Visual Pitch for STORY generates story overview deck (premise → themes → craft → adaptation potential). Frontend: Stories tab in Browse, word count badge on cards and detail page, genre shown for STORY in forms, video URL hidden for STORY, AI Critic cards show prose labels, Stories option in onboarding. |
| ~~Genre filter bug~~ | ✅ Done | Business/Product/Creative ideas were showing under genre filters. Fix: (1) frontend stops sending genre for non-CONTENT categories, (2) backend scopes genre query to CONTENT category only, (3) V24 migration resets genre=DRAMA on existing non-CONTENT ideas to OTHER. |
| ~~AI Critic~~ | ✅ Done | Backend: AiCriticService (3 separate Groq calls — harsh critic, producer, investor, 600 tokens each), AiCriticResponseDto, POST /api/ideas/{id}/ai-critic (owner or admin only). Frontend: "AI Critic" section on idea page (creator only) with Get Critique / Re-critique button → 3 color-coded cards (red/harsh critic, amber/producer, green/investor). |
| ~~Admin extras — unpublish, force verify, delete review~~ | ✅ Done | Backend: PATCH /api/ideas/{ideaId}/unpublish (ADMIN), POST /api/users/{id}/force-verify (ADMIN), GET /api/reviews/admin/idea/{ideaId} (ADMIN), DELETE /api/reviews/admin/{reviewId} (ADMIN). Frontend: Unpublish button on published ideas in Ideas tab, Force Verify button (amber pill) on unverified users, new Reviews tab (enter Idea ID → load reviews → delete). |
| ~~Auto-save drafts~~ | ✅ Done | EditIdeaForm debounces changes and auto-saves every 30s. Shows "Auto-saving…" / "Saved" / "Auto-save failed" status in header. Manual Save Changes still available. Timer cleared on manual save. |

---

## AI PLATFORM ROADMAP

Criticast is being evolved into a full AI-powered idea validation platform. All features use the shared `AiClient.java` (Groq API, llama-3.3-70b-versatile, free tier) — active in production. ANTHROPIC_API_KEY is also in `.env` on EC2 for a future switch back to Claude.

### Already Built
| Feature | Status |
|---|---|
| AI insights (summary, sentiment, key themes, strength score 1–10) | ✅ Live (Groq, active) |
| AI writing assistant (polish pitch in Tiptap editor) | ✅ Live (Groq, active) |
| Audio transcription (Groq Whisper whisper-large-v3-turbo) | ✅ Live (Groq, active in prod) — POST /api/ai/transcribe |
| AI skill validation (collaboration system) | ✅ Live (Groq, active) |
| AI personalized recommendations | ✅ Live (Groq, active in prod) |
| Visual Pitch Builder | ✅ Live (Groq, active in prod) — category-specific animated slide deck from idea content |

### Planned AI Features (priority order)
| Feature | Description |
|---|---|
| ~~AI Insights quality gate~~ | ✅ Done | POST /insights returns 400 if <5 reviews or <50 views. GET /insights always returns 200 with gate progress fields (gateUnlocked, currentReviews, currentViews, requiredReviews, requiredViews). Frontend can show locked state with progress bar. |
| ~~AI Pitch Builder~~ | ✅ Done June 8 2026 — POST /api/ai/pitch-builder, 5 credits/day (PITCH_BUILDER). Web: collapsible "✦ Generate from notes" panel in new-idea form (hidden for STORY). Mobile: "✦ Generate" toggle next to description label. |
| **Idea Momentum Tracking** | Track strength score over time as reviews come in. Show a graph on the idea page. |
| **AI Matchmaking** | Automatically match Creators with Collaborators based on what the idea needs vs what people's skills are. |
| **AI Scout** | AI continuously browses ideas and flags high-potential ones to human Scouts. Weekly curated shortlist. |
| **Market Fit Analysis** | AI analyses all ideas in a category and surfaces gaps and opportunities. |
| **Trend Detection** | Identify which genres, themes, and categories are gaining traction. |
| **Pitch-to-Script** | For content ideas — AI expands a shortlisted idea into a full treatment or episode outline. |

---

## PLAN OF ACTION — BUSINESS, REVENUE & MOBILE

> Last updated: April 2026. Revisit every 3 months.

---

### MOBILE APP — IN PROGRESS (April 2026)

**Stack:** Expo (React Native) + Expo Router — no paid Expo services, test via Expo Go on device.

**Repo:** ~/Developer/criticast-mobile (created, running on device via Expo Go)

**Backend:** 100% reusable — all 40+ REST endpoints, JWT auth, stateless. Zero backend changes needed.

**What gets reused from web:**
- `lib/api.ts` (ported directly, axios replaced with fetch, SecureStore for JWT)
- `lib/types.ts` (identical types)
- All business logic — auth flow, JWT refresh, feed, browse, ideas, reviews, messaging

**Screens — current build status:**

| Screen | File | Status | Notes |
|---|---|---|---|
| Login | `(auth)/login.tsx` | ✅ Built | Medium-style landing page. OAuth: Google/GitHub/Facebook/X buttons. "Continue with Email" navigates to separate email-login screen. Google uses `prompt=select_account` to force account picker. |
| Email login | `(auth)/email-login.tsx` | ✅ Built | Dedicated email+password screen. Stores token/refreshToken/userId/role in SecureStore. |
| Register | `(auth)/register.tsx` | ✅ Built | Role picker (CREATOR/CRITIC) |
| Feed | `(tabs)/index.tsx` | ✅ Built | For You / Following / ✦ Picks tabs, category pills, infinite scroll |
| Browse | `(tabs)/browse.tsx` | ✅ Built | Search + category filter, load more |
| Write | `(tabs)/write.tsx` | ✅ Built | Category picker, genre picker, TextInput editor, save draft + publish |
| Messages list | `(tabs)/messages.tsx` | ✅ Built | Conversation list with unread count |
| My Profile | `(tabs)/profile.tsx` | ✅ Built | Own profile, ideas list |
| Idea detail | `ideas/[id].tsx` | ✅ Built | Full read, star rating, review submit, shortlist toggle, follow/unfollow |
| Message thread | `messages/[id].tsx` | ✅ Built | Chat thread, send message |
| User profile | `profile/[id].tsx` | ✅ Built | Public profile with follow button |
| Edit profile | `edit-profile.tsx` | ✅ Built | Name, bio, social links |

**Auth:** JWT stored in `expo-secure-store`. OAuth on mobile via `/api/auth/mobile-oauth` deep link flow — Google, GitHub, Facebook, X (Twitter) buttons on login screen. Email/password also supported via separate `email-login.tsx` screen. Role stored in SecureStore at all auth entry points so it's available app-wide without extra API calls.

**Known gaps / not yet built:**
- ~~Notifications screen~~ ✅ Done — Alerts tab (bell icon), type-badged list, mark-all-read on open, tap to navigate to idea or profile
- ~~Edit idea screen~~ ✅ Done — app/ideas/edit/[id].tsx: edit title/description/category/genre, publish drafts. Research Assistant button (STORY category) navigates to `/story-chat/[id]`
- ~~Story Research Chat~~ ✅ Done — `app/story-chat/[id].tsx`: full-screen factual research chat accessible from Edit screen (STORY only). Usage badge (X left, red ≤3), multi-turn history (last 20 messages), daily limit error handling.
- ~~Review comment broken~~ ✅ Done — was a Text component, now proper TextInput
- ~~My Ideas management~~ ✅ Done — publish/edit/delete buttons per idea in profile My Ideas tab
- ~~Avatar upload~~ ✅ Done — expo-image-picker, crop to square, POST multipart to /api/users/me/avatar
- ~~AI Insights on idea detail~~ ✅ Done — gate UI: locked progress bars (reviews/views) when gate not met, Generate button for Scout/Admin only when gate unlocked, full insight card when generated
- ~~AI Critic on idea detail~~ ✅ Done — owner only, 3 cards (story-aware labels), generate/re-critique button
- ~~Visual Pitch on idea detail~~ ✅ Done — generate/regenerate, slides rendered as dark-bg cards
- ~~AI Polish on Write screen~~ ✅ Done — ✦ Polish with AI button, category-aware prompt
- ~~AI Polish on Edit screen~~ ✅ Done — ✦ Polish with AI button added to edit screen
- ~~Role change~~ ✅ Done — Creator ↔ Critic toggle in edit-profile
- ~~Scout request~~ ✅ Done — form in edit-profile, pending/rejected states
- ~~Error states~~ ✅ Done — all catch blocks now show Alert.alert instead of silently failing
- ~~Google OAuth deep link~~ ✅ Done — all 4 providers (Google/GitHub/Facebook/X) on mobile login via `/api/auth/mobile-oauth` deep link flow
- Mobile repo: https://github.com/sudeepchandragowda/criticast-mobile (pushed May 14 2026)

**No subscriptions / paid services used:**
- Expo Go for testing (free)
- EAS Build free tier (400 build-minutes/month) for APK/AAB
- All existing free tier backend (Groq, EC2, RDS) unchanged

---

### ANDROID LAUNCH PREP — May 2026

**Status:** Code fixes done. Ready to run EAS build.

**Fixes applied (2026-05-30):**
- `app.json`: `newArchEnabled` → `false` (new architecture caused crashes on RN 0.81.5)
- `app.json`: `expo-av` plugin config with `microphonePermission`, `expo-image-picker` with `photosPermission` + `cameraPermission` (Play Store requires declared permissions)
- `(auth)/login.tsx`: Terms of Use and Privacy Policy are now tappable links opening `criticast.com/terms` and `criticast.com/privacy` in in-app browser (Play Store requirement)
- `ideas/[id].tsx`: removed `console.error` debug call
- `messages/[id].tsx` + `story-chat/[id].tsx`: Android keyboard behavior changed from `undefined` to `"height"` with `keyboardVerticalOffset: 24` — fixes keyboard covering input on Android

**EAS build config (`eas.json`):**
- `preview` profile → APK (internal testing, sideload)
- `production` profile → AAB (Play Store submission)

**To build preview APK:**
```
cd ~/Developer/criticast-mobile
eas build --platform android --profile preview
```

**To build production AAB:**
```
eas build --platform android --profile production
```

**Play Store submission checklist:**
- [ ] Google Play Console account ($25 one-time)
- [ ] Build production AAB: `eas build --platform android --profile production`
- [ ] App icon: 512×512 PNG (use `assets/icon.png` — already present)
- [ ] Feature graphic: 1024×500 PNG (create before submission)
- [ ] Screenshots: min 2 phone screenshots (1080×1920 or similar)
- [ ] Short description (≤80 chars): "Pitch ideas. Get real critiques. Get discovered by Scouts."
- [ ] Full description: expand from about page copy
- [ ] Privacy policy URL: https://www.criticast.com/privacy (already live)
- [ ] Content rating: fill questionnaire (no violence/adult content)
- [ ] Category: Productivity or Social
- [ ] `eas submit --platform android` after AAB is built (needs service account JSON from Play Console)

---

### REVENUE MODEL

#### Guiding principle
Criticast is a **marketplace with two sides** — Creators (supply) and Scouts/critics (demand). The money is on the Scout side. Scouts are professionals (producers, investors, studio execs) who have budget. Creators are often early in career and price-sensitive. Keep creators free or cheap forever.

---

#### Recommended Model: Freemium + Scout Subscription

**Free tier (Creators and Critics — always free)**
- Submit and publish ideas (unlimited)
- Receive and read reviews
- AI writing assistant (polish pitch)
- Basic AI insight (once per idea, limited regeneration)
- Messaging (initiated by Scout)
- Collaboration interest
- Follow creators

**Scout Pro — paid tier ($29–49/month)**
- Unlimited shortlisting + private collections
- Full AI insights on any idea (generate on demand, not just their own ideas)
- AI Pitch Completeness Check before contacting a creator
- Export shortlist to PDF/CSV
- Priority Scout badge on profile (builds trust with creators)
- Advanced search filters (strength score range, category + genre combo)
- Scout analytics: which ideas they've shortlisted over time, creator response rates

**Creator Pro — optional paid tier ($9–15/month) — build later**
- AI Pitch Builder (bullet points → full structured pitch)
- AI Critic (3-perspective review before publishing — harsh critic, investor, producer)
- Unlimited AI insight regeneration
- Idea Momentum graph (strength score over time)
- Featured placement in browse/discover

**Enterprise / Studio Plan — custom pricing ($200–500/month)**
- Seat licenses for a team of Scouts
- Private label or white-label option (later)
- Bulk idea export and pipeline management
- Dedicated support

---

#### Alternative/Supplementary Revenue Streams (build later)

| Stream | How |
|---|---|
| Transaction fee | If a Creator and Scout close a deal through the platform, take a 3–5% facilitation fee. Hard to enforce but high value. |
| Sponsored idea placement | Studios/brands sponsor a "pitch call" — creators submit ideas for a specific brief. Platform charges the studio. |
| AI credits model | Instead of subscription, sell AI credit packs (e.g., 10 AI insights for $5). Lower friction for occasional users. |
| API access | Let production companies integrate Criticast's idea feed via API. Enterprise pricing. |

---

### LAUNCH STRATEGY — STEP BY STEP

#### Phase 1: Pre-launch
- ✅ AI features active (Groq, free tier, live in prod)
- ✅ Recommendations surfaced on feed ("✦ Recommended" tab)
- ✅ Landing page polished — category pills with tooltips, dual CTA, live stats
- [ ] Set up analytics (Posthog or Plausible — free tier)
- [ ] Seed platform with 20–30 hand-picked users + 5–10 demo ideas with reviews

#### Phase 2: Public launch
- [ ] Product Hunt launch (Tuesday/Wednesday 12:01am PST) + 3-min demo video
- [ ] Post in r/Screenwriting, r/Filmmaking, r/startups, IndieHackers, Hacker News
- [ ] LinkedIn + Twitter/X outreach to filmmakers, founders, content creators
- [ ] Direct outreach to 10 indie production companies — offer free Scout access for feedback

#### Phase 3: Growth
- [ ] SEO — og:title, og:description, og:image on all public idea pages
- [ ] Email drip — "Here's how to get your first review" sent after first publish
- [ ] Referral nudge — when idea is shortlisted, creator gets email with invite link
- [ ] Weekly digest — "Top 5 ideas this week" curated by feed_score

#### Phase 4: Monetization (after ~200 active users)
- [ ] Scout Pro subscription via Stripe ($29–49/month)
- [ ] Gate AI insight regeneration behind Scout Pro
- [ ] Add upgrade prompts at key friction points

---

### HOW LONG SHOULD IT BE FREE?

**3–6 months fully free after public launch.**

Reasoning:
- You need content density first. If Scouts arrive and find 10 ideas, they leave. You need 100+ quality ideas before charging Scouts.
- Free builds word of mouth. Creators tell other creators. Critics tell friends.
- Use free period to learn: which features do Scouts use most? That tells you what to put behind the paywall.
- After 3 months, if you have 50+ Scouts using the platform regularly, introduce pricing with a grandfather offer ("You've been here from the start — 40% off forever if you subscribe this week").

**Never charge Critics.** Reviews are the product. Charging critics kills the supply of feedback which kills the platform.

---

### HOW TO OPTIMIZE FOR GROWTH

#### Activation (getting users to the "aha moment")
- Creator aha moment: first review on their idea
- Critic aha moment: seeing a well-written idea worth reviewing
- Scout aha moment: discovering an idea with strong AI insights + multiple good reviews
- **Optimize:** shorten the path to each aha moment. After register, don't send creators to a blank dashboard — prompt them to publish their first idea in onboarding.

#### Retention
- Email notifications are the biggest retention driver — make sure shortlist, review, follow notifications all land in inbox (not spam)
- Weekly digest email: "Your idea got X views this week" keeps creators coming back even when quiet
- Streak or milestone nudges: "You've reviewed 5 ideas — you're in the top 10% of critics"

#### Virality
- Every published idea page is public and shareable — this is your organic growth engine
- Idea pages should have proper Open Graph meta tags so links look great on Twitter/LinkedIn
- Add a "Share this idea" button on idea pages (Twitter, LinkedIn, copy link)
- Creator shares their own idea → critics find it → loop begins

#### The key metric to watch
**Weekly Active Scouts** — not total signups. If Scouts keep coming back, the platform has value. Everything else (creator signups, review volume) follows from Scout engagement.

---

### NORTH STAR METRICS BY PHASE

| Phase | Focus metric | Target |
|---|---|---|
| Pre-launch | Ideas with ≥3 reviews | 20 ideas |
| Month 1 | Weekly active users | 100 WAU |
| Month 2 | Ideas published | 200 total |
| Month 3 | Scout retention (visit 2+ weeks in a row) | 30 Scouts |
| Month 6 | Paying Scout Pro subscribers | 20 paying |
| Month 12 | MRR | $1,000/month |

---

## SESSION — June 16 2026

### Context Restore After Powercut
- Read memories + PROGRESS.md to restore full session context.
- task-definition.json confirmed: never committed to git, already in .gitignore, credentials are from OLD AWS account (471112903118) — not active.

### Project Overview PDF Rebuilt ✅
- `generate_pdf.py` (ReportLab, Python) regenerated `Criticast_Project_Overview.pdf` with corrected content:
  - Infrastructure: AWS EC2 t3.micro (ap-south-1, 13.205.250.246) + RDS PostgreSQL 16 — NOT Render.com
  - AI provider: Groq API (llama-3.3-70b-versatile), NOT Anthropic Claude (Anthropic is standby)
  - Deploy: manual 3-step scp/SSH process — no automated CI/CD yet
  - Includes all 10 sections: What is CritiCast, Tech Stack, Architecture, DB Migrations, API Reference, CI/CD, AI Features, Security, AI Learning Guide, Feature Status
- Cover page bullets corrected (was still showing Render + Claude Sonnet)

### AI Provider Discussions (no code changes)
- **OpenRouter vs Groq:** OpenRouter gives access to DeepSeek V3 (~4× cheaper than Groq when paid), plus Claude Sonnet, under one API key. No cost difference at free tier. Potential future switch for cost optimization at scale.
- **Video generation feature:** Deferred (API cost $150–420/month at 100 users/day). Building own model not feasible (requires $1M+ compute, 10–50 ML researchers). Revisit when revenue covers API cost. Plan documented in project_state memory.

---

## SESSION — June 10 2026

### Shipped

#### Terminology Renames (web) ✅
- "reviews" → "critiques" everywhere: `DiscoverFeed.tsx`, `profile/[id]/page.tsx`, `onboarding/page.tsx`, `register/email/page.tsx`, `settings/page.tsx`, `about/page.tsx`, `help/page.tsx`, `page.tsx`
- "Pitch an idea" / "pitch your ideas" → "create"/"share"/"post" in role descriptions, about page, help page
- `app/layout.tsx`: site title `"Criticast: Pitch. Review. Discover."` → `"Criticast: Create. Critique. Discover."` + description updated
- `about/page.tsx`: "What you can pitch" → "What you can create", "Start pitching" → "Get started", "AI review" → "AI critique"
- `help/page.tsx`: "How do I pitch an idea?" → "How do I create an idea?", "analyse the reviews" → "analyse the critiques"
- DB schema unchanged — display labels only
- Frontend commit: `620860f` · pushed to Vercel

---

## SESSION — June 8 2026

### Shipped

#### AI Pitch Builder ✅
- `POST /api/ai/pitch-builder` — authenticated endpoint. Body: `{ title, category, notes }`. Returns `{ pitch }`.
- Usage tracked: `PITCH_BUILDER` (5/day). `AiUsageService` map updated.
- `PitchBuilderRequestDto` record: title, category, notes.
- `AiWritingAssistantService.buildPitch()`: Groq call — turns bullet-point notes into a full structured pitch. `AiAssistController` wired to new route.
- Backend commit: `d9d9f3b` · deployed to EC2.
- Web frontend: collapsible "✦ Generate from notes" panel in new-idea form (hidden for STORY — stories use Co-Write).
- Mobile frontend: "✦ Generate" toggle next to description label in `write.tsx`.

---

## SESSION — May 31 2026

### Shipped

#### Pre-Publish AI Review ✅
- V32 migration: `pre_publish_review_json TEXT` + `pre_publish_review_at TIMESTAMP` on ideas
- `PrePublishReviewService`: validates DRAFT status, STORY/CONTENT only, 300+ word count. Fetches top 10 similar published ideas by category+genre as context, builds Groq prompt with platform review history, caches result in DB
- `PrePublishReviewController`: POST (auth, owner-only, usage-tracked PRE_PUBLISH_REVIEW 3/day) + GET (public, returns cached)
- `AiUsageService`: added `PRE_PUBLISH_REVIEW → 3` to daily limits
- `Idea.java`: added `prePublishReviewJson` + `prePublishReviewAt` fields
- `IdeaRepository`: two derived query methods for finding top 10 similar published ideas by category+genre
- Frontend (`EditIdeaForm.tsx`): collapsible panel for STORY/CONTENT DRAFT ideas. Shows word count progress bar (unlocks at 300 words), generates review on demand, displays predicted score range, strengths/improvements grid, Scout potential badge, platform comparison note
- `lib/api.ts`: `generatePrePublishReview` + `getPrePublishReview` functions added

#### Landing Page — Full Premium Redesign ✅
- 4-section snap-scroll (`scroll-snap-type: y mandatory`) using `.landing-container` + `.landing-section` CSS classes
- Snap scroll extended to all viewports (removed `@media (min-width: 1024px)` gate), uses `100dvh` + `scroll-snap-stop: always` for mobile
- Hero: editorial headline with line-by-line clip-path reveal (Active Theory signature move), floating mock idea cards over CSS gradient background
- Section 2: What Criticast offers (3 pillar cards with whileInView stagger)
- Section 3: Four categories (2×2 grid with 3D tilt on hover via useSpring/useTransform)
- Section 4: How it works + CTA + footer, vertically centered
- New `GeometryCanvas.tsx` component (Three.js icosahedron + dual torus + octahedra + sphere, mouse parallax) — shipped then removed
- New `ParticleField.tsx` component (600 GPU-animated particles via GLSL vertex shader, drift + mouse repulsion) — shipped then removed for performance
- New `CustomCursor.tsx` (dot + lagging ring) — shipped then removed (broke dark-background AI feature pages)
- Scroll velocity 3D tilt (`useScroll + useVelocity → rotateX` with perspective wrapper) — shipped then removed for performance
- **Final state**: zero Three.js on landing page. Hero uses CSS gradients + floating cards. Animations: one-time hero text reveal + `whileInView` fade-ups + hover tilt on category cards. Fast and smooth.
- Copy simplified throughout: removed all marketing-speak headings
- `next.config.ts`: `transpilePackages: ["three"]` added (kept for Visual Pitch which still uses Three.js implicitly)

#### Files Changed
`app/page.tsx` (full rewrite) · `app/globals.css` (snap scroll rules) · `app/layout.tsx` · `components/HeroCTA.tsx` · `components/GeometryCanvas.tsx` (new, unused) · `components/ParticleField.tsx` (new, unused) · `components/CustomCursor.tsx` (new, unused)

---

## SESSION — May 14 2026

### Shipped

#### Messages Mobile Viewport Fix ✅
- **Root cause**: `BottomNav` (z-50) was rendering on top of the conversation thread while typing, eating 56px from the chat area on mobile. The iOS keyboard then compounds this — with both keyboard and BottomNav fighting for space, the send form was effectively unreachable.
- **Fix 1** — `components/BottomNav.tsx`: return null when `pathname.startsWith('/messages/')`. BottomNav now hides inside a conversation thread; user navigates back via the `← Back` link.
- **Fix 2** — `app/(app)/messages/[conversationId]/page.tsx`: replaced `bottom-14 md:bottom-0` + `style={{ top: 65 }}` with `top-[65px] bottom-0` (consistent Tailwind class, no inline style, full height to screen bottom since BottomNav is now absent).
- Result: chat fills the full space between Navbar and screen bottom on mobile; iOS keyboard shrinks the visual viewport and the send form stays visible above the keyboard (iOS 15+ visual viewport behaviour).

#### Mobile App — Android Launch Prep ✅
- `app.json`: `android.package: "com.criticast.app"` + `versionCode: 1` + iOS `bundleIdentifier: "com.criticast.app"` added
- `eas.json`: created with development / preview (APK) / production (AAB) build profiles
- `messages/[id].tsx`: `topBar` `paddingTop` changed from hardcoded 56px → `useSafeAreaInsets().top + 12` (correct for all Android devices)
- Mobile repo pushed to GitHub: https://github.com/sudeepchandragowda/criticast-mobile

#### CREATIVE Category Removal — Backend Cleanup ✅
- `IdeaCategory.java`: CREATIVE enum value removed (CONTENT · BUSINESS · PRODUCT · STORY remain)
- `CharacterExtractionService.java`: error message updated (removed "and Creative" from allowed categories)
- `CollaborationService.java`: AI skill-validation prompt updated to list 3 domains (Content, Business, Product — no longer mentions Creative)
- `V31__remove_creative_category.sql`: migration migrates existing CREATIVE ideas → CONTENT

---

## SESSION — May 10 2026

### Shipped

#### Immersive Full-Screen Visual Pitch ✅ (`/ideas/[id]/pitch`)
- New page at `app/ideas/[id]/pitch/page.tsx` (outside `(app)` route group — no navbar/sidebar)
- `position: fixed; inset: 0; z-index: 9999` — full viewport overlay, covers root layout's Navbar/Footer without restructuring routes
- Per-category dark **radial gradient** backgrounds: indigo (CONTENT) · emerald (BUSINESS) · violet (PRODUCT) · amber (CREATIVE)
- **Cinematic typography** using `clamp()` — fluid from mobile to 4K (heading: clamp 3rem–7rem, body: clamp 1.4rem–2.75rem)
- **CSS keyframe slide transitions** — next slide: from-bottom, previous: from-top, spring easing (0.45s cubic-bezier(0.22, 1, 0.36, 1))
- Right-side **dot navigation** on desktop (pill grows vertically when active), horizontal pill dots on mobile
- Keyboard `← →` navigation + `Esc` to exit; swipe up/down on mobile (touch events)
- Creators can **generate pitch directly from the full-screen page** when no pitch exists yet; Regenerate button for creators
- Fetches idea title + creator check in parallel with pitch load (`Promise.all`)
- `IdeaContent.tsx`: replaced inline PitchView tab with a `✦ Visual Pitch →` link button navigating to `/ideas/[id]/pitch`
- Frontend commit: `3922c4d` · pushed to Vercel → live at www.criticast.com

#### Co-Write — AI instruction & removal support ✅
- **AI now has 3 modes:**
  1. Story text → grammar/clarity/flow fix → `---IMPROVED---` / `---NOTES---`
  2. Modify instruction ("make darker", "rewrite in 1st person", "add tension") → applies to relevant portion → `---IMPROVED---`
  3. Remove/delete instruction ("remove last paragraph", "delete sentence about X", "clear story") → applies to FULL story → `---STORY---` / `---NOTES---`
- `CoWriteMessageDto` now includes optional `storyContent` (max 20,000 chars) — current story panel text sent with every message so AI has context for removal/modification
- `CoWriteResponseDto` gains `story` field (nullable) — populated only for MODE 3 (story-level replacements)
- Backend token limit raised from 600 → 1200 to accommodate full-story responses
- Frontend (web + mobile): amber **"↺ Replace story"** card shown for `---STORY---` responses; **"Clear"** button in story panel with confirmation dialog

#### Co-Write — append & save fixes ✅
- Append (`+ Add to story`) now goes to next line (`\n`) not paragraph break (`\n\n`)
- After append: story textarea auto-scrolls to bottom and cursor moves to end
- Save converts plain-text newlines → HTML `<p>` tags before saving to `updateIdea` — displays correctly on idea detail page
- Reader mode fixed: `</p>` → `\n`, `<br>` → `\n` before stripping HTML tags (both web + mobile)
- Description display on mobile idea detail also fixed with same HTML-to-text conversion

#### Co-Write — edit mode picker (web + mobile) ✅
- Clicking **Edit** on a STORY idea shows two inline option cards instead of navigating directly:
  - **✦ Co-write** → `/write/story/[id]` (web) / `/co-write/[id]` (mobile)
  - **Normal editor** → opens `EditIdeaForm` inline (web) / navigates to `/ideas/edit/[id]` (mobile)
- Non-STORY ideas unchanged

#### Mobile Co-Write screen ✅ (`app/co-write/[id].tsx`)
- Full co-write screen for mobile: chat FlatList + Story modal
- Loads idea + co-write history + AI usage on mount
- AI response renders: **Improved card** (+ Add to story) or **Story Updated card** (↺ Replace story) + Notes bubble
- Story modal: full-screen TextInput, Save + Clear buttons
- Usage badge (remaining/limit, red ≤ 3), daily limit Alert

---

## SESSION — May 9 2026

### Shipped (post-May 3 backend commits)

#### CritiScore Rating System ✅
- `CritiScoreService`: Bayesian weighted average (Scout 1.3×), consensus label (Acclaimed/Divisive)
- Recalculates on every review via `ReviewService`
- V29 migration: `critiscore DOUBLE PRECISION` + `critiscore_label VARCHAR(20)` on ideas
- V29 was run before V27 — Flyway `outOfOrder=true` added to `FlywayConfig.java` to resolve

#### AI Co-Write Feature ✅
- `CoWriteController` + `CoWriteService` — 3 endpoints: GET history, POST message, GET assemble
- AI behavior: grammar + logic assistant. Sends `---IMPROVED---` / `---NOTES---` delimited response
- Never invents content — polishes only what creator wrote, preserves exact intent
- `story_sessions` table (V27): role is "user" | "assistant" | "prose"
- Usage tracked against `STORY_CHAT` (20/day)
- Frontend: `/write` entry page with category picker, `/write/story/[id]` 2-col desktop + mobile overlay layout
- Mobile: fixed overlay (top-16 to bottom-14) — header + chat + story drawer, circular send button

---

## SESSION — May 3 2026

### Shipped Today

#### AI Role Gating + Research Assistant Repositioning (web + mobile)
- **AI Insights** now completely hidden for non-Scout/Admin roles — no locked gate, no progress bars, nothing shown. Only Scouts and Admins see it.
- **"Want to collaborate?"** section hidden for Scout/Admin roles — they are evaluators, not collaborators.
- **Research Assistant** (story chat) moved from idea detail page → **Edit Idea form** (STORY category only). Accessible while actively writing, which is when it's actually useful.
- Research Assistant system prompt rewritten as **pure factual research tool** — answers science, history, geography, technology, culture questions with specific data/numbers. Uses story title + genre only to calibrate technical depth, never to evaluate the story. maxTokens 250→400, history limit 10→20.
- Mobile: Visual Pitch replaced stacked cards with **horizontal swipeable FlatList** + dot indicators + prev/next nav + slide counter (x/total).
- Mobile: Research Assistant entry card moved from idea detail → Edit screen for STORY category.
- All deployed: backend to EC2, frontend to Vercel (criticast.com).

---

### Decided Today — PENDING BUILD

#### 1. Terminology Renames (web first, mobile after approval)

| Location | Old Term | New Term |
|---|---|---|
| Nav / CTA button | "Pitch an idea" | **"Create"** |
| Form field label | "Description" (STORY) | **"Story"** |
| Form field label | "Description" (CONTENT) | **"Concept"** |
| Form field label | "Description" (BUSINESS) | **"Overview"** |
| Form field label | "Description" (PRODUCT) | **"Concept"** |
| Form field label | "Description" (CREATIVE) | **"Brief"** |
| Category label | "Short Story" | **"Story"** (drop "Short" — not limiting) |
| Reviews section | "Reviews" / "Leave a review" | **"Critiques"** / **"Leave a critique"** |
| Reviews count | "X reviews" | **"X critiques"** |
| Edit form heading | "Edit idea" | **"Edit"** |
| Empty state | "No reviews yet. Be the first!" | **"No critiques yet. Be the first!"** |
| Mobile review section | "Leave a review" | **"Leave a critique"** |

DB enum `STORY` stays unchanged. Only display labels change. `description` column in DB stays — only frontend labels change.

---

#### 2. CritiScore Rating System (replace 5-star)

**Replaces** the current 5-star rating across the whole platform.

**Formula:**
```
CritiScore = Bayesian_Weighted_Average(role_weighted_scores) 
           + Consensus_Modifier
```

**Three components:**

| Component | How |
|---|---|
| Role weight | Critic review = 1×, Scout review = 2× |
| Bayesian confidence | Low review count pulled toward platform mean. Prevents gaming by 2-friend 5-stars. As reviews accumulate, score earns its true position. |
| Consensus Signal | Calculate variance across reviews. Labels: **Acclaimed** (high score + low variance), **Divisive** (high variance — splits opinion), **Promising** (medium score + low variance), **Emerging** (too few reviews to call) |

**Display:**
```
CritiScore  8.4  ·  Acclaimed
Based on 34 critiques  ·  4 Scout critiques
```

**DB changes needed:**
- Reviews table: existing `rating` column (1–5) stays — CritiScore is computed, not stored raw.
- Add `critiscore DOUBLE` + `critiscore_label VARCHAR(20)` to ideas table (cached computed score, recalculated on each new review).
- New migration: V29.

---

#### 3. AI Co-Write Feature (story writing via conversation)

**The concept:** Instead of a blank editor, creator narrates their story phrase by phrase as chat messages. AI acts as a curious, engaged collaborator — acknowledges what was written, asks 1–2 sharp logical questions, makes educated guesses about real places/people/contexts.

**Example AI behavior:**
> Creator: "Pritham met Sita at a coffee bar in Koramangala."
> AI: "Nice setup! A few things to anchor this — is this the Dyu Art Cafe in Koramangala, or a fictional place? And how did they end up at the same table — did they know each other, or is this a chance encounter?"

**Two writing modes for STORY (creator picks on entry):**
1. **✦ Co-write with AI** — conversational, AI-assisted, session saved
2. **Write it yourself** — existing normal editor, unchanged

**Entry flow:**
- Clicking "Create" → new `/write` page: "What do you want to create?" + category cards
- STORY category → shows two mode options (Co-write / Normal editor)
- Other categories → go straight to normal create flow (existing behavior)

**Co-write screen (`/write/story/[id]`):**
- 2-column layout: chat on left, "Story so far" live preview on right
- Creator types fragments as chat messages
- AI responds with acknowledgment + logical questions
- "Story so far" panel assembles all creator's messages in sequence
- "Save story" button → compiled story shown for review/edit → saves to description field
- Session is **persistent** — creator can close and return, session resumes

**Resume experience:**
- On return, last few turns sent to AI → generates contextual opener:
  > "Welcome back! Last time, Pritham and Sita had just met at the coffee bar and ordered drinks. What happens next?"

**Backend needed:**
- V27 migration: `story_sessions` table (id, idea_id, role VARCHAR(10), content TEXT, created_at TIMESTAMP)
- `StorySession` entity + `StorySessionRepository`
- `CoWriteService`: `getSession()`, `sendMessage()`, `generateResumePrompt()`, `assembleStory()`
- `CoWriteController`: `GET /api/ideas/{id}/co-write` (history), `POST /api/ideas/{id}/co-write` (send), `GET /api/ideas/{id}/co-write/assemble` (compiled story)
- AI system prompt: curious listener + educated guesser about real places/people/contexts
- AI usage tracking: co-write messages count toward `STORY_CHAT` daily limit

**Frontend needed:**
- New `/write` entry page (What do you want to create?)
- New `/write/story/[id]` co-write page (2-column, chat + preview)
- Update Create button label → "Create"
- Update dashboard "Pitch an idea" CTA

**Mobile:** Build after web is approved.

---

#### 4. Originality Score (AI-powered, STORY + CREATIVE only)

**What it does:** LLM analyzes story/idea content against its training knowledge of books, films, scripts, and stories. Returns an originality score + breakdown.

**Score:** 0–100 → Labels: **Original** (80+) / **Inspired** (55–79) / **Derivative** (<55)

**What the creator sees (click to expand):**
- Works it resembles (with specific explanation of what's similar)
- Which elements ARE original (what's working)
- Which elements brought the score down
- **"Help me rewrite this"** button → AI generates targeted rewrite suggestions for derivative elements only (not rewriting the whole story)

**Impact on CritiScore:**
```
CritiScore = (Critic/Scout weighted score × 90%) + (Originality Score × 10%)
```
Penalty is real but never dominant. Great execution still scores well despite derivative elements.

**When it runs:** Auto-runs silently on publish. Creator can re-trigger after rewrites.

**Categories:** STORY and CREATIVE only. Business/Product originality is expected and not penalised.

**Backend needed:**
- V28 migration: add `originality_score INT`, `originality_analysis TEXT`, `originality_checked_at TIMESTAMP` to ideas table
- `OriginalityService`: calls Groq, returns JSON (score, similarWorks[], derivativeElements[], originalElements[], verdict)
- Hook into `publishIdea()` — runs async on publish
- New endpoint: `POST /api/ideas/{id}/originality` — manual re-check
- `GET /api/ideas/{id}/originality` — return stored result

**Frontend needed:**
- Originality badge on idea detail (creator-only view)
- Expandable breakdown panel
- "Help me rewrite" → calls AI with derivative elements as context

---

## RECENT COMMIT HISTORY

### May 10 2026 (backend)
```
736db07  feat: co-write AI can remove/modify story — storyContent context + ---STORY--- response
1098bf1  feat: co-write AI now executes story instructions (darken, rewrite, add tension, etc.)
```

### May 10 2026 (frontend)
```
7c5c35d  feat: co-write — story removal/replacement UI (Replace story button, Clear button)
65f4898  feat: show edit mode picker for STORY ideas — Co-write or Normal editor
d6ce91e  fix: save co-write story as HTML paragraphs; fix reader mode line breaks
e3c9577  fix: co-write append scrolls story to bottom and moves cursor to end
87239a5  fix: co-write append adds phrase on new line, not new paragraph
```

### May 4–9 2026 (backend)
```
b458ae3  fix: Co-Write returns improved version + notes, never auto-writes to story
bc19f42  fix: Co-Write is grammar+logic assistant, never invents story content
834f8f2  feat: Co-Write dual-response — prose + conversational reply as separate outputs
847607b  fix: co-write AI now writes polished prose instead of asking questions
406b7ea  fix: enable outOfOrder=true in Flyway to allow V27 after V29
9386cc2  feat: AI Co-Write — persistent co-write sessions for STORY ideas
303a056  feat: CritiScore — Bayesian weighted rating with Acclaimed/Divisive labels
```

### May 3 2026
```
Backend:  10e7595  feat: Research Assistant — pure factual research system prompt (story-chat)
Frontend: f3c9930  feat: move Research Assistant to editor, gate AI Insights/Collaborate by role
Mobile:   86a7212  feat: AI Insights Scout-only, cinematic pitch carousel, Research Assistant in editor (local only — no remote)
```

### Frontend (criticast-frontend)
```
b94709b feat: Scout Requests tab in admin panel + pending state in Settings
08eefbe feat: add AI Recommended tab to feed — personalized picks with reason
360857b feat: visual pitch view — Read/Pitch tab on idea page with animated slide deck
bc151ec feat: increase truncation gate height from max-h-44 to max-h-72
5fdaf7e fix: allow guests to browse idea pages — verification wall only for logged-in unverified users
5908f30 feat: block unverified users from app with email verification wall
2d57965 fix: hardcode Turnstile site key — env var not available at runtime in Vercel
e1c3081 feat: rename VIEWER→Critic, PRODUCER→Scout across frontend + Scout request + About page roles
56fb625 feat: Cloudflare Turnstile CAPTCHA on register page
49c35ca feat: collaboration system frontend — skills on profile, show interest on ideas, count on cards
93552fe feat: profile picture crop/reposition on settings page
3c21fab feat: show AI strength score badge on idea page + typed AiInsight + fix Idea.status type
753fb08 feat: admin idea moderation tab — list all ideas, search by title, delete any status
52fcdc0 feat: landing page — category pills, dual CTA, live stats from API
6655461 fix: remove poster box from idea cards — clean list layout
b573210 fix: remove All tab from Discover — 4 category tabs only
c1b841f fix: favicon fills full canvas at 512x512 — fixes tiny logo in Google search
35ea72c fix: remove duplicate Shortlist sidebar item; redesign Discover page filters
7a68026 feat: admin delete user button with confirmation dialog
aec6c24 feat: profile picture upload with avatar display everywhere
84793e0 feat: add bottom tab bar for mobile navigation (Home/Browse/Ideas/Messages/Profile)
44ba506 feat: FOLLOWED notification click navigates to follower profile
e8d5a57 feat: redesign profile page — Medium-style two-column layout with sidebar
315f6b8 feat: clickable followers/following counts on profile with expandable list
807befb feat: show shortlisted-by producers on idea page for creator
e796f6e fix: use clean cog icon for settings in sidebar
2bace47 feat: add avatar header to settings page
6ffec4a fix: responsive landing page — scale heading for mobile, fix footer overlap
55efc5a feat: fixed sidebar with navbar toggle (Medium-style)
fe257ea feat: add collapsible sidebar with Profile link
e8b55e7 feat: show followingCount on profile, add FOLLOWED notification type
3682e10 feat: add user profiles, social links, and follow system (frontend)
1a8cc27 fix: correct timeAgo timestamps by appending Z for UTC parsing
57bd9b2 feat: add 3-second polling for live messages in conversation thread
cb0cd6c feat: add direct messaging frontend (conversations + thread view)
7c455b6 feat: show creator analytics on dashboard
57bdd5d feat: add category interest picker to onboarding flow
b1e5600 feat: add Terms, Privacy, Help pages and fix footer Mission → About
c9e6740 fix: redirect back to idea page after login from truncation gate
a89074b feat: add Facebook and X (Twitter) OAuth buttons on login and register
e531b01 fix: clean up navbar for logged-in users
2466f59 fix: navbar wordmark size, mobile footer stacking, CTA button wrap
49b9ad4 fix: resolve TypeScript error for optional keyThemes length check
c2cf065 fix: fetch idea content client-side so JWT is sent to backend
ca8c06f fix: improve truncation gate — gradient overlaps live text
c343a31 feat: show truncation gate on idea page for unauthenticated visitors
```

### Backend (criticast-backend)
```
8442644 feat: mobile OAuth — /api/auth/mobile-oauth endpoint + deep link redirect in OAuthSuccessHandler
(wip)   feat: audio transcription — POST /api/ai/transcribe via Groq Whisper (whisper-large-v3-turbo), uncommitted
542d82f feat: short story publishing — STORY category, word count, prose AI prompts
44507c7 fix: use findWithCreatorById in AiCriticController to avoid LazyInitializationException
7e3942d feat: AI Critic (3 perspectives) + admin extras (unpublish, force-verify, delete review)
e8c1593 fix: genre filter scoped to CONTENT category — V24 migration cleans bad data, browse query adds category constraint
621200e feat: tune AI polish prompts for Indian film/OTT industry — preserve author voice, target Indian producers
d4005a0 fix: raise selection polish token limit from 512 to 1500
bffeb55 feat: selection-based AI polish — selectionOnly flag, dedicated prompt, 512 token limit
7826452 feat: Scout request system — save to DB, admin approve/reject panel
13466cb feat: switch AI provider to Groq (free tier, llama-3.3-70b-versatile)
5fcd866 feat: switch AI provider from Anthropic to Google Gemini (free tier)
5083448 feat: visual pitch builder — AI generates category-specific slide deck from idea
0d14843 docs: update PROGRESS.md with email verification, Turnstile fix, 600 char preview
53661b7 feat: increase guest preview from 300 to 600 chars
704b8ff feat: rename roles VIEWER→CRITIC, PRODUCER→SCOUT + Scout request + Turnstile CAPTCHA
704b8ff feat: enforce email verification before platform access
9b7fd91 feat: collaboration system — skills on profiles + interest on ideas (V20 migration, AI validation)
58ccec6 feat: AI strength score (1–10) on idea insights — V19 migration, updated prompt, entity, and DTO
e9a7d64 feat: admin idea moderation — GET /api/ideas/admin/all + admin can delete published ideas
da4e92c feat: add public GET /api/stats endpoint — publishedIdeas + totalReviews counts
1abdb3a feat: composite feed_score ranking algorithm
205241e feat: admin delete user — cascades refresh tokens, reviews, ideas, and all relations
18d1e2e feat: profile picture upload — bytea storage, upload/delete/serve endpoints
4dee140 feat: add actorId to notifications — FOLLOWED notification navigates to follower profile
a654b2f feat: add GET /users/{id}/followers and /following endpoints
e874db0 feat: reveal producer name on shortlist — notification + /shortlists/idea/{id}/producers endpoint
4cab329 docs: update PROGRESS.md with sidebar, notification types, UI changes
43980b5 docs: update PROGRESS.md with followingCount and FOLLOWED notification
df1e0b5 feat: add followingCount to profile and FOLLOWED notification
6cdffb8 feat: add user profiles, social links, and follow system
409c44c feat: add direct messaging backend (conversations + messages)
b1f1967 fix: block self-shortlisting own idea for admin and producer roles
243ed6a fix: show analytics on dashboard for all roles with published ideas
c3fa97d fix: skip view count increment for metadata fetch (skipView param)
aba8647 fix: don't count creator's own views in view count
e0a221b feat: add creator analytics (view counts, shortlist counts per idea)
644d907 feat: add Facebook and X (Twitter) OAuth support
99efd80 feat: truncate idea description for unauthenticated requests
d4bb911 feat: add in-app notifications for shortlist and review events
fcc5241 docs: overhaul README with full feature list and roadmap
93e60e4 feat: block self-assignment of Producer role
d09f484 fix: update IdeaResponseDto construction to include category field
b1c3bf7 feat: add idea categories (Content, Business, Product, Creative)
538903e fix: normalize CritiCast to Criticast in email templates and API config
42dadfa feat: replace idea-level shortlist status with private per-producer shortlists
911840e fix: email links directly to idea page on shortlist notification
```
