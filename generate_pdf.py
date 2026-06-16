"""Generate Criticast_Project_Overview.pdf using ReportLab."""
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.units import mm, cm
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle,
    PageBreak, HRFlowable, KeepTogether, ListFlowable, ListItem
)
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.enums import TA_LEFT, TA_CENTER, TA_JUSTIFY
from reportlab.platypus import Flowable

PAGE_W, PAGE_H = A4
LM = RM = 2.2 * cm
TM = BM = 2.0 * cm
USABLE = PAGE_W - LM - RM   # ~166 mm

# ── colours ──────────────────────────────────────────────────────────────────
NAVY    = colors.HexColor('#1e3a5f')
BLUE    = colors.HexColor('#2563eb')
LBLUE   = colors.HexColor('#dbeafe')
TBLUE   = colors.HexColor('#eff6ff')
GREEN   = colors.HexColor('#166534')
LGREEN  = colors.HexColor('#dcfce7')
PURPLE  = colors.HexColor('#7c3aed')
LPURPLE = colors.HexColor('#ede9fe')
ORANGE  = colors.HexColor('#c2410c')
LORANGE = colors.HexColor('#ffedd5')
GRAY    = colors.HexColor('#374151')
LGRAY   = colors.HexColor('#f3f4f6')
WHITE   = colors.white
BLACK   = colors.HexColor('#111827')

# ── styles ────────────────────────────────────────────────────────────────────
def S(name, **kw):
    return ParagraphStyle(name, **kw)

BODY   = S('Body',   fontName='Helvetica',      fontSize=9.5, leading=15,
           textColor=GRAY,  spaceAfter=4,  wordWrap='LTR')
BODY_J = S('BodyJ',  fontName='Helvetica',      fontSize=9.5, leading=15,
           textColor=GRAY,  spaceAfter=4,  alignment=TA_JUSTIFY, wordWrap='LTR')
H1     = S('H1',     fontName='Helvetica-Bold', fontSize=18, leading=22,
           textColor=NAVY,  spaceBefore=18, spaceAfter=6)
H2     = S('H2',     fontName='Helvetica-Bold', fontSize=13, leading=17,
           textColor=BLUE,  spaceBefore=14, spaceAfter=4)
H3     = S('H3',     fontName='Helvetica-Bold', fontSize=10.5, leading=14,
           textColor=NAVY,  spaceBefore=8,  spaceAfter=3)
LABEL  = S('Label',  fontName='Helvetica-Bold', fontSize=9,  leading=12,
           textColor=GRAY)
SMALL  = S('Small',  fontName='Helvetica',      fontSize=8.5, leading=12,
           textColor=GRAY,  wordWrap='LTR')
COVER_TITLE = S('CT', fontName='Helvetica-Bold', fontSize=34, leading=40,
                textColor=WHITE, spaceAfter=8)
COVER_SUB   = S('CS', fontName='Helvetica',      fontSize=14, leading=20,
                textColor=colors.HexColor('#bfdbfe'), spaceAfter=6)
COVER_BODY  = S('CB', fontName='Helvetica',      fontSize=10, leading=15,
                textColor=colors.HexColor('#dbeafe'))
COVER_META  = S('CM', fontName='Helvetica',      fontSize=8.5, leading=13,
                textColor=colors.HexColor('#93c5fd'))
CODE        = S('Code', fontName='Courier',      fontSize=8.5, leading=13,
                textColor=NAVY,  backColor=LGRAY, wordWrap='LTR',
                leftIndent=6, rightIndent=6, spaceBefore=2, spaceAfter=2)

# ── helpers ───────────────────────────────────────────────────────────────────
def p(text, style=BODY): return Paragraph(text, style)
def sp(h=6):             return Spacer(1, h)
def hr(color=BLUE, w=0.5): return HRFlowable(width='100%', thickness=w, color=color, spaceAfter=6)

def badge(text, bg=LBLUE, fg=NAVY):
    """Inline coloured badge as a small 1-cell table."""
    t = Table([[Paragraph(f'<b>{text}</b>', S('_', fontName='Helvetica-Bold',
               fontSize=8, textColor=fg, leading=10))]],
              colWidths=[None])
    t.setStyle(TableStyle([
        ('BACKGROUND', (0,0), (-1,-1), bg),
        ('ROUNDEDCORNERS', [3]),
        ('LEFTPADDING',  (0,0), (-1,-1), 5),
        ('RIGHTPADDING', (0,0), (-1,-1), 5),
        ('TOPPADDING',   (0,0), (-1,-1), 2),
        ('BOTTOMPADDING',(0,0), (-1,-1), 2),
    ]))
    return t

def section_header(title, icon=''):
    return KeepTogether([
        sp(8),
        Table([[Paragraph(f'{icon} {title}' if icon else title,
                          S('SH', fontName='Helvetica-Bold', fontSize=13, leading=17,
                            textColor=WHITE))]],
              colWidths=[USABLE],
              style=TableStyle([
                  ('BACKGROUND', (0,0), (-1,-1), NAVY),
                  ('LEFTPADDING',  (0,0), (-1,-1), 10),
                  ('RIGHTPADDING', (0,0), (-1,-1), 10),
                  ('TOPPADDING',   (0,0), (-1,-1), 7),
                  ('BOTTOMPADDING',(0,0), (-1,-1), 7),
              ])),
        sp(6),
    ])

def info_table(rows, col1=55*mm, col2=None):
    """Two-column key/value table that fits within USABLE width."""
    col2 = col2 or (USABLE - col1)
    data = [[Paragraph(f'<b>{k}</b>', LABEL),
             Paragraph(v, BODY)] for k, v in rows]
    t = Table(data, colWidths=[col1, col2])
    t.setStyle(TableStyle([
        ('BACKGROUND', (0,0), (0,-1), LGRAY),
        ('VALIGN',     (0,0), (-1,-1), 'TOP'),
        ('LEFTPADDING',  (0,0), (-1,-1), 8),
        ('RIGHTPADDING', (0,0), (-1,-1), 8),
        ('TOPPADDING',   (0,0), (-1,-1), 5),
        ('BOTTOMPADDING',(0,0), (-1,-1), 5),
        ('GRID', (0,0), (-1,-1), 0.4, colors.HexColor('#e5e7eb')),
        ('ROWBACKGROUNDS', (0,0), (-1,-1), [WHITE, LGRAY]),
    ]))
    return t

def api_table(rows):
    """Method | Endpoint | Description table."""
    header = [Paragraph('<b>Method</b>', LABEL),
              Paragraph('<b>Endpoint</b>', LABEL),
              Paragraph('<b>Description</b>', LABEL)]
    data = [header]
    for method, ep, desc in rows:
        mc = {'GET': GREEN, 'POST': BLUE, 'PUT': ORANGE, 'DELETE': colors.HexColor('#b91c1c'),
              'PATCH': PURPLE}.get(method, GRAY)
        data.append([
            Paragraph(f'<b><font color="{mc.hexval()}">{method}</font></b>', BODY),
            Paragraph(f'<font name="Courier" size="8">{ep}</font>', BODY),
            Paragraph(desc, SMALL),
        ])
    cw = [18*mm, 72*mm, USABLE - 18*mm - 72*mm]
    t = Table(data, colWidths=cw, repeatRows=1)
    t.setStyle(TableStyle([
        ('BACKGROUND', (0,0), (-1,0), NAVY),
        ('TEXTCOLOR',  (0,0), (-1,0), WHITE),
        ('ROWBACKGROUNDS', (0,1), (-1,-1), [WHITE, TBLUE]),
        ('GRID', (0,0), (-1,-1), 0.4, colors.HexColor('#d1d5db')),
        ('VALIGN', (0,0), (-1,-1), 'TOP'),
        ('LEFTPADDING',  (0,0), (-1,-1), 6),
        ('RIGHTPADDING', (0,0), (-1,-1), 6),
        ('TOPPADDING',   (0,0), (-1,-1), 4),
        ('BOTTOMPADDING',(0,0), (-1,-1), 4),
    ]))
    return t

def tool_table(rows):
    """Tool | Role two-column table."""
    header = [Paragraph('<b>Tool / Technology</b>', LABEL),
              Paragraph('<b>Role in the Project</b>', LABEL)]
    data = [header] + [[Paragraph(f'<b>{t}</b>', BODY), Paragraph(r, SMALL)] for t, r in rows]
    cw = [52*mm, USABLE - 52*mm]
    tbl = Table(data, colWidths=cw, repeatRows=1)
    tbl.setStyle(TableStyle([
        ('BACKGROUND', (0,0), (-1,0), NAVY),
        ('TEXTCOLOR',  (0,0), (-1,0), WHITE),
        ('ROWBACKGROUNDS', (0,1), (-1,-1), [WHITE, LGRAY]),
        ('GRID', (0,0), (-1,-1), 0.4, colors.HexColor('#d1d5db')),
        ('VALIGN', (0,0), (-1,-1), 'TOP'),
        ('LEFTPADDING',  (0,0), (-1,-1), 7),
        ('RIGHTPADDING', (0,0), (-1,-1), 7),
        ('TOPPADDING',   (0,0), (-1,-1), 5),
        ('BOTTOMPADDING',(0,0), (-1,-1), 5),
    ]))
    return tbl

# ── cover page ────────────────────────────────────────────────────────────────
class CoverPage(Flowable):
    def wrap(self, aw, ah):
        self._ah = ah
        return aw, ah  # claim exactly what the frame offers

    def draw(self):
        c = self.canv
        c.saveState()
        c.translate(-LM, -BM)  # shift to absolute page origin
        # gradient-ish background
        c.setFillColor(NAVY)
        c.rect(0, 0, PAGE_W, PAGE_H, fill=1, stroke=0)
        c.setFillColor(BLUE)
        c.rect(0, PAGE_H * 0.55, PAGE_W, PAGE_H * 0.45, fill=1, stroke=0)
        # accent stripe
        c.setFillColor(colors.HexColor('#3b82f6'))
        c.rect(0, PAGE_H * 0.54, PAGE_W, 6, fill=1, stroke=0)
        # title block
        c.setFillColor(WHITE)
        c.setFont('Helvetica-Bold', 40)
        c.drawString(LM, PAGE_H - 3.5*cm, 'CritiCast')
        c.setFont('Helvetica-Bold', 22)
        c.setFillColor(colors.HexColor('#bfdbfe'))
        c.drawString(LM, PAGE_H - 5*cm, 'Project Overview')
        c.setFont('Helvetica', 11)
        c.setFillColor(colors.HexColor('#93c5fd'))
        c.drawString(LM, PAGE_H - 6*cm, 'Architecture · APIs · Tools · CI/CD · AI Learning Guide')
        # divider
        c.setStrokeColor(colors.HexColor('#3b82f6'))
        c.setLineWidth(1.5)
        c.line(LM, PAGE_H - 6.8*cm, PAGE_W - RM, PAGE_H - 6.8*cm)
        # summary bullets
        bullets = [
            'Spring Boot 4 backend · Java 17 · AWS RDS PostgreSQL 16',
            'JWT + OAuth2 (Google, GitHub) authentication',
            '32 Flyway DB migrations · Flyway-managed schema',
            'Groq AI (llama-3.3-70b): Critic, Co-Write, Pitch Builder & more',
            'Deployed on AWS EC2 (ap-south-1) · Vercel frontend',
            'Short-story & idea publishing · Creator / Critic / Scout roles',
        ]
        c.setFont('Helvetica', 10)
        c.setFillColor(colors.HexColor('#dbeafe'))
        y = PAGE_H - 7.8*cm
        for b in bullets:
            c.drawString(LM + 6, y, f'•  {b}')
            y -= 18
        # footer bar
        c.setFillColor(colors.HexColor('#172554'))
        c.rect(0, 0, PAGE_W, 1.8*cm, fill=1, stroke=0)
        c.setFont('Helvetica', 8.5)
        c.setFillColor(colors.HexColor('#93c5fd'))
        c.drawString(LM, 0.65*cm, 'Sudeep Chandra B S  ·  Solo Founder  ·  June 2026')
        c.drawRightString(PAGE_W - RM, 0.65*cm, 'CONFIDENTIAL')
        c.restoreState()

# ── page numbering ────────────────────────────────────────────────────────────
def on_page(canvas, doc):
    if doc.page == 1:
        return
    canvas.saveState()
    canvas.setFont('Helvetica', 8)
    canvas.setFillColor(GRAY)
    canvas.drawString(LM, BM * 0.5, 'CritiCast — Project Overview  |  Confidential')
    canvas.drawRightString(PAGE_W - RM, BM * 0.5, f'Page {doc.page}')
    canvas.restoreState()

# ── content builder ───────────────────────────────────────────────────────────
def build():
    doc = SimpleDocTemplate(
        'Criticast_Project_Overview.pdf',
        pagesize=A4,
        leftMargin=LM, rightMargin=RM,
        topMargin=TM,  bottomMargin=BM,
    )
    story = [CoverPage(), PageBreak()]

    # ── 1. WHAT IS CRITICAST ─────────────────────────────────────────────────
    story += [
        section_header('1.  What is CritiCast?', ''),
        p('''<b>CritiCast</b> is a <b>creative publishing and feedback platform</b> that connects
        creators (writers, filmmakers, entrepreneurs) with skilled critics and industry scouts.
        It combines structured critique, AI-powered analysis, and professional discovery into one
        product — bridging the gap between Wattpad-style publishing and LinkedIn-style
        professional networking. Targeting the Indian OTT and film market.''', BODY_J),
        sp(6),
        p('<b>Three user roles drive every interaction:</b>', BODY),
        ListFlowable([
            ListItem(p('<b>Creator</b> — publishes ideas, short stories, scripts, or business pitches.')),
            ListItem(p('<b>Critic</b> — reads, rates, and gives structured feedback on published work.')),
            ListItem(p('<b>Scout</b> — discovers talent, shortlists work, and sends collaboration requests.')),
        ], bulletType='bullet', leftIndent=18, spaceAfter=4),
        sp(6),
        p('<b>Core content categories:</b>', BODY),
        info_table([
            ('STORY',   'Short fiction published directly in the Tiptap editor. AI gives prose-level feedback on character, pacing, dialogue, and hook.'),
            ('CONTENT', 'Film scripts, video concepts, and narrative pitches. Supports video URL embedding.'),
            ('BUSINESS','Startup ideas and revenue models. AI Insights give market-readiness scores.'),
            ('PRODUCT', 'App concepts, SaaS tools, and feature pitches.'),
        ]),
        sp(8),
    ]

    # ── 2. TECH STACK ─────────────────────────────────────────────────────────
    story += [
        section_header('2.  Technology Stack & Tool Roles', ''),
        tool_table([
            ('Spring Boot 4.0.1',           'Core application framework. Provides dependency injection, MVC, security, JPA, and auto-configuration.'),
            ('Java 17',                     'LTS runtime. Records, sealed classes, and text blocks used throughout the codebase.'),
            ('Spring Security',             'Authentication + authorisation layer. Handles JWT filter chain, OAuth2 client (Google, GitHub), role-based access control, and CORS.'),
            ('Spring Data JPA / Hibernate', 'ORM layer. Repositories generate SQL queries automatically; Flyway owns the actual schema.'),
            ('Flyway',                      'Database migration tool. Each V##__description.sql file is run in order on startup — schema changes are versioned like code.'),
            ('AWS RDS PostgreSQL 16',       'Managed relational database in ap-south-1. Stores users, ideas, critiques, messages, AI insights, shortlists, story sessions, and all relational data.'),
            ('AWS EC2 (t3.micro)',          'Production compute — ap-south-1 (Mumbai). JAR runs as a systemd service (criticast). IP: 13.205.250.246. SSH via criticast-key.pem.'),
            ('AWS ECR',                     'Elastic Container Registry. Stores Docker images tagged :latest for potential ECS Fargate migration.'),
            ('JJWT 0.12.6',                'JSON Web Token library. Issues and validates access tokens (short-lived) and refresh tokens (long-lived, stored in DB).'),
            ('Bucket4j 8.10',              'In-memory token-bucket rate limiter. Prevents API abuse — applied as a servlet filter before the security chain.'),
            ('Groq API (llama-3.3-70b)',   'PRIMARY AI provider. Free tier. Powers all AI features: Critic, Insights, Co-Write, Visual Pitch, Pre-Publish Review, Pitch Builder, Writing Assistant.'),
            ('Anthropic Claude (standby)', 'STANDBY AI provider. ANTHROPIC_API_KEY configured in EC2 .env. Planned upgrade for higher-quality literary critique when ready to move off free tier.'),
            ('Resend',                      'Transactional email API. Sends email verification links to new users. RESEND_API_KEY in EC2 .env.'),
            ('Cloudflare Turnstile',        'Bot-protection / CAPTCHA alternative. TURNSTILE_SECRET_KEY in EC2 .env. Protects registration and other public endpoints from bots.'),
            ('Docker (multi-stage)',        'Stage 1 = Maven build image. Stage 2 = slim JRE image. Used for local dev and ECR pushes.'),
            ('Docker Compose',             'Local dev environment. Spins up PostgreSQL 16 with a single command.'),
            ('Testcontainers',             'Integration tests spin up a real PostgreSQL container — no mock DB divergence.'),
            ('Maven',                      'Build tool. ./mvnw clean package -DskipTests produces the fat JAR deployed to EC2.'),
            ('SpringDoc / OpenAPI',        'Auto-generates Swagger UI at /swagger-ui.html from controller annotations.'),
            ('Lombok',                     'Boilerplate eliminator. @Data, @Builder, @RequiredArgsConstructor reduce repetitive code.'),
        ]),
        sp(8),
    ]

    # ── 3. INFRASTRUCTURE MAP ─────────────────────────────────────────────────
    story += [
        section_header('3.  Infrastructure & Architecture', ''),
        info_table([
            ('Backend URL',     'https://api.criticast.com  →  EC2 t3.micro, ap-south-1'),
            ('Frontend URL',    'https://www.criticast.com  →  Vercel (auto-deploys on push to main)'),
            ('Database',        'RDS PostgreSQL 16, criticast-db.cr0eu4q8e2i1.ap-south-1.rds.amazonaws.com:5432/criticastdb'),
            ('EC2 user / key',  'ec2-user  /  ~/.ssh/criticast-key.pem'),
            ('EC2 service',     'sudo systemctl restart criticast'),
            ('Docker registry', 'AWS ECR — 471112903118.dkr.ecr.ap-south-1.amazonaws.com/criticast-backend'),
        ]),
        sp(8),
        p('The backend follows a classic <b>layered architecture</b>:', BODY),
        sp(4),
        info_table([
            ('Controller layer',  'Receives HTTP requests, validates input via @Valid, delegates to service. 19 controllers covering every domain.'),
            ('Service layer',     'Business logic lives here. Services call repositories, invoke the Groq API, compute scores, and publish notifications.'),
            ('Repository layer',  'Spring Data JPA interfaces. Custom @Query methods for feed scoring, search, and aggregation.'),
            ('Entity / DB layer', 'JPA entities map 1-to-1 with Flyway-managed RDS PostgreSQL tables.'),
            ('Security layer',    'JwtAuthFilter runs before every request. EmailVerificationFilter blocks unverified accounts. RateLimitFilter (Bucket4j) throttles all IPs.'),
            ('DTO layer',         'Separate request/response objects prevent entity exposure and allow independent API evolution.'),
        ]),
        sp(8),
        p('<b>Request lifecycle</b> (typical authenticated call):', BODY),
        Table([[Paragraph(
            'Client  →  RateLimitFilter  →  JwtAuthFilter  →  EmailVerificationFilter  →  '
            'SecurityConfig (role check)  →  Controller  →  Service  →  Repository / Groq API  →  Response',
            CODE)]],
            colWidths=[USABLE],
            style=TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), LGRAY),
                ('LEFTPADDING',  (0,0), (-1,-1), 8),
                ('RIGHTPADDING', (0,0), (-1,-1), 8),
                ('TOPPADDING',   (0,0), (-1,-1), 6),
                ('BOTTOMPADDING',(0,0), (-1,-1), 6),
            ])),
        sp(8),
    ]

    # ── 4. DATABASE MIGRATIONS ────────────────────────────────────────────────
    story += [
        section_header('4.  Database — 32 Flyway Migrations', ''),
        p('''Every schema change is captured as a numbered SQL file under
        <font name="Courier">src/main/resources/db/migration/</font>.
        Flyway runs them in order on startup against <b>AWS RDS</b> and skips already-applied versions.
        FlywayConfig has <font name="Courier">outOfOrder=true</font> (added due to V29/V27 ordering).
        <b>V28 is still pending</b> (originality_score, originality_analysis columns).''', BODY_J),
        sp(6),
        tool_table([
            ('V1  init_schema',            'Core tables: users, ideas, reviews, refresh_tokens.'),
            ('V2  refresh_tokens',         'Refresh token table for JWT rotation.'),
            ('V3  cascade_and_indexes',    'FK cascades + performance indexes.'),
            ('V4  shortlisted + script_url','Idea shortlist flag and script URL field.'),
            ('V5  fix_status_constraint',  'Correct CHECK constraint on idea status enum.'),
            ('V6  email_verification',     'verification_token and verified columns on users.'),
            ('V7  review_updated_at',      'updated_at tracking on reviews.'),
            ('V8  oauth_support',          'oauth_provider, oauth_id columns for Google/GitHub login.'),
            ('V9  video_url',              'Video embed URL on ideas.'),
            ('V10 shortlists_table',       'Dedicated shortlists join table (Scout ↔ Idea).'),
            ('V11 category_to_ideas',      'STORY / CONTENT / BUSINESS / PRODUCT enum column.'),
            ('V12 notifications',          'Notifications table for in-app alerts.'),
            ('V13 view_count',             'View counter column on ideas.'),
            ('V14 messages',               'Direct messaging table.'),
            ('V15 profiles_and_follows',   'Bio, skills, social links; follows table.'),
            ('V16 actor_id_notifications', 'Who triggered a notification.'),
            ('V17 avatar_to_users',        'Avatar URL column on users.'),
            ('V18 feed_score',             'feed_score column; computed ranking for home feed.'),
            ('V19 strength_score_ai',      'AI insight strength_score field.'),
            ('V20 skills_collaborations',  'Skills array + collaborations request table.'),
            ('V21 rename roles',           'Viewer → Critic, Producer → Scout (terminology rename). DB schema unchanged — display labels only.'),
            ('V22 visual_pitch',           'visual_pitch JSON column for AI image prompts.'),
            ('V23 scout_requests',         'Formal scout-to-creator request table.'),
            ('V24 fix genres',             'Clears genre data for non-CONTENT ideas.'),
            ('V25 story_word_count',       'word_count column on STORY ideas.'),
            ('V26 ai_usage',               'ai_usage table to track per-user AI token spend.'),
            ('V27 story_sessions',         'story_sessions table for Co-Write AI conversations.'),
            ('V28 originality_score',      'PENDING — originality_score, originality_analysis, originality_checked_at on ideas.'),
            ('V29 critiscore',             'criti_score column; Bayesian weighted quality score per idea.'),
            ('V30 characters_to_ideas',    'Characters JSON/table linked to ideas.'),
            ('V31 remove_creative',        'Drop deprecated CREATIVE category.'),
            ('V32 pre_publish_review',     'pre_publish_review JSON column on ideas.'),
        ]),
        sp(8),
    ]

    # ── 5. APIs ───────────────────────────────────────────────────────────────
    story += [
        section_header('5.  API Reference', ''),
        p('<b>Authentication</b>  ·  <font name="Courier">/api/auth</font>', H2),
        api_table([
            ('POST', '/api/auth/register',          'Register new account; triggers Resend email verification.'),
            ('POST', '/api/auth/login',             'Email + password login; returns JWT access + refresh tokens.'),
            ('POST', '/api/auth/refresh',           'Exchange refresh token for new access token.'),
            ('POST', '/api/auth/verify-email',      'Consume email verification token.'),
            ('GET',  '/api/auth/me',                'Return authenticated user profile.'),
            ('POST', '/api/auth/mobile-oauth',      'Mobile OAuth deep-link handler — exchanges code for JWT.'),
        ]),
        sp(8),

        p('<b>Ideas & Stories</b>  ·  <font name="Courier">/api/ideas</font>', H2),
        api_table([
            ('POST',  '/api/ideas',                 'Create new idea/story (Creator only).'),
            ('GET',   '/api/ideas',                 'Browse public feed (sorted by feed_score).'),
            ('GET',   '/api/ideas/{id}',            'Get single idea with full detail.'),
            ('PUT',   '/api/ideas/{id}',            'Update idea content/status (owner only).'),
            ('DELETE','/api/ideas/{id}',            'Delete idea (owner only).'),
            ('GET',   '/api/ideas/my',              'Current user\'s own ideas.'),
            ('GET',   '/api/ideas/user/{userId}',   'Public profile ideas for a user.'),
        ]),
        sp(8),

        p('<b>Critiques</b>  ·  <font name="Courier">/api/reviews</font>', H2),
        api_table([
            ('POST', '/api/reviews',                'Post a critique on an idea (Critic only).'),
            ('GET',  '/api/reviews/idea/{ideaId}',  'All critiques for an idea.'),
            ('PUT',  '/api/reviews/{id}',           'Edit own critique.'),
            ('DELETE','/api/reviews/{id}',          'Delete own critique.'),
        ]),
        sp(8),

        p('<b>AI Features</b>  ·  <font name="Courier">/api/ai</font>', H2),
        api_table([
            ('POST', '/api/ai/critic',              'Run AI Critic — character, pacing, pitch strength. Powered by Groq llama-3.3-70b.'),
            ('POST', '/api/ai/insights',            'Generate AI Insights: market readiness, Scout/editorial recommendation.'),
            ('POST', '/api/ai/assist',              'Writing Assistant: rephrase, expand, continue passage.'),
            ('POST', '/api/ai/co-write',            'Co-Write: multi-turn story conversation with StorySession context.'),
            ('POST', '/api/ai/visual-pitch',        'Visual Pitch: cinematic scene/image prompt generation.'),
            ('POST', '/api/ai/pre-publish-review',  'Pre-Publish Review: quality gate before publishing (STORY/CONTENT, ≥300 words).'),
            ('POST', '/api/ai/pitch-builder',       'Pitch Builder: bullet notes → structured pitch deck. 5 credits/day.'),
            ('GET',  '/api/ai/usage',               'Current user\'s AI token usage and remaining quota.'),
        ]),
        sp(8),

        p('<b>Users & Profiles</b>  ·  <font name="Courier">/api/users</font>', H2),
        api_table([
            ('GET',  '/api/users/{id}',             'Public profile for any user.'),
            ('PUT',  '/api/users/profile',          'Update own bio, skills, social links, avatar.'),
            ('PUT',  '/api/users/role',             'Change own role (Creator / Critic / Scout).'),
            ('GET',  '/api/users/stats',            'Aggregated stats: critiques given, ideas published, shortlists.'),
        ]),
        sp(8),

        p('<b>Social & Discovery</b>', H2),
        api_table([
            ('POST', '/api/follow/{userId}',        'Follow a user.'),
            ('DELETE','/api/follow/{userId}',       'Unfollow.'),
            ('GET',  '/api/follow/following',       'Who the current user follows.'),
            ('GET',  '/api/follow/followers',       'Who follows the current user.'),
            ('GET',  '/api/notifications',          'Paginated in-app notifications (polled every 3s by frontend).'),
            ('PUT',  '/api/notifications/{id}/read','Mark notification read.'),
            ('POST', '/api/messages',               'Send direct message.'),
            ('GET',  '/api/messages/{userId}',      'Conversation thread with a user.'),
        ]),
        sp(8),

        p('<b>Scout Tools</b>', H2),
        api_table([
            ('POST', '/api/shortlist',              'Scout shortlists an idea.'),
            ('DELETE','/api/shortlist/{ideaId}',    'Remove from shortlist.'),
            ('GET',  '/api/shortlist',              'Scout\'s shortlist.'),
            ('POST', '/api/scout-requests',         'Send collaboration / acquisition request to creator.'),
            ('GET',  '/api/scout-requests/inbox',   'Creator inbox for scout requests.'),
            ('PUT',  '/api/scout-requests/{id}',    'Accept / decline a scout request.'),
            ('POST', '/api/collaborations',         'Open collaboration offer to community.'),
        ]),
        sp(8),

        p('<b>Characters & Visual Pitch</b>', H2),
        api_table([
            ('POST', '/api/characters/extract',     'Extract characters from story text via Groq AI.'),
            ('GET',  '/api/characters/{ideaId}',    'List characters for an idea.'),
            ('POST', '/api/visual-pitch/generate',  'Generate scene image prompts for a pitch.'),
        ]),
        sp(8),
    ]

    # ── 6. DEPLOYMENT & CI/CD ─────────────────────────────────────────────────
    story += [
        section_header('6.  Deployment — AWS EC2 + Manual Pipeline', ''),

        # security warning box
        Table([[Paragraph(
            '<b>SECURITY WARNING:</b> task-definition.json in the repo root contains real '
            'DB credentials, JWT secret, and API keys in plaintext. Add this file to '
            '.gitignore immediately and rotate the exposed secrets (DB password, JWT secret, '
            'Resend key, Google/GitHub OAuth secrets).',
            S('Warn', fontName='Helvetica-Bold', fontSize=9, textColor=ORANGE, leading=14))]],
            colWidths=[USABLE],
            style=TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), LORANGE),
                ('LEFTPADDING',  (0,0), (-1,-1), 10),
                ('RIGHTPADDING', (0,0), (-1,-1), 10),
                ('TOPPADDING',   (0,0), (-1,-1), 7),
                ('BOTTOMPADDING',(0,0), (-1,-1), 7),
                ('BOX', (0,0), (-1,-1), 1.5, ORANGE),
            ])),
        sp(10),

        p('''The backend runs on <b>AWS EC2 t3.micro in ap-south-1 (Mumbai)</b> as a systemd
        service. There is no automated CI/CD pipeline yet — deployment is a manual
        three-command process run from the developer\'s machine.''', BODY_J),
        sp(6),

        p('<b>Current deploy command (run locally):</b>', BODY),
        Table([[Paragraph(
            './mvnw clean package -DskipTests -q\n'
            'scp -i ~/.ssh/criticast-key.pem target/criticast-backend-0.0.1-SNAPSHOT.jar '
            'ec2-user@13.205.250.246:~/app.jar\n'
            'ssh -i ~/.ssh/criticast-key.pem ec2-user@13.205.250.246 '
            '"sudo systemctl restart criticast"',
            CODE)]],
            colWidths=[USABLE],
            style=TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), LGRAY),
                ('LEFTPADDING',  (0,0), (-1,-1), 8),
                ('RIGHTPADDING', (0,0), (-1,-1), 8),
                ('TOPPADDING',   (0,0), (-1,-1), 6),
                ('BOTTOMPADDING',(0,0), (-1,-1), 6),
            ])),
        sp(8),

        info_table([
            ('Build',         './mvnw clean package -DskipTests — Maven compiles and packages the fat JAR locally.'),
            ('Transfer',      'scp copies the JAR to ~/app.jar on the EC2 instance over SSH.'),
            ('Restart',       'systemctl restart criticast — systemd stops the old process and starts the new JAR.'),
            ('Flyway',        'On startup, Flyway connects to RDS and runs any pending migrations automatically.'),
            ('Health check',  'Spring Actuator exposes GET /actuator/health — verify the app is up after restart.'),
            ('Env vars',      'Sensitive config (DB URL, JWT secret, Groq key, Resend key, OAuth secrets) lives in the .env file on the EC2 instance — never in the repo.'),
            ('Frontend',      'Vercel auto-deploys the Next.js frontend on every push to its GitHub main branch — no manual step needed.'),
        ]),
        sp(8),

        p('<b>Also present in the repo (not currently active):</b>', H3),
        info_table([
            ('render.yaml',           'Leftover from an earlier Render.com experiment. Not used — deployment is on AWS EC2.'),
            ('task-definition.json',  'AWS ECS Fargate task definition. Suggests a future migration to ECS was explored. Contains hardcoded secrets — must be secured.'),
            ('Dockerfile',            'Multi-stage build. Used for local Docker runs and ECR pushes. Not currently used in the live EC2 deploy (JAR is run directly by systemd).'),
        ]),
        sp(8),

        p('<b>Recommended: Add GitHub Actions CI/CD</b>', H3),
        p('''Currently, a broken commit goes straight to production if you forget to test locally.
        Adding a GitHub Actions workflow would give you an automated safety net:''', BODY_J),
        ListFlowable([
            ListItem(p('<b>On every PR:</b> run <font name="Courier">mvn test</font> with Testcontainers — catches broken code before merge.')),
            ListItem(p('<b>On push to main:</b> build the JAR, SSH into EC2, copy JAR, restart service — automates the current manual deploy.')),
            ListItem(p('<b>Bonus:</b> build + push a Docker image to ECR on each deploy — prepares for a future ECS migration.')),
        ], bulletType='bullet', leftIndent=18, spaceAfter=4),
        sp(8),
    ]

    # ── 7. AI FEATURES DEEP DIVE ──────────────────────────────────────────────
    story += [
        section_header('7.  AI Features — Deep Dive', ''),
        p('''<b>Primary AI: Groq API with llama-3.3-70b-versatile</b> (free tier, fast inference).
        <b>Standby: Anthropic Claude</b> — key configured, ready to switch for higher literary
        critique quality. All AI calls are tracked per-user in the ai_usage table.''', BODY_J),
        sp(6),
        tool_table([
            ('AI Critic',            'Analyses a published idea end-to-end. For STORY: character depth, pacing, dialogue, hook strength. For CONTENT: pitch clarity, visual concept, marketability. 3-perspective critique. Returns scored feedback JSON.'),
            ('AI Insights',          'Scout/Admin only. Gated at ≥5 critiques + ≥50 views. Gives editorial recommendation: market readiness score, comparable works, estimated audience, monetisation suggestions.'),
            ('Writing Assistant',    'Inline tool. Creator selects a passage → chooses action (rephrase, expand, continue, shorten) → AI returns rewritten text. Non-destructive: original preserved until creator accepts.'),
            ('Co-Write',             'Multi-turn conversational story co-author. Maintains a StorySession in RDS with full message history. AI continues the narrative respecting established characters and tone.'),
            ('Visual Pitch',         'Takes headline and summary → generates 3–5 cinematic scene descriptions with image prompts for DALL-E / Midjourney. Full-screen slide deck at /ideas/[id]/pitch.'),
            ('Pre-Publish Review',   'Final quality gate for STORY/CONTENT DRAFT (≥300 words). Surfaces: predicted score range, strengths, improvements, Scout potential badge, platform comparison. Collapsible panel in edit form.'),
            ('Pitch Builder',        'Bullet notes → structured one-page pitch. Outputs: logline, genre, target audience, comparable titles, episode/chapter breakdown, monetisation angle. 5 credits/day. Hidden for STORY category.'),
            ('Character Extraction', 'Parses story text, extracts named characters with inferred traits, role in plot, and first appearance. Stored in characters table for Co-Write context.'),
            ('AI Usage Tracking',    'Every AI call logs tokens to ai_usage table. Usage API lets the frontend gate features and show quota meters.'),
        ]),
        sp(8),
    ]

    # ── 8. SECURITY ───────────────────────────────────────────────────────────
    story += [
        section_header('8.  Security Architecture', ''),
        tool_table([
            ('JWT Access Tokens',       'Short-lived (120 min). Signed with HS256. Validated on every request by JwtAuthFilter.'),
            ('Refresh Tokens',          'Long-lived, stored in RDS. Rotated on each use — old token invalidated immediately to prevent replay.'),
            ('OAuth2 — Google',         'Active. OAuthSuccessHandler issues JWT after callback. Mobile uses /api/auth/mobile-oauth deep-link.'),
            ('OAuth2 — GitHub',         'Active. Same flow as Google.'),
            ('OAuth2 — Facebook / X',   'Dev mode only — needs App Review + Business Verification before production use.'),
            ('Email Verification',      'Resend sends verification link on register. EmailVerificationFilter blocks protected routes for unverified accounts.'),
            ('Cloudflare Turnstile',    'Bot protection on public endpoints (registration etc). Validates TURNSTILE_SECRET_KEY server-side.'),
            ('Rate Limiting',           'Bucket4j token-bucket per IP. Applied as a servlet filter before the security chain.'),
            ('Password Hashing',        'BCrypt via PasswordEncoderConfig. No plain-text passwords stored.'),
            ('Role-based Access',       'CREATOR / CRITIC / SCOUT enforced at method level. Scouts cannot post critiques; Critics cannot shortlist.'),
            ('CORS',                    'Configured in SecurityConfig. Only www.criticast.com and dev origins are whitelisted.'),
        ]),
        sp(8),
    ]

    # ── 9. AI LEARNING GUIDE ─────────────────────────────────────────────────
    story += [
        section_header('9.  AI Learning Guide — Understand & Optimise Your Project', ''),
        p('''As a solo founder running AI-heavy features on the Groq free tier, the following
        areas map directly to things you can improve in your codebase today.''', BODY_J),
        sp(6),

        p('9.1  Prompt Engineering', H2),
        p('''Every AI feature is only as good as its system prompt. Learn to write prompts that
        are: <b>(1) role-anchored</b> (tell the model who it is), <b>(2) output-constrained</b>
        (specify exact JSON schema), <b>(3) few-shot</b> (give 1–2 examples of ideal output).
        Groq\'s models respond well to the same prompt patterns as OpenAI and Anthropic.''', BODY_J),
        sp(4),
        Table([[Paragraph(
            'Quick win: add a JSON schema example inside each system prompt in AiCriticService, '
            'AiInsightService, etc. You will get more consistent, parseable responses immediately.',
            S('Tip', fontName='Helvetica', fontSize=9, textColor=GREEN, leading=13))]],
            colWidths=[USABLE],
            style=TableStyle([
                ('BACKGROUND', (0,0), (-1,-1), LGREEN),
                ('LEFTPADDING',  (0,0), (-1,-1), 10),
                ('RIGHTPADDING', (0,0), (-1,-1), 10),
                ('TOPPADDING',   (0,0), (-1,-1), 6),
                ('BOTTOMPADDING',(0,0), (-1,-1), 6),
                ('BOX', (0,0), (-1,-1), 1, GREEN),
            ])),
        sp(8),

        p('9.2  Context Window Management', H2),
        p('''llama-3.3-70b has a large context window but your Co-Write feature stores full
        message history in StorySession. As sessions grow you will hit cost and latency walls.
        Learn: <b>sliding window</b> (keep last N messages), <b>summarisation</b> (periodically
        compress old turns), and <b>RAG</b> (retrieve only relevant history chunks). These
        patterns apply equally to Groq and Anthropic.''', BODY_J),
        sp(8),

        p('9.3  Structured Outputs / JSON Mode', H2),
        p('''Groq supports <b>JSON mode</b> (response_format: json_object) — the model is
        constrained to return valid JSON every time. This is far more reliable than parsing
        free-text JSON from the response. Refactor AiCriticService and AiInsightService to
        use JSON mode and you will eliminate JSON parse errors entirely.''', BODY_J),
        sp(8),

        p('9.4  Switching to Anthropic Claude for Quality', H2),
        p('''You already have ANTHROPIC_API_KEY on EC2. When you\'re ready to upgrade literary
        critique quality, switch to <b>Claude Sonnet</b>. Key Anthropic features to learn:
        <b>tool_use</b> (structured JSON outputs guaranteed by schema), <b>prompt caching</b>
        (cache_control: ephemeral on system messages — cached tokens cost 90% less),
        and <b>streaming</b> via the Anthropic Java SDK.''', BODY_J),
        sp(8),

        p('9.5  Streaming Responses (SSE)', H2),
        p('''AI Critic and Co-Write responses can take 3–8 seconds. Switch from blocking HTTP
        to <b>Server-Sent Events (SSE)</b> streaming — the model starts sending tokens
        immediately and the frontend renders word-by-word. Both Groq and Anthropic support
        streaming. Spring Boot supports SSE via SseEmitter. This single change dramatically
        improves perceived performance.''', BODY_J),
        sp(8),

        p('9.6  AI Cost Control (Free Tier → Paid)', H2),
        p('''Groq free tier has rate limits. Extend the existing ai_usage table: track tokens
        per feature, per user, per day. Set hard daily limits per user. Add admin visibility.
        When you move to paid Groq or switch to Anthropic, you\'ll already have the spend
        monitoring in place to avoid surprise bills.''', BODY_J),
        sp(8),

        p('9.7  Retrieval-Augmented Generation (RAG)', H2),
        p('''As your content library grows, Scouts will want semantic search — "stories with
        unreliable narrators" or "fintech pitches". Classic SQL LIKE search won\'t cut it.
        Learn <b>vector embeddings</b> and <b>pgvector</b> — a PostgreSQL extension you can
        add to your existing RDS instance. No separate vector DB needed. Groq and Anthropic
        both provide embeddings APIs.''', BODY_J),
        sp(8),

        p('9.8  Evaluation & Testing AI Features', H2),
        p('''AI output is non-deterministic — unit tests cannot cover it. Build a <b>golden
        test set</b> of 20–30 ideas with expected output characteristics. Run prompts against
        them after every change and compare. Open-source tools like <b>PromptFoo</b> can
        automate this. This is how you safely iterate on prompts without breaking existing
        behaviour.''', BODY_J),
        sp(8),

        p('9.9  Recommended Learning Resources', H2),
        tool_table([
            ('console.groq.com / docs',   'Groq API reference, JSON mode docs, model benchmarks — your current primary provider.'),
            ('docs.anthropic.com',         'Prompt engineering guide, tool_use, prompt caching — reference for when you switch to Claude.'),
            ('DeepLearning.AI short courses', 'Free: "ChatGPT Prompt Engineering", "Building Systems with LLMs", "RAG". 1–2 hours each.'),
            ('PromptFoo',                  'Open-source LLM eval tool. Run your prompts against a test set automatically.'),
            ('"Designing ML Systems" (Chip Huyen)', 'Covers production AI system design — directly applicable to scaling CritiCast\'s AI features.'),
            ('pgvector GitHub',            'Drop-in vector search for PostgreSQL. Lowest-friction path to semantic search on your existing RDS.'),
            ('LangChain4j',                'Java LLM orchestration library. Useful if your AI service layer grows complex — agents, RAG pipelines, memory.'),
        ]),
        sp(8),
    ]

    # ── 10. FEATURE STATUS ────────────────────────────────────────────────────
    story += [
        section_header('10.  Feature Status (June 2026)', ''),
        tool_table([
            ('Auth — JWT + OAuth2 (Google, GitHub)', 'SHIPPED'),
            ('Auth — Facebook / X OAuth',            'PARTIAL — dev mode only, needs App Review'),
            ('Idea / Story CRUD (4 categories)',      'SHIPPED'),
            ('Critiques',                             'SHIPPED'),
            ('CritiScore (Bayesian weighted score)',  'SHIPPED'),
            ('Feed Scoring Algorithm',                'SHIPPED'),
            ('AI Critic (3-perspective)',             'SHIPPED — Groq llama-3.3-70b'),
            ('AI Insights (Scout/Admin gated)',       'SHIPPED — Groq llama-3.3-70b'),
            ('Writing Assistant',                     'SHIPPED'),
            ('Co-Write (StorySession multi-turn)',    'SHIPPED'),
            ('Visual Pitch (slide deck)',             'SHIPPED'),
            ('Pre-Publish Review',                   'SHIPPED — STORY/CONTENT DRAFT, ≥300 words'),
            ('Pitch Builder',                         'SHIPPED — 5 credits/day, hidden for STORY'),
            ('Character Extraction',                  'SHIPPED'),
            ('AI Usage Quota tracking',               'SHIPPED'),
            ('Follow / Following',                    'SHIPPED'),
            ('Direct Messaging',                      'SHIPPED'),
            ('Notifications (3s polling)',            'SHIPPED'),
            ('Shortlisting',                          'SHIPPED'),
            ('Scout Requests',                        'SHIPPED'),
            ('Collaborations',                        'SHIPPED'),
            ('Mobile OAuth deep-link',               'SHIPPED'),
            ('Swagger / OpenAPI UI',                  'SHIPPED — /swagger-ui.html'),
            ('Web Frontend (Vercel, Next.js)',        'SHIPPED — auto-deploys on push'),
            ('Android App (Expo SDK 54)',             'IN PROGRESS — code ready, pending $25 Play Store fee'),
            ('V28 Originality Score migration',       'PLANNED — AI-powered, STORY+CONTENT only'),
            ('GitHub Actions CI/CD',                  'PLANNED — automated test + EC2 deploy on push'),
            ('SSE Streaming for AI responses',        'PLANNED'),
            ('SEO — Open Graph meta tags',            'PLANNED'),
            ('Analytics (PostHog)',                   'PLANNED'),
            ('Semantic Search (pgvector)',             'PLANNED'),
        ]),
        sp(8),
    ]

    doc.build(story, onFirstPage=on_page, onLaterPages=on_page)
    print('PDF written: Criticast_Project_Overview.pdf')

if __name__ == '__main__':
    build()
