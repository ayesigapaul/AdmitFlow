# API conventions: JSON:API v1.1

**Status:** Team decision (D-002). BRD Annexure A.3 fixes only the paths and their behaviour; *"the rest of the design is the team's."*
**Spec:** <https://jsonapi.org/format/> (v1.1) and <https://jsonapi.org/recommendations/>.
**Resolves:** SPEC-12 (request/response payloads, status codes, error bodies for the fixed endpoints).

Every AdmitFlow REST endpoint follows JSON:API, except the few documented exceptions in §8. The fixed `/api/v1/...` paths
and methods are **not changed** by anything in this document.

---

## 1. Media type and content negotiation

| | Rule |
|---|---|
| Response `Content-Type` | `application/vnd.api+json`. If the client's `Accept` allows only `application/json`, the same body is sent as `application/json` (D-020). Errors are always `application/vnd.api+json`. |
| Request `Content-Type` | `application/vnd.api+json`. **Also accept `application/json`**, so curl, Postman and any HTTP client that sends plain JSON still works. This is a deliberate leniency, logged in D-002. |
| 415 Unsupported Media Type | Request uses `application/vnd.api+json` with any media-type parameter other than `ext`/`profile` (spec MUST) |
| 406 Not Acceptable | Every JSON:API instance in `Accept` carries a parameter other than `ext`/`profile` (spec MUST) |
| Extensions / profiles | None in Release 1.0 |

## 2. Naming

| Thing | Convention | Example |
|---|---|---|
| Resource `type` | plural, kebab-case, used consistently | `applications`, `document-reviews`, `round-executions` |
| Attribute / relationship names | camelCase (spec recommendation) | `cetPercentile`, `responseDeadlineAt`, `preferredBranches` |
| `id` | UUID string (from the DB primary key) | `"5b0c6a0e-6c1e-4c35-9f57-0d1f4c2b7a10"` |
| Business numbers | attributes, never the `id` | `applicationNumber`, `receiptNumber` |
| Dates | ISO-8601 date | `"dateOfBirth": "2008-10-07"` |
| Timestamps | ISO-8601 UTC with `Z` | `"submittedAt": "2026-12-22T11:30:00Z"` |
| Percentiles | JSON number, up to 3 decimals (backed by `BigDecimal`/`numeric(6,3)`) | `97.84` |
| Enums | UPPER_SNAKE strings matching DB CHECK values | `"SUBMITTED"`, `"REJECTED"` |
| Foreign keys | **relationships**, not attributes | `relationships.category.data` |

## 3. Document shape

```jsonc
// success: single resource
{
  "data": {
    "type": "applications",
    "id": "…uuid…",
    "attributes": { … },
    "relationships": { "category": { "data": { "type": "admission-categories", "id": "…" } } },
    "links": { "self": "/api/v1/applications/…" }
  },
  "included": [ … ],          // only when ?include= is used
  "meta": { … }               // optional, never personal data
}
```

- `data` and `errors` **never** appear together. `included` appears only when `data` does.
- Collections return `"data": [ … ]`. An empty result is `"data": []`, not 404.
- Never expose JPA entities directly. Each resource has a mapper that builds the resource object.

## 4. Query parameters

| Parameter | Support in R1.0 |
|---|---|
| `include` | Only where listed per endpoint (§7). An unknown path returns **400** (spec MUST) |
| `sort` | Collections only, on listed fields. `-` prefix = descending, e.g. `sort=meritRank`. Unsupported returns **400** |
| `page[number]`, `page[size]` | Collections. Default size 50, max 200. Top-level `links`: `first`, `prev`, `next`, `last`. `meta.total` = total count |
| `filter[...]` | Per endpoint, e.g. `filter[status]=SUBMITTED` |
| `fields[TYPE]` | Not supported in R1.0, returns **400** |
| Custom params | Must contain a non a-z character. `courseId` qualifies (spec rule) |
| Anything unrecognised | **400**, with `source.parameter` naming it |

## 5. Errors

Every error response (including errors thrown by Spring Security filters and Spring's own errors) uses this format:

```json
{
  "errors": [
    {
      "id": "c0f1…correlation-id",
      "status": "422",
      "code": "VALIDATION_FAILED",
      "title": "Invalid attribute",
      "detail": "Rejection reason is required when the decision is REJECTED.",
      "source": { "pointer": "/data/attributes/rejectionReason" }
    }
  ]
}
```

- `status` is a **string**. `code` is our stable machine code. `id` is the request correlation ID, which also appears in logs.
- `detail` **never echoes submitted values**: no names, phone numbers, DOB, marks or categories (BRD A.4).
- Validation errors report each failing field as its own error object, each with a `source.pointer`.

| HTTP | When | Typical `code` |
|---|---|---|
| 400 | Bad or unsupported query parameter, malformed document | `BAD_QUERY_PARAMETER`, `MALFORMED_DOCUMENT` |
| 401 | Not signed in / bad token / wrong credentials | `UNAUTHENTICATED`, `INVALID_CREDENTIALS` |
| 403 | Same institution, but the role is not allowed (e.g. Verifier runs a round) | `FORBIDDEN_ROLE` |
| **404** | Record doesn't exist **or belongs to another institution** (identical response, AC-1) | `NOT_FOUND` |
| 406 / 415 | Content negotiation (§1) | `NOT_ACCEPTABLE`, `UNSUPPORTED_MEDIA_TYPE` |
| 409 | State conflict | `DUPLICATE_APPLICATION`, `ROUND_ALREADY_RUNNING`, `ROUND_NOT_READY`, `OFFER_NOT_OPEN`, `ACCEPTANCE_DEADLINE_PASSED`, `NO_SUBMISSION_TO_REVIEW` |
| 422 | Well-formed but invalid attributes | `VALIDATION_FAILED`, `TOO_MANY_PREFERENCES`, `FILE_TOO_LARGE`, `FILE_TYPE_NOT_ALLOWED` |
| 500 | Unexpected | `INTERNAL_ERROR` (no stack trace, no detail) |

**Tenant rule:** decide 404 vs 403 *after* tenant scoping. A record in another institution is never "found", so it can never produce 403.

## 6. Actions on the fixed endpoints

JSON:API has no concept of "actions" (RPC endpoints). Every action path in the fixed contract is therefore treated as
**creating a resource**. Each one maps directly to a table in the database design:

| Fixed action path | Creates `type` | DB table |
|---|---|---|
| `POST /auth/login` | `sessions` | (token; no table) |
| `POST /applications/{id}/documents/{docId}/verify` | `document-reviews` | `document_review` |
| `POST /rounds/{id}/run` | `round-executions` | `round_execution` |
| `POST /allotments/{id}/accept` | `acceptances` | `acceptance` |
| `POST /imports/applications` | `import-batches` | `import_batch` |

So these endpoints return **201 Created**, or **202 Accepted** for the async import, with the created resource, as the spec requires.

## 7. The fixed endpoints

> Attribute lists marked *(SPEC-01)* depend on the final applicant field list. Treat them as placeholders until it is confirmed.
> Every example uses invented values.

### 7.1 `POST /api/v1/auth/login`: staff sign in

Request:
```json
{ "data": { "type": "sessions", "attributes": {
    "institutionCode": "VIE",
    "loginIdentifier": "verifier1@example.test",
    "password": "••••••••" } } }
```
`201 Created`:
```json
{ "data": { "type": "sessions", "id": "…uuid…",
    "attributes": { "accessToken": "eyJ…", "tokenType": "Bearer", "expiresAt": "2026-12-22T19:30:00Z" },
    "relationships": { "staffAccount": { "data": { "type": "staff-accounts", "id": "…" } } } },
  "included": [ { "type": "staff-accounts", "id": "…",
    "attributes": { "fullName": "Test Verifier", "roles": ["VERIFIER"] } } ] }
```
- Wrong user, wrong password and wrong institution all return the same **401 `INVALID_CREDENTIALS`**, so the response never reveals which accounts exist.
- The password is never logged or echoed. The token is a JWT (HS256, 8 h) carrying the staff id, `institutionId` and `roles` (D-020). Send it as `Authorization: Bearer <accessToken>`.
- `institutionCode` is needed because login identifiers are unique per institution (DB design).

### 7.2 `POST /api/v1/applications`: submit an application

Request:
```json
{ "data": { "type": "applications",
    "attributes": {
      "dateOfBirth": "2008-10-07", "cetRollNumber": "MHCET-TEST-0001",
      "cetPercentile": 97.84, "mathematicsPercentile": 98.10, "physicsPercentile": 95.02 },
    "relationships": {
      "category": { "data": { "type": "admission-categories", "id": "…" } },
      "preferredBranches": { "data": [
        { "type": "cycle-branches", "id": "…cse…" },
        { "type": "cycle-branches", "id": "…it…" } ] } } } }
```
- **The order of the `preferredBranches` array is the preference order** (1st = highest). Maximum 5, no duplicates. All branches must belong to the open cycle.
- All attributes are required *(SPEC-01, proposal D-023)*. Only a signed-in applicant can submit (`403` for staff).
- Who the applicant is comes from the applicant's authenticated session, *(SPEC-02)*. The institution always comes from the server, never from the body.

`201 Created` + `Location: /api/v1/applications/{id}`. Returns `applications` with `applicationNumber` and `status: "SUBMITTED"`,
plus the generated `documents` slots in the relationships.
Errors: `409 DUPLICATE_APPLICATION` (this applicant or this CET roll already has one in the cycle; the detail doesn't say which) ·
`409 APPLICATIONS_CLOSED` (no open cycle) · `409 CYCLE_NOT_READY` (no required documents set up) ·
`404` a branch or category that isn't offered here · `422 TOO_MANY_PREFERENCES` · `422 VALIDATION_FAILED`.

### 7.3 `GET /api/v1/applications/{id}`: one application with status

`200 OK`. Attributes: `applicationNumber`, `status`, `submittedAt`, `cancellationReason`, the score fields.
`include` supports `documents` (`application-documents`), `preferences` (`cycle-branches`) and `category` now. Branch order is the order of
`relationships.preferredBranches`. `allotment` and `preferenceEvaluations` come with the rounds and give a **400** until then.

```json
{ "type": "preference-evaluations", "id": "…",
  "attributes": { "sequenceNumber": 1, "decisionCode": "NO_SEAT",
    "seatPool": "OPEN", "cutoffPercentile": 97.84,
    "explanation": "The last OPEN seat in CSE went at 97.84." } }
```
- Visible to staff of the same institution and to the owning applicant. Anyone else gets **404**.
- Round outcomes (`allotment`, `preferenceEvaluations`, rank) appear **only from a published execution** (Principal-approved, R13).

### 7.4 `POST /api/v1/applications/{id}/documents/{docId}/verify`

`{docId}` = the application-document **slot**. The review applies to that slot's **current** submission.
```json
{ "data": { "type": "document-reviews", "attributes": {
    "decision": "REJECTED", "rejectionReason": "Validity certificate is not legible; please re-upload." } } }
```
`201 Created` with the `document-reviews` resource, plus `included` holding the slot (`application-documents`) and its new `currentStatus`.
Errors: `422` rejection without a reason · `409 NO_SUBMISSION_TO_REVIEW` · `409 APPLICATION_CANCELLED` · `403 FORBIDDEN_ROLE` (not a Verifier) ·
`404` another institution's application, or a document that isn't on this application.
- Every review is kept; a new decision on the same upload is a new review. The application becomes `VERIFIED` only when every
  required document is verified, otherwise `UNDER_REVIEW` (D-024).
- `application-documents` (here and in §7.3 `include=documents`) carry `rejectionReason` while the document stands rejected.

### 7.5 `POST /api/v1/rounds/{id}/run`

The body is optional: `{ "data": { "type": "round-executions" } }` or empty. The round runs **synchronously**, because
2,000 applicants is well under the 1-minute target.

`201 Created`:
```json
{ "data": { "type": "round-executions", "id": "…",
    "attributes": { "executionNumber": 1, "executionStatus": "COMPLETED",
      "algorithmVersion": "1.0.0", "inputFingerprint": "9f2c…",
      "candidateCount": 1840, "eligibleCount": 612, "allottedCount": 84,
      "startedAt": "…", "completedAt": "…", "publishedAt": null },
    "relationships": { "round": { "data": { "type": "admission-rounds", "id": "…" } } } } }
```
Errors: `409 ROUND_ALREADY_RUNNING` (concurrent run, R14) · `409 ROUND_NOT_READY` · `403 FORBIDDEN_ROLE`.

### 7.6 `GET /api/v1/rounds/{id}/allotments`

`200 OK`, a collection of `allotments` for the round's **published** execution. Administrator and Principal also see the latest
**completed, unpublished** execution, so they can approve it. `meta` contains `{ "executionId": "…", "published": false }`.
Attributes: `offerStatus`, `offeredAt`, `responseDeadlineAt`, `meritRank`. Relationships: `application`, `branch`, `category`.
Paginated. `sort=meritRank` by default. `include=application,branch,category`.

### 7.7 `POST /api/v1/allotments/{id}/accept`

Body optional: `{ "data": { "type": "acceptances", "attributes": { "bettermentOptIn": false } } }`.
`201 Created` with `acceptances`. Errors: `409 ACCEPTANCE_DEADLINE_PASSED` · `409 OFFER_NOT_OPEN` · `404` if not your offer.

### 7.8 `GET /api/v1/seat-matrix?courseId={id}`

"Course" here means a branch in the current cycle (`cycle-branches` id). `200 OK`:
```json
{ "data": [
    { "type": "seat-matrix-entries", "id": "…bucket-uuid…",
      "attributes": { "categoryCode": "OPEN", "vacantAfterCap": 6, "carriedForward": 1,
                      "totalSeats": 7, "filledSeats": 5, "freeSeats": 2 } } ],
  "meta": { "courseId": "…", "roundId": "…" } }
```
Missing `courseId` returns `400` with `source.parameter: "courseId"`. A course in another institution returns `404`.

### 7.9 `POST /api/v1/imports/applications`: background import

**Exception:** the request is `multipart/form-data` (fields: `file`, `idempotencyKey`, `mappingVersion`), because JSON:API
has no file uploads. The response is still JSON:API and follows the spec's async recommendation:

`202 Accepted` + `Content-Location: /api/v1/imports/{batchId}`:
```json
{ "data": { "type": "import-batches", "id": "…", "attributes": { "batchStatus": "QUEUED" },
    "links": { "self": "/api/v1/imports/…" } } }
```
Polling `GET /api/v1/imports/{batchId}` returns `200` with status and row counts while the job runs, then `303 See Other` →
the completed batch. The row report is `GET /api/v1/imports/{batchId}/rows` (paginated `import-rows`, non-PII issue codes only).
Sending the same `idempotencyKey` again returns the existing batch, not a new one (R21).

### 7.10 `GET /api/v1/health`

**Exception:** plain `application/json`, `200 {"status":"UP"}` (or `503 {"status":"DOWN"}`). It is Spring Actuator-compatible,
so Render health checks and the platform check work without needing to understand JSON:API. It exposes no tenant or applicant data.

### 7.11 Applicant account (our own endpoints, not in the fixed contract)

> **Proposal** (design R6, D-022) until the client answers Q20 and Q21: mobile number or email, plus a password.

`POST /api/v1/applicants`: register. Public.
```json
{ "data": { "type": "applicants", "attributes": {
    "institutionCode": "VIE", "fullName": "Asha Testcase",
    "mobileNumber": "9000000001", "email": "asha@example.test", "password": "••••••••" } } }
```
`201 Created` with the `applicants` resource (`fullName` only). Then sign in.
Errors: `409 DUPLICATE_APPLICANT` (mobile or email already registered at this institution; the detail doesn't say which) ·
`422 VALIDATION_FAILED` (10-digit Indian mobile; password of 8 to 72 characters) · `404` unknown institution code.

`POST /api/v1/auth/applicant-login`: sign in. Public. Same request as §7.1; `loginIdentifier` is the mobile number or email.
`201 Created` as in §7.1, with an `applicant` relationship instead of `staffAccount`. The token's only role is `APPLICANT`.
Every failure is the same **401 `INVALID_CREDENTIALS`**.

**Staff endpoints must check the role** (e.g. `hasRole("VERIFIER")`): an applicant's token is also a valid sign-in.

### 7.12 Application form lists (our own endpoints)

For any signed-in user, always for the user's own institution:
- `GET /api/v1/cycle-branches`: active branches of the cycle open for applications, by code (`branchCode`, `branchName`). `data: []` when no cycle is open.
- `GET /api/v1/admission-categories`: active categories (`code`, `name`).

Use their `id`s in `relationships` when submitting (§7.2).

## 8. Exceptions summary

| Endpoint | Deviation | Why |
|---|---|---|
| `GET /health` | Plain JSON `{"status":"UP"}` | Infra/platform checks; Week 1 "returns UP" |
| `POST /imports/applications` | `multipart/form-data` request | File upload is outside JSON:API |
| Document upload (new endpoint) | `multipart/form-data` request | Same |
| All requests | `application/json` accepted as well as `application/vnd.api+json` | Platform compatibility |

Print views (allotment letter, notice-board merit list) are HTML/PDF, not API documents.

## 9. Implementation notes

**Backend (Spring Boot)**
- Package `api.jsonapi`: small records `JsonApiDocument`, `ResourceObject`, `ErrorObject`, `Links`, using `@JsonInclude(NON_NULL)`.
  Hand-written and small, so every teammate can explain it in the walkthrough. No heavy framework.
- `MediaType APPLICATION_JSON_API = MediaType.valueOf("application/vnd.api+json")`. Controllers declare
  `produces = APPLICATION_JSON_API`, `consumes = { APPLICATION_JSON_API, APPLICATION_JSON }`.
- One `@RestControllerAdvice` maps exceptions to JSON:API errors: validation errors → 422 with pointers, `NotFound` → 404, etc.
  **Also** plug the same writer into Spring Security's `AuthenticationEntryPoint` (401) and `AccessDeniedHandler` (403),
  and replace the default `/error` handler, because filter errors don't go through `@ControllerAdvice`.
- One mapper per resource (`ApplicationResourceMapper`, …). Never serialise JPA entities.
- Add a correlation-ID filter that puts the ID in the MDC (for logs) and in `errors[].id`.

**Frontend (React + TS)**
- `src/api/jsonapi.ts`: shared types (`Document<T>`, `Resource<T>`, `ApiError`). It also holds `apiFetch()`, which sets the headers
  and throws a typed error from `errors[]`, and a small `findIncluded(type, id)` helper.

**Tests**
- A contract test per fixed endpoint (MockMvc). It checks the `Content-Type`, the top-level shape, the `type`/`id`, the status
  codes, the error format, and that a second institution gets **404**.

## 10. Known risk

BRD Annexure A.3 says the LogicVeda platform **tests the live system automatically** on the fixed paths. The payloads are our
design, but we don't know exactly what those automated checks send. To reduce the risk:

- Keep every fixed path and HTTP method exactly as listed. Make sure every success and error status code is correct (§5).
- Accept `application/json` as well as `application/vnd.api+json` on requests (§1).
- `/health` returns plain `{"status":"UP"}`, matching the Week 1 task ("health endpoint returns UP").
- If a platform check ever fails on payload shape, fix it with a small adapter at that endpoint, record it in the decision log,
  and leave the conventions as they are.
