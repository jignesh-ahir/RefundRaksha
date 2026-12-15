# RefundRaksha --- Secure Application Development Specification

**Document type:** Product Requirements + Technical Architecture +
Development Runbook\
**Product:** RefundRaksha\
**Version:** 1.0\
**Target market:** India\
**Initial release:** Responsive web application / Progressive Web App
(PWA)\
**Status:** Development specification

------------------------------------------------------------------------

## 0. Important engineering statement

No software specification, AI coding prompt, test suite, or hosting
provider can guarantee an application will be completely free of
defects, outages, vulnerabilities, or data loss. This document is
designed to reduce those risks through secure defaults, staged
implementation, explicit acceptance criteria, automated tests, human
review, and controlled releases.

**Do not launch with real consumer documents until the security,
privacy, backup, recovery, and access-control checks in this document
pass.** A successful build or deployment is not proof of security.

------------------------------------------------------------------------

# 1. Product overview

## 1.1 Product vision

RefundRaksha helps Indian consumers organize online-shopping refund and
complaint cases. A user can record an order, document a problem,
preserve supporting evidence, track follow-up dates, create a factual
complaint draft, and find official grievance channels.

RefundRaksha is an independent private tool. It is not affiliated with
any marketplace, seller, payment provider, regulator, or government
department. It does not make decisions for sellers, file complaints
automatically unless a future authorized integration is implemented, or
guarantee refunds or legal outcomes.

## 1.2 Problem statement

Consumers may have order details, invoices, screenshots, email
conversations, support reference numbers, promised dates, and refund
updates spread across multiple apps and devices. This makes it difficult
to reconstruct what happened and decide what to do next.

## 1.3 Product goals

1.  Make it easy to create and maintain a refund case.
2.  Keep evidence associated with the correct case.
3.  Show a clear, user-controlled case timeline.
4.  Remind users about follow-up dates they choose.
5.  Generate an editable, factual complaint draft and PDF.
6.  Explain possible next steps and link to official sources.
7.  Protect personal data and uploaded documents.
8.  Work well on low-cost Android phones and common mobile browsers.
9.  Validate real user demand before adding costly features.

## 1.4 Non-goals for the first release

-   No automatic login to shopping marketplaces.
-   No scraping of Amazon, Flipkart, or other services.
-   No automatic access to users' email inboxes.
-   No automatic filing of legal or government complaints.
-   No promise or prediction that a refund will be granted.
-   No legal representation or legal advice.
-   No payment collection in the MVP.
-   No public sharing of cases or evidence.
-   No AI analysis of sensitive documents in the MVP.
-   No native Android or iOS application in the first release.

## 1.5 Intended users

-   Indian consumers who shop online.
-   Users managing one or more return, refund, cancellation,
    damaged-item, wrong-item, missing-item, or service complaints.
-   Users who need a clear record of their communications and evidence.

## 1.6 Core user journey

1.  Visitor reads the product explanation and privacy summary.
2.  User registers and verifies their email.
3.  User creates a case manually.
4.  User records order, seller/platform, amount, issue type, and dates.
5.  User uploads supporting files.
6.  User records communications and reference numbers.
7.  User sets a follow-up reminder.
8.  User reviews the case timeline.
9.  User generates and reviews a complaint draft.
10. User downloads or copies the draft and independently submits it
    through the relevant official channel.
11. User records the outcome and closes the case.
12. User can export or delete their data and account.

------------------------------------------------------------------------

# 2. MVP scope and release criteria

## 2.1 MVP features

  -----------------------------------------------------------------------
  Feature                             MVP requirement
  ----------------------------------- -----------------------------------
  Landing page                        Explain product, limitations,
                                      pricing status, privacy and contact
                                      details

  Registration                        Email/password or secure
                                      passwordless email flow

  Email verification                  Required before creating cases

  Login/logout                        Secure session handling

  Password reset                      Secure, expiring reset flow

  Case management                     Create, view, edit, archive and
                                      delete own cases

  Case categories                     Refund pending, damaged item, wrong
                                      item, missing item, cancellation,
                                      return issue, other

  Case timeline                       User-entered events with timestamps

  Evidence vault                      Private upload, list, download and
                                      delete

  Reminders                           User-selected due dates and in-app
                                      reminder list

  Complaint draft                     Template-based, editable factual
                                      draft

  PDF export                          Generate a downloadable PDF

  Official resources                  Curated links to official consumer
                                      grievance channels

  Settings                            Profile, privacy, export, deletion
                                      and logout

  Admin operations                    Minimal operational monitoring; no
                                      routine access to user documents
  -----------------------------------------------------------------------

## 2.2 Defer until after validation

-   AI document extraction.
-   AI complaint drafting.
-   OCR.
-   WhatsApp notifications.
-   Email inbox integrations.
-   Marketplace integrations.
-   Subscription payments.
-   Family/shared accounts.
-   Native mobile apps.
-   Automatic case status checks.

Any later feature must have a written product requirement, data-flow
review, privacy review, security review, and acceptance tests before
implementation.

## 2.3 MVP launch gate

Do not launch to the public until all of the following are true:

-   All critical and high-severity security findings are fixed.
-   Cross-user data access tests pass.
-   Private storage access tests pass.
-   Account deletion is tested end-to-end.
-   Backup and restore have been tested.
-   Production secrets are not present in the repository or client
    bundle.
-   Privacy policy and terms are published and reviewed.
-   Error monitoring is configured without logging sensitive user
    content.
-   Production smoke tests pass.
-   A rollback procedure exists.
-   A human has reviewed the release.

------------------------------------------------------------------------

# 3. Recommended technology stack

Use supported, maintained versions and pin dependencies through the
lockfile. Check official documentation before upgrading major versions.

  -----------------------------------------------------------------------
  Layer                   Recommended technology  Purpose
  ----------------------- ----------------------- -----------------------
  Web application         Next.js App Router +    UI and server-side
                          TypeScript              application

  Styling                 Tailwind CSS            Responsive design

  UI components           Accessible reusable     Consistent UI
                          components              

  Database                Supabase PostgreSQL     Structured records

  Authentication          Supabase Auth           Identity and sessions

  File storage            Supabase private        Invoices, images and
                          Storage                 PDFs

  Hosting                 Vercel or another       Web deployment
                          supported Next.js host  

  Source control          GitHub private          Version control and
                          repository              review

  Validation              Zod                     Server-side input
                                                  validation

  Testing                 Vitest + React Testing  Unit, component and
                          Library + Playwright    end-to-end tests

  Error monitoring        Privacy-configured      Operational errors
                          monitoring service      

  PDF generation          Maintained server-side  Complaint document
                          PDF library             export

  PWA                     Web app manifest +      Installable web
                          service worker          experience
  -----------------------------------------------------------------------

### 3.1 Cost and hosting notes

Free tiers are suitable for prototyping and limited beta testing, not a
promise of production-grade reliability. Verify current limits, data
location, backup features, retention, and service terms before selecting
a provider.

Before accepting real user data, determine: - Where production data and
backups are stored. - Whether the chosen plan supports point-in-time
recovery or suitable backups. - What happens when usage limits are
exceeded. - Whether the provider's terms meet the product's privacy and
security needs. - Whether a paid plan is required for reliable
production operation.

Do not select infrastructure solely because it is free.

------------------------------------------------------------------------

# 4. System architecture

## 4.1 High-level architecture

``` text
User's browser / installed PWA
            |
            | HTTPS
            v
Next.js application
  |        |         |
  |        |         +--> Server-side validation (Zod)
  |        |
  |        +------------> Supabase Auth
  |
  +---------------------> PostgreSQL (RLS enabled)
  |
  +---------------------> Private object storage
  |
  +---------------------> Reminder processing
  |
  +---------------------> PDF generation
```

## 4.2 Architecture rules

1.  Browser clients may use only the Supabase publishable/anon key.
2.  The Supabase service-role/secret key must only exist in trusted
    server environments and must never be exposed to the browser.
3.  Every database query involving user-owned data must be protected by
    RLS and, where appropriate, explicit ownership checks.
4.  All writes must be validated on the server.
5.  Uploaded files must be private by default.
6.  Never construct permanent public URLs for private evidence.
7.  Use short-lived signed URLs only after authorization.
8.  Keep sensitive business logic on the server.
9.  Do not trust a user ID supplied by the browser; derive identity from
    the verified session.
10. Do not rely on hidden UI controls as security boundaries.
11. Do not store invoices or screenshots as Base64 in PostgreSQL.
12. Do not cache private case data in a public/shared cache or
    service-worker cache.

## 4.3 Environments

Maintain separate environments:

-   **Local:** Developer machine and local test data.
-   **Preview/staging:** Test deployment with synthetic data and
    separate Supabase project.
-   **Production:** Real user data, restricted access, backups and
    monitoring.

Never use real consumer documents in development or staging unless a
documented, approved process requires it and protections are equivalent
to production.

------------------------------------------------------------------------

# 5. Repository structure

Suggested structure:

``` text
refundraksha/
├── public/
│   ├── icons/
│   ├── images/
│   └── manifest.webmanifest
├── src/
│   ├── app/
│   │   ├── (marketing)/
│   │   │   ├── page.tsx
│   │   │   ├── privacy/
│   │   │   └── terms/
│   │   ├── (auth)/
│   │   │   ├── login/
│   │   │   ├── register/
│   │   │   └── reset-password/
│   │   ├── (dashboard)/
│   │   │   ├── dashboard/
│   │   │   ├── cases/
│   │   │   ├── evidence/
│   │   │   ├── reminders/
│   │   │   └── settings/
│   │   ├── api/
│   │   │   ├── cases/
│   │   │   ├── evidence/
│   │   │   ├── reminders/
│   │   │   └── exports/
│   │   ├── layout.tsx
│   │   └── globals.css
│   ├── components/
│   │   ├── ui/
│   │   ├── forms/
│   │   ├── cases/
│   │   ├── evidence/
│   │   └── navigation/
│   ├── features/
│   │   ├── auth/
│   │   ├── cases/
│   │   ├── evidence/
│   │   ├── reminders/
│   │   └── documents/
│   ├── lib/
│   │   ├── supabase/
│   │   ├── validation/
│   │   ├── security/
│   │   ├── pdf/
│   │   └── utils/
│   ├── types/
│   └── middleware.ts
├── supabase/
│   ├── migrations/
│   ├── seed.sql
│   └── tests/
├── tests/
│   ├── unit/
│   ├── integration/
│   └── e2e/
├── docs/
│   ├── architecture.md
│   ├── threat-model.md
│   ├── incident-response.md
│   └── release-checklist.md
├── .env.example
├── .gitignore
├── PROJECT_CONTEXT.md
├── README.md
└── package.json
```

This is a target structure, not a requirement to create every folder
immediately. Keep the implementation simple and add modules when needed.

------------------------------------------------------------------------

# 6. Data model

Use UUID primary keys, UTC timestamps, foreign keys, constraints and
indexes. Store currency as an integer number of paise where possible, or
use an exact numeric type. Do not use floating-point values for money.

## 6.1 `profiles`

  Column               Type          Notes
  -------------------- ------------- -----------------------------------
  id                   UUID          Primary key; same as auth user ID
  display_name         TEXT          Optional
  preferred_language   TEXT          `en`, `hi`, `gu`
  created_at           TIMESTAMPTZ   Server-generated
  updated_at           TIMESTAMPTZ   Server-generated

Avoid collecting unnecessary profile information. Do not collect
Aadhaar, PAN, bank credentials, marketplace passwords, or unrelated
personal details.

## 6.2 `cases`

  -----------------------------------------------------------------------
  Column                  Type                    Notes
  ----------------------- ----------------------- -----------------------
  id                      UUID                    Primary key

  user_id                 UUID                    References auth user

  order_reference         TEXT                    Optional; avoid
                                                  unnecessary full order
                                                  details

  platform_name           TEXT                    User-entered

  seller_name             TEXT                    Optional

  product_name            TEXT                    User-entered

  order_amount_paise      BIGINT                  Non-negative

  currency                TEXT                    Default `INR`

  issue_type              TEXT                    Controlled enum/check

  description             TEXT                    Length-limited

  complaint_reference     TEXT                    Optional

  purchase_date           DATE                    Optional

  complaint_date          DATE                    Optional

  expected_refund_date    DATE                    Optional

  status                  TEXT                    Controlled enum/check

  resolved_amount_paise   BIGINT                  Optional

  resolved_at             TIMESTAMPTZ             Optional

  created_at              TIMESTAMPTZ             Server-generated

  updated_at              TIMESTAMPTZ             Server-generated
  -----------------------------------------------------------------------

## 6.3 `case_events`

  -----------------------------------------------------------------------
  Column                  Type                    Notes
  ----------------------- ----------------------- -----------------------
  id                      UUID                    Primary key

  case_id                 UUID                    Foreign key

  user_id                 UUID                    Owner

  event_type              TEXT                    Controlled value

  title                   TEXT                    Length-limited

  description             TEXT                    Optional

  event_date              TIMESTAMPTZ             User-entered or server
                                                  timestamp; label source

  created_at              TIMESTAMPTZ             Server-generated
  -----------------------------------------------------------------------

Do not silently rewrite historical events. If an event is corrected,
record the correction clearly or maintain an audit trail.

## 6.4 `evidence_files`

  Column               Type          Notes
  -------------------- ------------- --------------------------
  id                   UUID          Primary key
  case_id              UUID          Foreign key
  user_id              UUID          Owner
  storage_path         TEXT          Private object path
  original_filename    TEXT          Sanitized display name
  detected_mime_type   TEXT          Server-verified
  file_size_bytes      BIGINT        Enforce limit
  checksum             TEXT          Optional integrity check
  created_at           TIMESTAMPTZ   Server-generated

Never store a public URL for a private evidence object.

## 6.5 `reminders`

  Column       Type          Notes
  ------------ ------------- --------------------------
  id           UUID          Primary key
  case_id      UUID          Foreign key
  user_id      UUID          Owner
  due_at       TIMESTAMPTZ   Stored in UTC
  message      TEXT          Length-limited
  status       TEXT          pending, sent, cancelled
  created_at   TIMESTAMPTZ   Server-generated

A reminder must not be marked as sent unless the delivery system
confirms it.

## 6.6 `complaint_documents`

  Column             Type          Notes
  ------------------ ------------- ---------------------
  id                 UUID          Primary key
  case_id            UUID          Foreign key
  user_id            UUID          Owner
  storage_path       TEXT          Private PDF path
  template_version   TEXT          Version of template
  created_at         TIMESTAMPTZ   Server-generated

## 6.7 Data integrity

-   Add foreign keys and suitable `ON DELETE` behavior.
-   Use database constraints for valid status and issue types.
-   Use indexes on `user_id`, `case_id`, `status`, `created_at`, and
    reminder due time as appropriate.
-   Enforce non-negative monetary values.
-   Enforce maximum text lengths.
-   Use transactions for multi-step operations.
-   Ensure deleting a case also deletes or schedules deletion of its
    evidence and generated files.
-   Avoid cascading deletion that could remove unrelated users' data.
-   Document retention and deletion behavior.

------------------------------------------------------------------------

# 7. Security architecture and threat model

Security must be implemented at the database, server, storage, browser,
and operational layers.

## 7.1 Data classification

  -----------------------------------------------------------------------
  Data                    Classification          Protection
  ----------------------- ----------------------- -----------------------
  Public marketing        Public                  Integrity controls
  content                                         

  Account email           Personal                Access control,
                                                  encryption in transit

  Case descriptions       Personal/confidential   RLS, least privilege

  Order details           Personal/confidential   RLS, minimization

  Invoices/screenshots    Highly sensitive        Private storage, signed
                          personal documents      access, strict
                                                  authorization

  Authentication secrets  Secret                  Managed secret storage;
                                                  never log

  Service-role keys       Critical secret         Server only; restricted
                                                  access
  -----------------------------------------------------------------------

## 7.2 Threats and mitigations

  -----------------------------------------------------------------------
  Threat                              Required mitigation
  ----------------------------------- -----------------------------------
  User A reads User B's case          PostgreSQL RLS; ownership tests

  User guesses evidence URL           Private bucket; short-lived signed
                                      URLs

  User changes case ID in request     Server authorization and RLS

  Malicious file upload               Extension allowlist, MIME/content
                                      checks, size limits, safe download
                                      headers, malware scanning where
                                      available

  SQL injection                       Parameterized queries and safe
                                      database client

  XSS                                 Output encoding, safe rendering,
                                      content security policy

  CSRF                                Secure session design and origin
                                      protections where applicable

  Brute-force login                   Auth provider protections, rate
                                      limits, monitoring

  Credential leakage                  Environment secrets; secret
                                      scanning; rotation

  Sensitive logs                      Redaction; no document content or
                                      tokens in logs

  Dependency vulnerability            Lockfile, automated scanning,
                                      timely updates

  Insecure PDF generation             Escape user content; safe
                                      templates; server-side validation

  Denial of service                   Rate limits, request/file quotas,
                                      provider protections

  Backup exposure                     Restricted access, encryption,
                                      retention controls

  Insider access                      Least privilege, audit trails, no
                                      routine document access

  Account takeover                    Email verification, secure reset,
                                      session revocation
  -----------------------------------------------------------------------

## 7.3 Mandatory security controls

### Authentication and sessions

-   Use a supported authentication provider.
-   Verify email before allowing case creation.
-   Use secure, HTTP-only cookies where the selected auth architecture
    supports them.
-   Set appropriate `Secure` and `SameSite` cookie attributes.
-   Protect password reset flows against account enumeration where
    possible.
-   Revoke sessions on logout and account deletion.
-   Never store raw passwords.
-   Do not implement custom password cryptography.

### Authorization and RLS

Enable RLS on every table accessible through the client API.

Conceptual policy for a user-owned table:

``` sql
ALTER TABLE public.cases ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can read their own cases"
ON public.cases
FOR SELECT
TO authenticated
USING (auth.uid() = user_id);

CREATE POLICY "Users can create their own cases"
ON public.cases
FOR INSERT
TO authenticated
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update their own cases"
ON public.cases
FOR UPDATE
TO authenticated
USING (auth.uid() = user_id)
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can delete their own cases"
ON public.cases
FOR DELETE
TO authenticated
USING (auth.uid() = user_id);
```

This is an illustrative starting point, not a complete production
migration. Equivalent ownership policies must be designed for every
related table and storage object. Test policies using real authenticated
sessions for two different users.

### File upload security

-   Allow only required formats: PDF, JPEG, PNG and WebP.
-   Set a strict initial size limit, for example 5 MB per file.
-   Verify file content server-side; do not trust filename or browser
    MIME type.
-   Generate storage object names on the server.
-   Keep buckets private.
-   Enforce ownership in storage policies.
-   Do not execute or render uploaded HTML or scripts.
-   Use safe content disposition and content type on downloads.
-   Consider malware scanning before production scale.
-   Apply upload rate and storage quotas.
-   Do not expose storage service credentials to the browser.

### Application security headers

Configure and test: - Content-Security-Policy appropriate to the app. -
Strict-Transport-Security on HTTPS production. - X-Content-Type-Options:
nosniff. - Referrer-Policy. - Frame restrictions using CSP
`frame-ancestors`. - Permissions-Policy. - Secure cookie settings.

Do not blindly copy a restrictive CSP that breaks required scripts.
Start with report-only mode, review violations, then enforce a tested
policy.

### Secrets management

Example `.env.example`:

``` dotenv
NEXT_PUBLIC_SUPABASE_URL=
NEXT_PUBLIC_SUPABASE_ANON_KEY=
SUPABASE_SERVICE_ROLE_KEY=
APP_BASE_URL=
```

Rules: - `.env.local` must be ignored by Git. - Only public
configuration may use a `NEXT_PUBLIC_` prefix. - Service-role keys must
be server-only. - Use the hosting provider's encrypted
environment-variable manager. - Never paste production secrets into AI
prompts, screenshots, issues, or logs. - Rotate any key that may have
been exposed. - Use separate credentials for local, staging and
production.

------------------------------------------------------------------------

# 8. Privacy and legal readiness for India

This section is an engineering checklist, not legal advice. Obtain
qualified legal/privacy review before public launch and re-check
applicable law and commencement dates at launch.

## 8.1 Data minimization

Collect only what is required for the product.

Do not request: - Marketplace passwords. - Bank login credentials. -
Card CVV or full card details. - Aadhaar or PAN unless a separately
justified lawful need exists. - Contacts or location without a clear
feature requirement. - Full email inbox access in the MVP.

Allow users to redact unrelated personal details from uploaded evidence
where practical.

## 8.2 Privacy notice

Explain in clear language: - Who operates the application. - What data
is collected. - Why each category is needed. - Where data is processed
and stored. - Which processors receive data. - How long data is
retained. - How users can access, correct, export or delete data. - How
consent can be withdrawn where applicable. - How to contact the
privacy/grievance contact. - How security incidents are handled.

## 8.3 Consent and user rights

Design workflows to support applicable obligations under India's Digital
Personal Data Protection framework and rules, including: - Clear notices
and purposes. - Valid consent where required. - Withdrawal mechanisms. -
Access and correction workflows as applicable. - Erasure workflows
subject to lawful retention requirements. - Grievance contact and
handling. - Reasonable security safeguards. - Breach response processes.

Verify which provisions are in force at the actual launch date and
whether any additional sector-specific obligations apply.

## 8.4 Legal positioning

-   State that RefundRaksha is an independent private service.
-   Do not use government emblems or imply government endorsement.
-   Do not claim affiliation with marketplaces.
-   Do not guarantee refunds or legal outcomes.
-   Clearly distinguish factual organization from legal advice.
-   Link to official grievance channels and explain that the user
    submits independently.
-   Review brand name, trademark and domain availability before public
    use.

Official consumer resource to verify before launch:
https://consumerhelpline.gov.in/

------------------------------------------------------------------------

# 9. UX and functional requirements

## 9.1 Design principles

-   Mobile-first, lightweight interface.
-   Accessible contrast and readable text.
-   Clear status labels, not color alone.
-   Simple forms with helpful validation.
-   Autosave only when safe and clearly indicated.
-   Confirm destructive actions.
-   Show upload progress and failure states.
-   Provide empty, loading, success and error states.
-   Do not use misleading urgency or refund guarantees.
-   Support English first; add Hindi and Gujarati with reviewed
    translations.

## 9.2 Required screens

1.  Landing page.
2.  Sign up.
3.  Login.
4.  Email verification.
5.  Password reset.
6.  Dashboard.
7.  Case list and filters.
8.  Create case.
9.  Case details.
10. Case timeline.
11. Evidence list and upload.
12. Complaint draft editor.
13. PDF preview/download.
14. Reminder list.
15. Profile/settings.
16. Data export.
17. Account deletion.
18. Privacy policy.
19. Terms.
20. Contact/grievance page.

## 9.3 Case status model

Use controlled states, with explicit user action:

-   `draft`
-   `submitted`
-   `awaiting_response`
-   `follow_up_due`
-   `escalation_considered`
-   `resolved`
-   `closed`

Do not automatically infer that a seller has received or accepted a
complaint. Make it clear when a status is entered by the user versus
received from a verified integration.

## 9.4 Complaint draft requirements

The complaint generator must: - Use only information provided by the
user or explicitly verified sources. - Preserve dates, amounts and
reference numbers accurately. - Label missing fields. - Never invent
facts, promises, legal sections, or communications. - Clearly label the
output as a draft. - Allow editing before download. - Include an
evidence index. - Avoid presenting a legal conclusion as fact. - Include
a generation timestamp and template version.

------------------------------------------------------------------------

# 10. AI-assisted development rules

AI coding tools can accelerate development but may produce insecure or
incorrect code. Treat AI output as untrusted code until reviewed and
tested.

## 10.1 Rules for every AI coding task

1.  Ask the AI to inspect existing files before changing them.
2.  Give it this specification and the current project context.
3.  Work on one milestone at a time.
4.  Ask for a plan before broad changes.
5.  Require it to list files changed and explain why.
6.  Require tests for each feature.
7.  Run lint, type checks, tests and production build.
8.  Review SQL migrations and RLS policies manually.
9.  Never provide production secrets.
10. Do not accept claims such as "fully secure" without evidence.
11. Do not let AI remove tests or disable security controls to make a
    build pass.
12. Commit after each verified milestone.

## 10.2 Master prompt for the AI coding assistant

Copy this prompt into your coding agent:

``` text
You are the senior engineer responsible for implementing
RefundRaksha using the attached project specification.

PRODUCT:
RefundRaksha is an independent consumer refund case
organization and evidence-management PWA for India.

STACK:
- Next.js App Router
- TypeScript
- Tailwind CSS
- Supabase PostgreSQL
- Supabase Auth
- Supabase private Storage
- Zod validation
- Vitest and Playwright

NON-NEGOTIABLE SECURITY RULES:
1. Never expose service-role keys to browser code.
2. Enable RLS on all user-owned tables.
3. Derive user identity from the authenticated session.
4. Never trust client-supplied user_id.
5. Keep evidence in private storage.
6. Authorize every file access.
7. Validate all inputs server-side.
8. Never log secrets or sensitive document content.
9. Do not store uploaded files as Base64 in PostgreSQL.
10. Test isolation with two independent users.
11. Implement secure account deletion.
12. Do not disable security controls to fix tests.

DEVELOPMENT PROCESS:
- Inspect the repository before modifying files.
- Read PROJECT_CONTEXT.md and this specification.
- Work only on the current milestone.
- First provide an implementation plan.
- Identify security and privacy implications.
- Implement the smallest complete feature.
- Add unit, integration and end-to-end tests.
- Run lint, typecheck, tests and production build.
- Report all failures honestly.
- List changed files and migration effects.
- Never claim a test passed unless it was run.
- Never claim the app is secure merely because it builds.

QUALITY:
- Strict TypeScript.
- Accessible responsive UI.
- Clear loading, empty and error states.
- No duplicated business logic.
- No unnecessary dependencies.
- Maintainable code and documentation.

Do not proceed to the next milestone until the
current milestone passes its acceptance criteria.
```

------------------------------------------------------------------------

# 11. Step-by-step implementation milestones

## Milestone 0 --- Product and repository setup

Tasks: - Create private GitHub repository. - Create Next.js project. -
Add this specification as `docs/REFUNDRAKSHA_SPEC.md`. - Create
`PROJECT_CONTEXT.md`. - Configure formatting, linting and TypeScript. -
Add `.env.example` and `.gitignore`. - Create local development
instructions.

Acceptance: - Clean installation works. - `npm run lint` passes. -
`npx tsc --noEmit` passes. - `npm run build` passes. - No secrets in Git
history.

## Milestone 1 --- UI foundation

Tasks: - Landing page. - Responsive dashboard shell. - Navigation. -
Reusable form fields and buttons. - Loading, empty and error states. -
Accessible colors and focus states.

Acceptance: - All layouts work at mobile and desktop sizes. - Keyboard
navigation works. - No horizontal overflow at target mobile widths. - UI
does not expose another user's information.

## Milestone 2 --- Database and authentication

Tasks: - Create Supabase staging project. - Add migrations. - Configure
authentication. - Create RLS policies. - Configure private storage. -
Create two test users.

Acceptance: - User A cannot read, update or delete User B's records. -
Anonymous users cannot read private records. - Unverified users cannot
create cases. - Service-role key is absent from browser bundle. -
Storage ownership policies pass tests.

## Milestone 3 --- Case management

Tasks: - Create case form. - Case list. - Case details. - Edit and
archive. - Status changes. - Timeline entries.

Acceptance: - Valid case can be created. - Invalid amounts and dates are
rejected. - Ownership is enforced on every operation. - Timeline records
are correctly associated. - Errors are understandable and do not leak
internal details.

## Milestone 4 --- Evidence management

Tasks: - Secure upload. - File validation. - Private storage. - Evidence
listing. - Authorized download. - Delete evidence.

Acceptance: - Disallowed file types are rejected. - Oversized files are
rejected. - User A cannot download User B's evidence. - Expired signed
URLs stop working. - Failed uploads do not leave inconsistent database
records. - Deletion removes or schedules removal of the stored object.

## Milestone 5 --- Reminders

Tasks: - Create reminder. - Edit/cancel reminder. - Reminder list. -
Reliable scheduled processing. - Delivery logging.

Acceptance: - Time zones are handled correctly. - A reminder is not
marked delivered without confirmation. - Duplicate sends are prevented
using idempotency. - Cancelled reminders are not sent. - Failed
deliveries can be retried safely.

## Milestone 6 --- Complaint PDF

Tasks: - Structured template. - Draft editor. - Validation of missing
fields. - PDF generation. - Private download.

Acceptance: - Amounts and dates match stored records. - User content is
escaped safely. - Missing information is not fabricated. - User reviews
the draft before final generation. - PDF is accessible only to its
owner.

## Milestone 7 --- Privacy and account controls

Tasks: - Privacy policy. - Terms. - Data export. - Account deletion
request. - Case and evidence deletion. - Session revocation. - Retention
workflow.

Acceptance: - User can request account deletion. - Deletion covers
database records, storage objects, generated files and relevant backups
according to documented retention rules. - Deletion completion is not
claimed until all required steps are verified. - Any legally required
retention is disclosed and handled appropriately.

## Milestone 8 --- QA and security review

Tasks: - Unit tests. - Integration tests. - End-to-end tests. - RLS
tests. - File access tests. - Dependency audit. - Browser
compatibility. - Performance checks. - Accessibility checks. - Backup
restore drill.

Acceptance: - No unresolved critical or high security findings. - All
required tests pass. - Backup restore succeeds. - Production secrets are
correctly configured. - Release rollback is tested.

## Milestone 9 --- Staging and production deployment

Tasks: - Deploy staging. - Run smoke tests. - Configure production
environment. - Apply reviewed migrations. - Deploy production. - Verify
HTTPS, redirects, auth and storage. - Enable monitoring and alerts. -
Document rollback.

Acceptance: - Production smoke tests pass. - No staging secrets or data
are used in production. - Monitoring does not collect private case
content. - A rollback path is available.

## Milestone 10 --- Public beta

Tasks: - Invite a small group of consenting beta users. - Provide clear
beta terms. - Gather usability feedback. - Monitor errors and support
requests. - Fix defects before wider launch.

Acceptance: - Users can complete the full case journey. - No critical
data isolation issues. - Users understand the app's limitations. -
Support and incident contact is operational.

------------------------------------------------------------------------

# 12. Testing strategy

## 12.1 Required test categories

  Test type       Examples
  --------------- ----------------------------------------------------------
  Unit            Amount validation, status transitions, date calculations
  Component       Forms, upload state, dashboard
  Integration     Database CRUD, RLS, storage policies
  End-to-end      Register to case creation to PDF download
  Security        Cross-user access, IDOR, upload validation
  Accessibility   Keyboard, labels, contrast
  Performance     Mobile load, large case lists, upload behavior
  Recovery        Backup restoration and deletion workflows

## 12.2 Two-user isolation test

Create: - User A with Case A and Evidence A. - User B with Case B and
Evidence B.

Attempt, while authenticated as User A: - Read Case B by UUID. - Update
Case B. - Delete Case B. - Read Evidence B. - Download Evidence B. -
Generate a PDF for Case B. - Create a timeline event under Case B.

Every unauthorized operation must fail without revealing sensitive data.

Repeat in the opposite direction.

## 12.3 Essential edge cases

-   Empty required fields.
-   Invalid date order.
-   Negative amount.
-   Extremely long input.
-   Duplicate submission.
-   Expired login session.
-   Expired signed URL.
-   Interrupted upload.
-   Unsupported file.
-   Storage quota exceeded.
-   Database timeout.
-   Reminder sent twice.
-   User deletes case while reminder is pending.
-   User deletes account while export is processing.
-   PDF generation with Unicode and Gujarati/Hindi text.
-   Browser refresh during form entry.
-   Network loss during save.

## 12.4 AI QA prompt

``` text
Act as an independent security-focused QA engineer.

Review the RefundRaksha repository and test the current milestone.

Prioritize:
1. Broken access control.
2. IDOR vulnerabilities.
3. RLS bypass.
4. Private storage exposure.
5. Authentication and session weaknesses.
6. Input validation.
7. XSS and injection.
8. Secret leakage.
9. Data deletion failures.
10. Race conditions and duplicate operations.

Use two different authenticated users.
Do not assume the UI is a security boundary.

Run the relevant tests and report:
- Finding
- Severity
- Reproduction steps
- Affected files
- Evidence
- Recommended fix
- Regression test

Do not claim security certification.
Do not silently modify code during the audit.
```

------------------------------------------------------------------------

# 13. Deployment and publishing

## 13.1 Web/PWA launch

1.  Create a private GitHub repository.
2.  Connect it to the hosting provider.
3.  Create separate staging and production environments.
4.  Configure environment variables securely.
5.  Configure the production domain.
6.  Configure HTTPS.
7.  Configure Supabase production URLs and redirect allowlists.
8.  Apply reviewed database migrations.
9.  Verify storage policies.
10. Run production smoke tests.
11. Publish privacy policy and terms.
12. Invite beta users.

Useful official resources: - Next.js: https://nextjs.org/docs -
Supabase: https://supabase.com/docs - Vercel: https://vercel.com/docs -
GitHub: https://docs.github.com

## 13.2 Android publishing later

A PWA can be released first. If demand justifies a Play Store app,
evaluate Capacitor or a native application.

Before Play Store submission: - Create a verified Play Console
account. - Prepare app icon and screenshots. - Prepare privacy policy
URL. - Complete Data Safety declarations. - Declare account creation and
deletion flows accurately. - Complete required testing and production
access steps. - Test the signed release build. - Review current Google
Play policies.

Google Play Console: https://play.google.com/console/

Capacitor: https://capacitorjs.com/docs

## 13.3 iOS publishing later

Only after validating demand: - Enroll in Apple Developer Program. -
Prepare an iOS build. - Test through TestFlight. - Complete App Store
privacy disclosures. - Provide account deletion where account creation
is supported. - Submit for review.

Apple Developer: https://developer.apple.com/

------------------------------------------------------------------------

# 14. Operational readiness

## 14.1 Monitoring

Monitor: - Application availability. - Server errors. - Authentication
failures and unusual activity. - Database performance. - Storage
usage. - Failed uploads. - Reminder delivery failures. - PDF generation
failures. - Backup completion.

Never log: - Passwords. - Access tokens. - Full signed URLs. - Invoice
contents. - Full complaint descriptions. - Payment credentials. -
Unnecessary personal information.

## 14.2 Backup and recovery

Before launch: - Define recovery point objective (RPO). - Define
recovery time objective (RTO). - Enable appropriate database backups. -
Understand object-storage backup requirements separately. - Restrict
backup access. - Test restoration in a non-production environment. -
Document recovery steps. - Define backup retention and deletion
behavior.

A database backup alone may not restore uploaded evidence. Database and
object storage recovery must be planned together.

## 14.3 Incident response

Prepare a written process: 1. Detect and classify incident. 2. Contain
the affected service or credentials. 3. Preserve relevant security logs.
4. Assess affected users and data. 5. Rotate compromised credentials. 6.
Restore from trusted backups if needed. 7. Obtain appropriate
legal/security advice. 8. Notify affected parties and authorities when
legally required. 9. Record corrective actions. 10. Review and improve
controls.

------------------------------------------------------------------------

# 15. Product analytics and business validation

Do not collect excessive tracking data. Measure only what is needed to
improve the product.

Suggested metrics: - Landing page to registration conversion. -
Registration completion. - First case creation. - Evidence upload
completion. - Reminder creation. - Complaint draft generation. - Case
resolution recorded by user. - Weekly active users. - User-reported
usefulness. - Paid conversion after pricing validation.

## 15.1 Initial pricing experiments

Start with a free beta. Later test: - Free: limited active cases. -
One-time paid case pack. - Monthly premium. - Annual family plan.

Do not assume a recurring subscription will work: refund disputes may be
occasional. Validate willingness to pay with real users before building
billing infrastructure.

## 15.2 First validation targets

These are proposed learning targets, not guaranteed outcomes:

-   Interview 30 consumers.
-   Recruit 50 beta users.
-   Observe 30 real case workflows.
-   Ask at least 10 users to evaluate the paid offer.
-   Seek 5 genuine paying customers before investing heavily in growth.

------------------------------------------------------------------------

# 16. Release checklist

## Product

-   [ ] Core user journey works.
-   [ ] Case statuses are understandable.
-   [ ] Complaint draft is editable.
-   [ ] No refund guarantee is implied.
-   [ ] Official links are reviewed.

## Security

-   [ ] RLS enabled on every user-owned table.
-   [ ] Two-user isolation tests pass.
-   [ ] Private storage access tests pass.
-   [ ] No service-role key in client bundle.
-   [ ] Upload validation passes.
-   [ ] Security headers configured.
-   [ ] Rate limits configured.
-   [ ] Dependency audit reviewed.
-   [ ] No critical/high unresolved security findings.

## Privacy

-   [ ] Privacy notice published.
-   [ ] Terms published.
-   [ ] Data minimization reviewed.
-   [ ] Consent and withdrawal workflows reviewed.
-   [ ] Data export tested.
-   [ ] Account deletion tested.
-   [ ] Retention policy documented.
-   [ ] Processor list documented.
-   [ ] Privacy/grievance contact available.

## Reliability

-   [ ] Database backup configured.
-   [ ] Storage recovery plan documented.
-   [ ] Restore drill completed.
-   [ ] Monitoring and alerts configured.
-   [ ] Error handling reviewed.
-   [ ] Rollback tested.

## Publishing

-   [ ] Domain and HTTPS verified.
-   [ ] Production environment checked.
-   [ ] Mobile and desktop tested.
-   [ ] Accessibility reviewed.
-   [ ] Privacy policy URL works.
-   [ ] Support contact works.
-   [ ] Production smoke tests pass.

------------------------------------------------------------------------

# 17. First commands to start development

Install Node.js LTS, Git and VS Code first.

Check:

``` bash
node --version
npm --version
git --version
```

Create the project:

``` bash
npx create-next-app@latest refundraksha
cd refundraksha
npm run dev
```

Create a private GitHub repository and commit the clean starter project:

``` bash
git init
git add .
git commit -m "chore: initialize RefundRaksha"
git branch -M main
git remote add origin YOUR_PRIVATE_GITHUB_REPOSITORY_URL
git push -u origin main
```

Do not paste production credentials into terminal history, source files,
or AI prompts.

------------------------------------------------------------------------

# 18. First AI task --- project initialization

Give your coding agent this task after adding this document to the
repository:

``` text
Read docs/REFUNDRAKSHA_SPEC.md completely.

We are starting Milestone 0 only.

First:
1. Inspect the existing repository.
2. Report the current framework and package versions.
3. Identify missing setup.
4. Propose the smallest safe changes.
5. Create PROJECT_CONTEXT.md.
6. Create or update README.md.
7. Check .gitignore and .env.example.
8. Configure formatting, linting and type checking.
9. Do not create database tables yet.
10. Do not implement authentication yet.
11. Do not add AI, payment, email or marketplace integrations.

After implementation, run:
- npm run lint
- npx tsc --noEmit
- npm run build

Report actual command results.
List changed files.
Do not claim success if any command failed.
Wait for my approval before Milestone 1.
```

------------------------------------------------------------------------

# 19. Definition of done

RefundRaksha is ready for its first public beta only when:

1.  A new user can register and verify their account.
2.  The user can create, edit and close a case.
3.  The user can upload and retrieve their own evidence securely.
4.  The user can create a reminder.
5.  The user can generate and review a factual complaint PDF.
6.  The user can access official grievance resources.
7.  Another user cannot access their records or documents.
8.  The user can export and delete their data.
9.  Privacy, terms, support and incident processes are published.
10. Backup restoration and production smoke tests pass.
11. No critical or high security findings remain unresolved.
12. A human reviewer approves the release.

**Final engineering principle:** Build small, verify every milestone,
protect user data by default, and never confuse a successful deployment
with a secure or reliable product.
