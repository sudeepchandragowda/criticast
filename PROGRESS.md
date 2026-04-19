# CritiCast — Project Progress Tracker

> Update this file every time a feature is added, changed, or planned.
> When a new session starts, just say "read PROGRESS.md" to get full context instantly.
> After every change: update PROGRESS.md → commit → push to main. Do NOT ask for permission to push. Just do it.

---

## DEPLOYMENT

| Item | Value |
|---|---|
| Backend URL | https://api.criticast.com (AWS ECS Fargate + ALB + RDS PostgreSQL, ap-south-1) |
| Frontend URL | https://www.criticast.com (Vercel) |
| Backend local | ~/Desktop/criticast-backend |
| Frontend local | ~/Developer/criticast-frontend |
| Backend repo | https://github.com/sudeepchandragowda/criticast |
| Frontend repo | https://github.com/sudeepchandragowda/criticast-frontend |

---

## AWS MIGRATION — In Progress

**Target architecture:** ECR → ECS Fargate → RDS PostgreSQL → ALB → Route53 (api.criticast.com)
**Region:** ap-south-1 (Mumbai) — chosen for India/Karnataka target audience
**Frontend:** Stays on Vercel

### AWS Account
| Item | Value |
|---|---|
| Account ID | 471112903118 |
| Root email | (your personal email) |
| IAM user | criticast-admin |
| Region | ap-south-1 (Mumbai) |

### IAM User (criticast-admin)
- ✅ Created with console access + custom password
- ✅ Policies attached: AmazonEC2FullAccess, AmazonRDSFullAccess, AmazonECS_FullAccess, AmazonEC2ContainerRegistryFullAccess, ElasticLoadBalancingFullAccess, CloudWatchFullAccessV2, IAMFullAccess
- ✅ Access keys created + AWS CLI configured (`aws configure` done, region ap-south-1, output json)
- ✅ CLI verified: `aws sts get-caller-identity` returns criticast-admin

### ECR (Elastic Container Registry)
- ✅ Repository created: `criticast-backend`
- ✅ Repository URI: `471112903118.dkr.ecr.ap-south-1.amazonaws.com/criticast-backend`
- ✅ Docker image built (multi-stage: Maven build → JRE runtime) and pushed to ECR
- ✅ Image tag: `471112903118.dkr.ecr.ap-south-1.amazonaws.com/criticast-backend:latest`

### RDS (PostgreSQL)
- ✅ Instance created: `criticast-db`
- ✅ Engine: PostgreSQL 16 · db.t3.micro · 20GB gp2 · ap-south-1
- ✅ DB name: `criticastdb` · Master user: `criticast`
- ✅ Status: `available`
- ✅ Publicly accessible: true (will lock down via Security Group after ECS setup)
- ⏳ Endpoint: run `aws rds describe-db-instances --db-instance-identifier criticast-db --query 'DBInstances[0].Endpoint.Address' --region ap-south-1` to retrieve

### ECS Fargate
- ✅ Execution role created: `ecsTaskExecutionRole` (ECR pull + CloudWatch logs)
- ✅ Cluster created: `criticast-cluster`
- ✅ Task definition registered: `criticast-backend:2` (cpu 512, memory 1024, port 8080)
- ✅ Fargate service running: 1/1 tasks healthy
- ✅ All 19 Flyway migrations applied on first boot
- ✅ Verified: `curl http://13.200.19.239:8080/api/stats` returns `{"publishedIdeas":0,"totalReviews":0}`
- Note: ECS public IP changes on every redeploy — ALB needed for stable URL

### Security Groups
- ECS SG: `sg-0507f685d7a6a8648` — inbound 8080 from 0.0.0.0/0, all outbound
- RDS SG: `sg-03287c3846f296ea7` — inbound 5432 from ECS SG + VPC CIDR 172.31.0.0/16

### ALB (Application Load Balancer)
- ✅ ALB created: `criticast-alb`
- ✅ ALB DNS: `criticast-alb-1925678597.ap-south-1.elb.amazonaws.com`
- ✅ ALB SG: `sg-0e2142f73d003a618` — inbound 80 + 443 from 0.0.0.0/0
- ✅ Target group: `criticast-tg` — HTTP 8080, health check `/actuator/health`
- ✅ HTTP listener (port 80) → forwards to target group
- ✅ HTTPS listener (port 443) → forwards to target group with ACM certificate
- ✅ ACM certificate issued for `api.criticast.com`
- ✅ ECS service recreated with ALB attached
- ✅ Verified: `curl https://api.criticast.com/api/stats` (pending DNS propagation)

### Next Steps (in order)
1. ✅ Authenticate Docker to ECR + build + push image
2. ✅ Create RDS PostgreSQL instance (ap-south-1, db.t3.micro)
3. ✅ Create ECS execution IAM role
4. ✅ Create ECS cluster + task definition + Fargate service — backend live
5. ✅ Create ALB + target group + HTTP/HTTPS listeners
6. ✅ ACM certificate issued for api.criticast.com
7. ✅ Squarespace `api` CNAME → ALB DNS
8. ✅ Verified https://api.criticast.com/api/stats works
9. ✅ Vercel NEXT_PUBLIC_API_URL already pointed to https://api.criticast.com
10. ✅ Full frontend flow tested — registration, login, feed, profile picture upload all working
11. ✅ ECS SG locked down — port 8080 only accepts traffic from ALB SG (sg-0e2142f73d003a618)
12. ✅ Migration complete — Render decommissioned

### Bugs fixed
- `@Lob byte[]` on User.avatar caused Hibernate 7 to use `oid` instead of `bytea` → fixed with `@JdbcTypeCode(SqlTypes.VARBINARY)` (commit 087477d)
- `HEAD` not in CORS allowed methods → avatar HEAD check silently failed after page reload → added HEAD to CORS config + permitted GET/HEAD /api/users/*/avatar without auth

### CURRENT STATE (paused)
- ECS: 0 tasks running
- RDS: stopped (data intact)
- ALB: DELETED (must recreate on resume)

### RESUME AWS — Checklist (run when resuming, ~20 min total)
1. Start RDS: `aws rds start-db-instance --db-instance-identifier criticast-db --region ap-south-1`
2. Wait ~5 min for RDS to become available
3. Recreate ALB + target group + listeners (see below)
4. Scale ECS to 1: `aws ecs update-service --cluster criticast-cluster --service criticast-backend --desired-count 1 --region ap-south-1`
5. Update Squarespace `api` CNAME → new ALB DNS name
6. Vercel → confirm `NEXT_PUBLIC_API_URL` is `https://api.criticast.com`

### RECREATE ALB (step 3 above)
```bash
# 1. Create ALB
aws elbv2 create-load-balancer --name criticast-alb --subnets subnet-xxxxxx subnet-yyyyyy --security-groups sg-0e2142f73d003a618 --region ap-south-1

# 2. Create target group
aws elbv2 create-target-group --name criticast-tg --protocol HTTP --port 8080 --vpc-id vpc-xxxxxx --health-check-path /actuator/health --target-type ip --region ap-south-1

# 3. Register ECS service with target group (done automatically when ECS service is updated)

# 4. Create HTTP listener (port 80 → forward to TG)
aws elbv2 create-listener --load-balancer-arn <ALB_ARN> --protocol HTTP --port 80 --default-actions Type=forward,TargetGroupArn=<TG_ARN> --region ap-south-1

# 5. Create HTTPS listener (port 443 → forward to TG, use existing ACM cert)
aws elbv2 create-listener --load-balancer-arn <ALB_ARN> --protocol HTTPS --port 443 --certificates CertificateArn=<ACM_CERT_ARN> --default-actions Type=forward,TargetGroupArn=<TG_ARN> --region ap-south-1
```
Note: ACM cert ARN and subnet/VPC IDs are in the AWS console. Just say "resume AWS" and we'll do it together step by step.

### Pending
- ⬜ Set ANTHROPIC_API_KEY in ECS task definition — AI features (insights, collaboration validation, writing assistant, recommendations) silently broken without it
- ⬜ Facebook OAuth credentials → add FACEBOOK_CLIENT_ID + FACEBOOK_CLIENT_SECRET to task-definition.json
- ⬜ X (Twitter) OAuth credentials → add TWITTER_CLIENT_ID + TWITTER_CLIENT_SECRET to task-definition.json
- ⬜ Custom email inbox hello@criticast.com (ImprovMX → Gmail forward)

---

## TECH STACK

**Backend:** Spring Boot 4.0.1 · Java 23 · PostgreSQL 16 · Spring Security 7 (JWT stateless + OAuth2) · Spring Data JPA / Hibernate 7 · JJWT 0.12.6 · SpringDoc OpenAPI 2.6.0 · RestClient (Anthropic API) · Bucket4j 8.10.1 (rate limiting) · Testcontainers 1.20.4 · Resend (email) · Flyway 10

**Frontend:** Next.js 16.2.1 · React 19 · TypeScript · Tailwind CSS v4 · Axios · Tiptap (rich text editor) · shadcn/ui · App Router (NOT Pages Router)

---

## DATABASE — Flyway Migrations (20 total)

| Migration | What it does |
|---|---|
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

**IdeaCategory:** CONTENT · BUSINESS · PRODUCT · CREATIVE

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

### AI `/api/ideas/{id}/insights` and `/api/ai`
- `POST /api/ideas/{id}/insights` — generate: summary · sentiment JSON · keyThemes JSON · producerRecommendation · strengthScore 1–10 (Claude claude-sonnet-4-6)
- `GET /api/ideas/{id}/insights` — cached; `isStale=true` if new reviews since last generation
- `POST /api/ai/assist` — AI writing assistant: polish HTML pitch text (no auth required)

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
| `security/SecurityConfig.java` | Spring Security config: public vs protected routes, OAuth2 setup |
| `security/RateLimitFilter.java` | 20 req/min per IP on /api/auth/** |
| `service/EmailService.java` | Resend integration: verification email + shortlist notification. Fails silently if RESEND_API_KEY not set |
| `service/NotificationService.java` | Creates in-app notifications on shortlist and review events |
| `service/AiInsightService.java` | Calls Claude API to generate insights; caches result; stale detection |
| `service/AiRecommendationService.java` | AI-personalized idea recommendations |
| `service/AiWritingAssistantService.java` | AI polish endpoint for Tiptap editor |
| `service/FeedScoreService.java` | Composite ranking: bayesian_avg × log(engagement) × freshness + producer_signal + velocity. Triggered on review/shortlist events. Nightly @Scheduled decay at 03:00. |
| `config/FlywayConfig.java` | Explicit Flyway config (auto-config disabled) |

---

## FRONTEND — All Pages

| Route | Page | What it does |
|---|---|---|
| `/` | Home | Marketing landing: hero + 4 category pills (Content/Business/Product/Creative) + dual CTA (Get started free / Explore ideas) + live stat line (X ideas published · Y reviews written from GET /api/stats). Auth-aware redirect to /feed if logged in. |
| `/login` | Login | Email/password + Google + GitHub + Facebook + X (Twitter) OAuth buttons |
| `/register` | Register | Signup with role selection (CRITIC or CREATOR only — Scout excluded from self-signup, must request via Settings). Cloudflare Turnstile CAPTCHA required to submit. |
| `/auth/callback` | CallbackContent | Reads token/refreshToken/userId/isNewUser from URL params → stores in localStorage → routes to /onboarding if isNewUser=true, else /feed |
| `/onboarding` | Onboarding | Role picker for new OAuth users (CRITIC · CREATOR only, Scout is request-only) → calls PATCH /api/users/me/role → redirects to /feed |
| `/feed` | Feed | Medium-style 3-column layout: category pill filters (All/Content/Business/Product/Creative), idea cards, sidebar with top ideas. Infinite scroll load-more. |
| `/browse` | Browse | Search bar + genre/category filters + paginated results |
| `/ideas/[id]` | Idea detail | Full pitch: video embed · rich text description (600 char truncation + gradient gate for guests) · reviews · AI insights · shortlist button (Scouts) · edit (owner) |
| `/dashboard` | Dashboard | Creator: my ideas list + create idea form (Tiptap editor + AI polish + video URL). Producer: shortlisted ideas section. |
| `/messages` | Messages | List of conversations with other-party name, idea title, last message, unread badge |
| `/messages/[id]` | Conversation | Chat thread: bubbles (mine right, theirs left), auto-scroll, send form |
| `/profile/[id]` | User Profile | Medium-style two-column layout. Left: large name heading + rich idea cards (excerpt, time ago, rating, views). Right sidebar: sticky — avatar, name, follower/following counts (clickable → modal), bio, social links, Follow/Edit button, following preview. Modal shows full follower/following list with profile links. |
| `/settings` | Settings | Update name · bio · social links · skills (AI-validated) · self-service role change (CRITIC/CREATOR) · Scout access request (textarea + send button, emailed to admin) · profile picture upload/crop/remove (circular crop modal with zoom slider) |
| `/admin` | Admin panel | ADMIN only: two tabs — Users (search, role change, delete) + Ideas (search by title, status badge, delete any idea including published) |
| `/browse` | Discover | Search + 4 category tabs (Content/Business/Product/Creative, no All tab) + genre chips (Content only) + feed_score sorted results |
| `/discover` | — | Redirects to /browse |
| `/about` | Mission | Primary mission page — includes "Who is Criticast for?" section explaining Creator, Critic, Scout. Linked as "Mission" in navbar and "About" in footer. |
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

`getTopIdeas` · `getIdeaById` · `getIdeasByGenre` · `login` · `register` · `getMe` · `getMyIdeas` · `createIdea` · `updateIdea` · `publishIdea` · `addShortlist` · `removeShortlist` · `checkShortlist` · `getMyShortlists` · `getIdeaShortlisters` · `deleteIdea` · `browseIdeas` · `getFollowingFeed` · `getNotifications` · `getUnreadCount` · `markAllNotificationsRead` · `avatarUrl` · `uploadAvatar` · `deleteAvatar` · `getUserProfile` · `updateProfile` · `followUser` · `unfollowUser` · `checkFollowStatus` · `getUserFollowers` · `getUserFollowing` · `startOrGetConversation` · `getConversations` · `getMessageThread` · `sendMessage` · `getMessageUnreadCount` · `adminGetAllUsers` · `adminSetRole` · `adminDeleteUser` · `assistWriting`

---

## OAUTH PROVIDERS

| Provider | Status | Notes |
|---|---|---|
| Google | ✅ Active | GOOGLE_CLIENT_ID + GOOGLE_CLIENT_SECRET in ECS task definition |
| GitHub | ✅ Active | GITHUB_CLIENT_ID + GITHUB_CLIENT_SECRET in ECS task definition |
| Facebook | ⚠️ Built, needs credentials | FACEBOOK_CLIENT_ID + FACEBOOK_CLIENT_SECRET → add to task-definition.json + redeploy ECS. Redirect URI: https://api.criticast.com/login/oauth2/code/facebook |
| X (Twitter) | ⚠️ Built, needs credentials | TWITTER_CLIENT_ID + TWITTER_CLIENT_SECRET → add to task-definition.json + redeploy ECS. Note: Twitter does not return email; synthetic placeholder used. Redirect URI: https://api.criticast.com/login/oauth2/code/twitter |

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
| Video/script file upload | Low | Currently only YouTube/Vimeo URLs supported. No file upload. |
| ~~AI idea strength score~~ | ✅ Done (needs ANTHROPIC_API_KEY in ECS) | AI-generated 1–10 score stored in ai_insights.strength_score (V19). Color-coded badge on idea pages. Add ANTHROPIC_API_KEY to task-definition.json to activate. |
| ~~Collaboration system~~ | ✅ Done (needs ANTHROPIC_API_KEY) | V20 migration: skills TEXT on users, collaborations table. AI validates skills (CollaborationService calls Claude API). Non-creators can express interest with a role (free text, AI-validated). Creator sees private collaborator list. Collaboration count shown on idea cards. |
| ~~Bot protection~~ | ✅ Done | Cloudflare Turnstile CAPTCHA on /register page. Site key hardcoded (env var wasn't reaching runtime). Server-side verified via siteverify API in AuthService. Free tier 1M checks/month. |
| ~~Email verification enforcement~~ | ✅ Done | Backend: EmailVerificationFilter blocks authenticated unverified users on protected endpoints (returns 403 EMAIL_NOT_VERIFIED). CustomUserDetails carries emailVerified flag — no extra DB query. Frontend: AppLayout shows a full-screen VerifyEmailWall with resend button for logged-in unverified users. Guests pass through freely to see truncated idea previews. |
| ~~Role rename~~ | ✅ Done | VIEWER→CRITIC, PRODUCER→SCOUT across full stack. V21 migration. Scout is request-only (email to admin). About page updated with Creator/Critic/Scout descriptions. |
| Custom Scout collections | Low | Multiple shortlists/collections per Scout. Currently one global shortlist per Scout. |
| Custom email inbox | ✅ Done (free tier) | support@criticast.com set up via ImprovMX (forwarding) + Gmail Send As. Used for Scout request notifications and AWS account. |
| Activate Facebook OAuth | Todo (infra) | Code is built. Create app at developers.facebook.com → add Facebook Login → set redirect URI: https://api.criticast.com/login/oauth2/code/facebook → add FACEBOOK_CLIENT_ID + FACEBOOK_CLIENT_SECRET to task-definition.json + redeploy ECS. |
| Activate X (Twitter) OAuth | Todo (infra) | Code is built. Create app at developer.twitter.com → enable OAuth 2.0 → set callback URL: https://api.criticast.com/login/oauth2/code/twitter → add TWITTER_CLIENT_ID + TWITTER_CLIENT_SECRET to task-definition.json + redeploy ECS. Note: Twitter does not return email — synthetic placeholder used. |

---

## AI PLATFORM ROADMAP

Criticast is being evolved into a full AI-powered idea validation platform. All features use the Anthropic Claude API (already integrated) — no additional infrastructure needed. Cost is pay-per-use (~$0.006 per AI call).

### Already Built
| Feature | Status |
|---|---|
| AI insights (summary, sentiment, key themes, strength score 1–10) | ✅ Live (needs ANTHROPIC_API_KEY in prod) |
| AI writing assistant (polish pitch in Tiptap editor) | ✅ Live (needs ANTHROPIC_API_KEY in prod) |
| AI skill validation (collaboration system) | ✅ Live (needs ANTHROPIC_API_KEY in prod) |
| AI personalized recommendations | ✅ Live (needs ANTHROPIC_API_KEY in prod) |

### Planned AI Features (priority order)
| Feature | Description |
|---|---|
| **AI Critic** | Before going public, get an AI review simulating a harsh critic, a producer, and an investor — three perspectives on one idea |
| **AI Pitch Builder** | User provides bullet points → AI constructs a full structured pitch. Upgrade of the existing writing assistant. |
| **Idea Momentum Tracking** | Track strength score over time as reviews come in. Show a graph on the idea page. Creators see if momentum is growing or stalling. |
| **AI Matchmaking** | Automatically match Creators with Collaborators based on what the idea needs vs what people's skills are |
| **AI Scout** | AI continuously browses ideas and flags high-potential ones to human Scouts. Scouts get a weekly curated shortlist. |
| **Market Fit Analysis** | AI analyses all ideas in a category and surfaces gaps and opportunities. Visible to all users. |
| **Trend Detection** | Identify which genres, themes, and categories are gaining traction. Helps creators time their pitches. |
| **Pitch-to-Script** | For content ideas — AI expands a shortlisted idea into a full treatment or episode outline |

---

## RECENT COMMIT HISTORY

### Frontend (criticast-frontend)
```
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
