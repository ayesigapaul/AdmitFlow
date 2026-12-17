# AdmitFlow design document

**Admissions and seat allotment system, Vidyanidhi Institute of Engineering, Nagpur, Release 1.0**

| | |
|---|---|
| **For** | Dr. Meenal Deshpande, Admissions In-charge (approval) |
| **From** | AdmitFlow project team, LogicVeda Java Full Stack internship |
| **Version** | 1.3, revised after your third review of 17 Dec, submitted for approval |
| **Date** | 17 December 2026 (due 19 December, BRD §13) |
| **Based on** | BRD LV/DEL/BRD/2026-161 v1.0, our question list No. 1 (sent 16 Dec) and your review of 17 Dec |

You asked for four things: **the data model** (§2), **how we will load your file** (§4), **measurable targets for BRD
section 10** (§5) and **the risks** (§6). Sections 1 and 3 give the short context needed to read them. Where your answer to our
16 Dec questions is still pending, we say so and show what the system does until you decide. Nothing in this document
decides a business rule on your behalf. Every answer and every assumption is recorded in our decision log (D-005 to D-017).

### Open assumptions

| # | Assumption | Status | Depends on it | Log |
|---|---|---|---|---|
| **A-1** | **Allotment order:** for each preference, the round tries an **OPEN seat first, then a seat in the applicant's own category**, as written in the signed BRD (§11 Rule 2, R10). | **Open.** A category-first order was requested on 17 Dec. It is not yet decided, and no date is set. Kept as in the signed BRD on your instruction. | Only the parts marked in §3.6. Switching is one setting. | D-011, D-013, D-016, D-017 |

Other suggestions of ours are marked *Proposal* where they appear.

### Changes in version 1.3 (your review of 17 Dec, 12:32 pm)

| Your point | What the design now says | Where | Log |
|---|---|---|---|
| 1. State the order is OPEN first, then own category, for each preference, as in the signed BRD, and list it as an open assumption | Stated in §3.2 and listed above as **open assumption A-1**. | Open assumptions, §3.2 | D-016 |
| 2. State that "received" for SEBC validity means verified by the office | Stated in §3.4: *"Received" means verified by the office.* An uploaded but unchecked, or rejected, validity certificate does not count. | §3.4 | D-014 |
| 3. Mark where the design depends on the allotment order | New §3.6 lists every part of the design and whether it depends on the order. Only the pool-order setting itself does, plus the results that follow from it: who gets which seat, the worked example, and the expected answers in the tests (including your 200-applicant check). The data model, merit order, category rules, file load, targets, approval and deadlines do not. Switching to category first changes **one setting**. Each place is also marked *Depends on the allotment order* in the text. | §3.6 | D-017 |

<details>
<summary>Changes in version 1.2 (your review of 17 Dec, 12:27 pm)</summary>


| Your point | What the design now says | Where | Log |
|---|---|---|---|
| 1. Confirm the allotment order is the one in the signed BRD; show one worked example | **OPEN first, then the applicant's own category** (BRD Rule 2, R10), shown step by step with one worked example. Your earlier note (category first) is not yet settled; until it is, the design assumes the signed BRD order, as you instructed. | §3.2 | D-013 |
| 2. "Received" for SEBC validity means verified by the office | Stated: an SEBC applicant competes for OPEN seats only until the office has **verified** the validity certificate. | §3.4 | D-014 |
| 3. Mgmt rows listed as "not in this system" and not allotted | Stated: Mgmt rows appear in the row report as **"Not in this system"**. They are never loaded as applications, so they are never ranked or allotted. | §1, §4.1, §4.2 | D-015 |
| Accepted by you | Final tie-break (lower application number), NT-B/NT-C/NT-D/VJ as separate categories, marks out of 600 handling | §3.1, §3.4, §4.2 | D-012 |

</details>

<details>
<summary>Changes in version 1.1 (your first review of 17 Dec)</summary>


| Your point | What the design now says | Where | Log |
|---|---|---|---|
| 1. Allotment order: category before OPEN; show how a seat is given within a category | Within-category allotment is now shown step by step with an example. **The order needs your confirmation:** your note asks for category first, but BRD Rule 2 and R10 say OPEN first. The example in §3.2 shows how the two orders give different results. | §3.2, §3.3 | D-011 |
| 2. Name the final tie-break | After CET, Mathematics, Physics and date of birth: **lower application number**. Every applicant then has a different rank. *(Our proposal: please confirm.)* | §3.1 | D-009 |
| 3. SEBC without validity competes as OPEN | Confirmed in the design: such an applicant is considered for **OPEN seats only** until the validity certificate is **verified**. | §3.4 | D-006 |
| 4. NT-B, NT-C, NT-D and VJ separate | Confirmed: four separate categories, each with its own seats. | §2.1, §3.4 | D-005 |
| 5. Marks out of 600 are HSC marks | Confirmed: such rows are listed as **incomplete, cannot be ranked**. They are set aside, never converted or guessed. | §4.2 | D-007 |
| 6. Mgmt seats not in this system | Confirmed: there are no Mgmt seats in the system. Mgmt rows in last year's file are counted in the row report as *rejected: management seat*. | §1, §4.2 | D-008 |

</details>

---

## Summary

- **One record per thing, nothing ever deleted.** Applicants, applications, documents, rounds and seat offers are kept with
  their full history. A cancellation is a status change with a reason (Rule 6).
- **Every round result is explained and can be repeated.** For each applicant and each preference, the system stores why it
  was or was not allotted (for example *"The last OPEN seat in CSE went at 97.84"*). Running the same round on the same data
  gives exactly the same result, and the system can prove it.
- **Results stay hidden until the Principal approves them.**
- **Last year's file is loaded as test data only.** Every one of the 1,866 rows gets one outcome in a row report. Unclear values
  are set aside for your review, never guessed. Loading the file twice changes nothing.
- **Section 10 becomes nine measurable targets.** For example, a 2,000-applicant round finishes in under 60 seconds, and 600
  status checks in 10 minutes are answered with no errors. Each target has an automated test or a recorded demonstration.
- **Ties always resolve the same way.** After CET, Mathematics, Physics and age, the lower application number ranks higher
  (accepted 17 Dec).
- **Allotment order:** OPEN first, then the applicant's own category, as in the signed BRD. This is **open assumption A-1**
  until the category-first request is decided. Switching is a single setting, and §3.6 shows exactly what it touches. The
  other big risk is the hosting plan (backups and document storage). Neither stops the first slice.

---

## 1. What we are building

| Who | Uses the system to |
|---|---|
| Applicants (about 2,000, mostly on phones) | Register, apply with up to 5 branches in order, upload documents, see status, rank and reasons, accept a seat |
| Verifiers (4 office clerks) | Verify or reject each document with a reason |
| Administrator (Admissions In-charge) | Set up branches, intake and the post-CAP vacant seats, run rounds |
| Principal | Approve a round result before anyone sees it |
| Accounts | Record the bank fee receipt number |

**Not in Release 1.0** (BRD §5.2): CAP rounds (the office types in the vacant seats), online payment, hostel, exams and
attendance. **Management (Mgmt) seats are not in this system** (your answer of 17 Dec): there are no Mgmt seats, rounds or
routes, and Mgmt applicants are never allotted. Should-haves (TFWS, R11, and betterment, R17) are built only if their rules are confirmed in time.

**Until you approve this document** we build only the first slice due 22 Dec: staff login, one branch, one submitted
application and one verified document.

---

## 2. Data model

The diagram shows the main records and how they connect. The full design has 30 tables. The ones not shown are supporting
records such as staff roles, document types and audit entries.

```mermaid
erDiagram
    INSTITUTION ||--o{ ADMISSION_CYCLE : runs
    INSTITUTION ||--o{ BRANCH : offers
    INSTITUTION ||--o{ STAFF_ACCOUNT : employs
    ADMISSION_CYCLE ||--o{ CYCLE_BRANCH : "intake per branch"
    ADMISSION_CYCLE ||--o{ APPLICATION : receives
    APPLICANT ||--o{ APPLICATION : submits
    APPLICATION ||--|{ BRANCH_PREFERENCE : "1 to 5, in order"
    APPLICATION ||--o{ APPLICATION_DOCUMENT : "needs (by category)"
    APPLICATION_DOCUMENT ||--o{ DOCUMENT_SUBMISSION : "each upload kept"
    DOCUMENT_SUBMISSION ||--o{ DOCUMENT_REVIEW : "verified / rejected + reason"
    ADMISSION_CYCLE ||--o{ ADMISSION_ROUND : has
    ADMISSION_ROUND ||--o{ ROUND_SEAT_BUCKET : "seats per branch and category"
    ADMISSION_ROUND ||--o{ ROUND_EXECUTION : "each run kept"
    ROUND_EXECUTION ||--o{ ROUND_CANDIDATE : "merit rank snapshot"
    ROUND_CANDIDATE ||--o{ PREFERENCE_EVALUATION : "reason per preference"
    ROUND_EXECUTION ||--o{ ALLOTMENT : "at most one per applicant"
    ROUND_EXECUTION ||--o{ ROUND_APPROVAL : "Principal approves"
    ROUND_EXECUTION ||--o{ ROUND_CUTOFF : publishes
    ALLOTMENT ||--o| ACCEPTANCE : "accepted by deadline"
    ACCEPTANCE ||--o{ FEE_RECEIPT : "bank receipt no."
    ALLOTMENT ||--o| SEAT_CARRY_FORWARD : "unaccepted seat, once"
```

### 2.1 The records in plain words

| Area | Records | What they hold |
|---|---|---|
| **Institution and set-up** | institution, admission cycle (e.g. 2027), branch, intake per branch, category, document types and rules | Your branches and intake for a year, and the **allotment order setting** for that year (§3.6). The categories, with NT-B, NT-C, NT-D and VJ as four separate categories, each with its own seats. Which documents each category needs (Rule 4). Every record belongs to one institution. |
| **Applicant and application** | applicant, application, branch preference | The applicant is the person (name, date of birth, mobile, email). The application is their entry for one year: category, CET roll number, CET, Mathematics and Physics percentiles, and up to five branch choices in order. |
| **Documents** | required document, each upload, each review | Every upload is kept as a new version. A verifier's decision is never overwritten. A re-upload goes back to "pending" until it is checked again. |
| **Rounds and seats** | round, seat bucket, carried-forward seat | The seats for each round by branch and category: the vacant-after-CAP count the office types in (R2), plus seats carried forward from the previous round. |
| **Round results** | run of a round, merit snapshot, reason per preference, allotment, cut-off, Principal approval | Each time a round is run, the result is a new record. The Principal approves one exact result. Only that result is shown to applicants. |
| **Acceptance** | acceptance, fee receipt | The applicant's acceptance and the deadline that applied to them. The receipt number Accounts records. |
| **Loading and history** | import batch, import row, audit entry | One record per file load and one per row of your file, with its outcome. An audit entry for every important action (who and when, no personal data). |

### 2.2 Rules the data model enforces

These are enforced by the database itself, so a bug or a hand-made change cannot break them:

| Rule | How | BRD |
|---|---|---|
| Another institution's records are invisible ("not found") | Every record carries its institution. Links between records must stay inside one institution. A second database safety layer filters by institution. | R3, A.2, AC-1 |
| One application per applicant per year; duplicate mobile or CET roll refused | Unique checks per institution and year (scope to confirm, Q21) | R8 |
| At most 5 preferences, no branch twice | Preference rank 1–5, unique per application | R4 |
| Only fully verified applications enter a round | Checked again at the moment the round runs, not only at submission | R7, AC-4 |
| At most one seat per applicant per round; a seat bucket is never over-filled | Unique allotment per applicant per run; seat counts locked during the run | R10 |
| Two people pressing "run" together get one result | The round is locked while it runs; a second run is refused with a clear message | R14 |
| Results hidden until approved | Applicants only ever see a run with a Principal approval | R13 |
| An unaccepted seat moves forward exactly once | One carry-forward per expired offer | R16, AC-5 |
| Nothing is deleted | No delete actions; cancellations are a status with a reason | Rule 6 |
| Scores are exact | Percentiles stored as exact decimals (e.g. 97.840), never rounded floating point; 0–100 only | R9 |

---

## 3. How a round works

Before a round, the administrator enters the vacant seats per branch and category. When the round is run, the system takes
every application that is **fully verified at that moment** (R7) and works in four steps: rank (§3.1), allot (§3.2, §3.3),
explain and approve (§3.5).

### 3.1 Merit order and the final tie-break

Applicants are ranked by these values, in this order. A later value is used only when all earlier ones are equal.

| Step | Value | Higher rank goes to | Source |
|---|---|---|---|
| 1 | CET percentile | the higher percentile | Rule 1 |
| 2 | Mathematics percentile | the higher percentile | Rule 3 |
| 3 | Physics percentile | the higher percentile | Rule 3 |
| 4 | Date of birth | the older applicant (earlier date) | Rule 3 |
| 5 | **Application number** | **the lower number** | Accepted by you, 17 Dec (D-012) |

**Why application number.** The system gives each application its number when it is submitted. Numbers count upwards, are
never reused, and are never shared by two applications. Step 5 therefore always separates two applicants, and the same data
always gives the same order. It also means that, if everything else is equal, the applicant who submitted first ranks
higher, which is a simple and visible rule to explain. The system **never** uses chance or the order rows happen to be
stored in.

*Example:* last year 12 applicants had 99.99. Among them, the higher Mathematics percentile ranks first, then Physics, then
the older applicant, and only if all of those are equal, the lower application number.

### 3.2 The order of seat pools: OPEN first, as in the signed BRD

For each preference, an applicant is considered **first for an OPEN seat**. Only if no OPEN seat is free in that branch are
they considered **for a seat in their own category**. Only then does the round move on to their next preference
(BRD §11 Rule 2, R10).

> **Open assumption A-1. Depends on the allotment order.** A category-first order was requested on 17 Dec and is not yet
> decided. As you instructed, the design keeps the order written in the signed BRD. The order is a single setting (§3.6).
> If the decision changes it, we change that setting and reissue the worked example below. Nothing else in the design changes.

**Worked example** *(the results depend on the allotment order)*. CSE has 1 OPEN seat and 1 OBC seat; IT has 1 OPEN seat. Four fully verified applicants, all with
preferences CSE then IT, already in merit order (§3.1):

| Merit rank | Applicant | Category | CET percentile |
|---|---|---|---|
| 1 | A | OBC | 99.10 |
| 2 | B | OPEN | 98.40 |
| 3 | C | OBC | 97.20 |
| 4 | D | OPEN | 95.00 |

The round takes them one at a time:

1. **A (OBC, 99.10).** CSE: an OPEN seat is free → **allotted CSE, OPEN seat**. A takes an OPEN seat on merit, so the CSE OBC
   seat stays free for the next OBC applicant.
2. **B (OPEN, 98.40).** CSE: the OPEN seat is taken. B's own category is OPEN, so there is no other CSE seat to try. IT: an OPEN
   seat is free → **allotted IT, OPEN seat**.
3. **C (OBC, 97.20).** CSE: the OPEN seat is taken. CSE: the OBC seat is free → **allotted CSE, OBC seat**.
4. **D (OPEN, 95.00).** CSE: the OPEN seat is taken. IT: the OPEN seat is taken → **not allotted**.

What each applicant sees for each preference:

| Applicant | CSE | IT |
|---|---|---|
| A | Allotted: CSE, OPEN seat | Not considered: a higher preference was allotted |
| B | Not allotted: the last OPEN seat in CSE went at 99.10 | Allotted: IT, OPEN seat |
| C | Allotted: CSE, OBC seat (the last OPEN seat in CSE went at 99.10) | Not considered: a higher preference was allotted |
| D | Not allotted: the last OPEN seat in CSE went at 99.10 | Not allotted: the last OPEN seat in IT went at 98.40 |

Published cut-offs (R19): CSE OPEN 99.10, CSE OBC 97.20, IT OPEN 98.40.

### 3.3 How a seat is given within a category

The round does not fill one category at a time. It goes through applicants **one at a time, in merit order** (§3.1). For each
applicant it tries their preferences in order. For each preference it tries the seat pools in the agreed order (§3.2). It
gives the **first free seat it finds**, and the applicant is then finished for this round.

So a seat in a category, for example the OBC seat in CSE, goes to the **highest-ranked applicant of that category who wants
CSE and has not already got a higher preference**. Nobody lower in merit can take that seat ahead of someone higher who
wants it. In the worked example, C gets the CSE OBC seat because A, the only OBC applicant ranked above C, had already been
given a seat (an OPEN one).

Each applicant gets **at most one seat** per round, and a pool never gives out more seats than it has.

### 3.4 Category rules confirmed on 17 Dec

- **NT-B, NT-C, NT-D and VJ** are four separate categories, each with its own seats (D-005).
- **SEBC without a validity certificate** competes as **OPEN only** until the validity certificate is verified (D-006). Such an
  applicant enters the round on the documents every applicant needs (marksheets, CET score card, domicile). The missing
  validity certificate doesn't keep them out of the round. Once the validity certificate is verified, they are considered
  for SEBC seats too, in the order of §3.2. **"Received" means verified by the office** (confirmed by you, 17 Dec, D-014): an
  uploaded but unchecked, or rejected, validity certificate does not count.
- **Mgmt seats** are not in the system, and Mgmt applicants are never allotted (D-008, D-015).

### 3.5 Reasons, approval and deadlines

1. For **every** preference the system records the reason. *(The pools a reason mentions follow the allotment order, §3.6.)* Examples: *"Allotted: CSE, OPEN"*, *"Not allotted: the last OPEN
   seat in CSE went at 97.84 and the last OBC seat at 95.10"*, *"Not considered: a higher preference was allotted"*.
2. The run stores a fingerprint of its exact inputs. A re-run on the same inputs must give the same result. If it doesn't, the
   system reports it.
3. The Principal reviews and approves. Only then do applicants see their result, and the cut-offs by branch and category are
   published (R19).
4. The deadline (3 working days, 5 pm, Rule 5) is worked out once and saved on each offer. Seats not accepted by then are
   carried to the next round.

### 3.6 What depends on the allotment order

The order of seat pools is **one setting**, `seat_pool_order`, stored once for each admission year:

- `OPEN_FIRST`: OPEN seat, then own category. This is the signed BRD order and the **current setting** (open assumption A-1).
- `CATEGORY_FIRST`: own-category seat, then OPEN.

Switching changes that one value. Every round result records the setting it ran with, as part of its input fingerprint
(§3.5), so any result can still be explained and re-run exactly as it was. Only the project team changes the setting, on
your written instruction, recorded in the decision log. It is locked once a round of that year has been approved.

| Part of the design | Depends on the order? | If you choose category first |
|---|---|---|
| Data model (§2): seats per branch and category, applications, documents | No | No change. The same seat records serve both orders. |
| Merit order and final tie-break (§3.1) | No | No change |
| **Which pool is tried first, for each preference (§3.2)** | **Yes: this is the setting** | The own-category seat is tried before the OPEN seat |
| One applicant at a time, one seat each, never over-filled (§3.3) | No | No change |
| Category rules: NT-B/NT-C/NT-D/VJ, SEBC, Mgmt (§3.4) | No | No change. OPEN-category applicants, and SEBC applicants without verified validity, can only take OPEN seats under either order. |
| **Reasons shown to applicants (§3.5)** | **The pools named follow the order** | Same kind of reasons. Each lists the pools in the order they were tried. |
| Cut-offs, Principal approval, deadlines, carried-forward seats (§3.5) | No | No change in how they work. The seats and cut-offs are whatever the round produces. |
| **Worked example (§3.2)** | **Yes, its results** | Reissued with category-first results: B and C swap branches (as shown in v1.1). |
| Loading last year's file (§4) | No | No change. The load does not run rounds. |
| Measurable targets (§5) | No | No change |
| **Automated tests for Rule 2** | **Yes, the expected results** | Tests run under both settings from the start. The chosen one becomes the acceptance check. |
| **Your 200-applicant check (AC-2)** | **Yes, the expected answer** | Your hand-checked answer must use the order you decide. |

---

## 4. Loading last year's file (`VIE_admissions_2026_export.xlsx`)

### 4.1 How it runs

1. The administrator uploads the file in the system. The load runs in the background (fixed address
   `POST /api/v1/imports/applications`), and a progress page shows when it is done.
2. The data goes into a **separate "2026 test data" year** that is marked as test data. It can never be used in a real round.
3. The system reads the **INTAKE** sheet for branch intake and the **APPLICATIONS** sheet row by row.
4. **Every row gets exactly one outcome:**

   | Outcome | Meaning |
   |---|---|
   | **Loaded** | All values are clear. The application is created. |
   | **Duplicate, skipped** | An exact repeat of a row already loaded (the same APP_NO and the same values). |
   | **Not in this system** | A Management (Mgmt) row. Listed in the report and counted in the total, but never loaded as an application, so never ranked or allotted. |
   | **Rejected** | The row cannot be used at all, for example a missing APP_NO. |
   | **Set aside for review** | One or more values are unclear or missing (see 4.2). Nothing is guessed. The row and its reason are listed for you. Rows with no usable CET percentile are listed as **incomplete: cannot be ranked**. |

5. The **row report** shows the totals for each outcome and the reason for each row set aside. It identifies rows only by
   application number and row number, never by name, phone or date of birth. **The totals must add up to 1,866.** If they
   don't, the load fails.
6. **Loading the same file again** is recognised by the file's fingerprint. It creates nothing new and produces the identical
   report (R21, AC-7).
7. Your file is never stored in our code repository and never used as test data. Our automated tests use an invented file
   with the same columns.

### 4.2 Column by column

What we do with each problem listed in BRD §8, and which of our 16 Dec questions (Q) confirms it:

| Column | Problem seen | What the load does | Q |
|---|---|---|---|
| APP_NO | Some rows repeat exactly | Exact repeat → *duplicate, skipped*. Same APP_NO with different values → both *set aside*. | – |
| DOB | Five formats | Read as day-month-year (Indian convention) once you confirm. A date that still can't be read is *set aside*. | 25 |
| CATEGORY | OPEN/Open/GEN/General, OBC/O.B.C/OBC-NCL, NT-B/NT-C/VJ/VJNT, SEBC/Maratha | NT-B, NT-C, NT-D and VJ load as four separate categories (confirmed). Other names (e.g. GEN → OPEN, VJNT → VJ, Maratha → SEBC) are mapped only after you approve the list. Until then, any unapproved name is *set aside*. | 22 |
| CET_PERCENTILE | Some with %, some marks out of 600, some blank | "%" removed. **Marks out of 600 are HSC marks, not CET** (confirmed): those rows, and blanks, are *set aside* as **incomplete: cannot be ranked**. Never converted or guessed. | D-007 |
| ADMISSION_TYPE | CAP, Institute, IL, Against CAP, Mgmt | **Mgmt rows are listed as *"Not in this system"*** and never loaded or allotted (confirmed). They still count in the 1,866 total. Other values are kept as in the file. Grouping (e.g. IL = Institute) only as you decide. | D-015, 29 |
| BRANCH_PREF | Separated by `,` `/` `>`, AI&DS and E&TC | Split on any of the three, order kept. AI&DS → AIDS and E&TC → ENTC once confirmed. | 23, 24 |
| STATUS | Not updated after cancellations | Original value kept. Not trusted for any decision. A status that conflicts with FEE is listed in the report. | 26 |
| FEE | Paid, Partial, Y, a number, blank | Original value kept. Never turned into a fee receipt unless Accounts agrees. | 26 |
| MOBILE | With/without +91 and spaces | Stored as 10 digits after removing +91 and spaces. Used for the duplicate check. | 21 |
| REMARK | Validity pending, domicile pending, gap year | Kept as a note. **Never** used to mark a document verified or pending. | – |
| GENDER, TFWS, ALLOTTED | Not described in the BRD | Not loaded until you tell us what they mean. | 27 |
| (Maths, Physics) | Not in the file | Left empty, never invented. In the test merit list, applicants tied on CET are marked *"Mathematics and Physics not in file"* so the missing steps are visible. | 28 |

**What we need from you before 26 Dec:** answers to Q21–Q29. With those, the load can run on 26 Dec as planned. Without them,
the load still runs, but more rows are *set aside*.

---

## 5. Measurable targets for BRD section 10

Each expectation in section 10 is turned into a target we can measure, a way to measure it, and the evidence you will receive.
Automated tests run on every change to the code. Demonstrations are recorded for the release.

| # | BRD §10 says | Our target | How we measure it | Evidence, by when |
|---|---|---|---|---|
| T1 | Up to 600 applicants check status in the hour after a result | **600 status checks within 10 minutes** (the rush comes right after publication, so we test 6× the stated rate). **95% answered in under 2 seconds**, **0 errors**. | A scripted load test against the test server, using invented applicants. The status page reads saved results and never recalculates. | Load-test report, before UAT (5 Jan) |
| T2 | Applicants use phones | Every applicant screen is usable on a **360-pixel-wide phone screen** with no sideways scrolling | Checked on each applicant screen in a phone-sized browser | Screenshots, at UAT |
| T3 | Uploads up to 2 MB per document | A file **over 2 MB is refused** with a clear message, both in the browser and on the server (so it can't be bypassed) | Automated test with a 2 MB file (accepted) and a slightly larger file (refused) | Test report on every change |
| T4 | PDF or photo | **Only PDF, JPG and PNG** accepted (Q13), checked from the file's actual content, not just its name | Automated test: a renamed non-PDF file is refused | Test report on every change |
| T5 | A round for 2,000 applicants in under a minute | **Under 60 seconds** for 2,000 applicants with 5 preferences each across 6 branches, including saving every reason. Our internal aim is under 10 seconds. | Automated test with 2,000 invented applicants. It fails if the round takes 60 s or more. The time is also measured on the test server. | Test report on every change; test-server timing at UAT |
| T6 | Passwords not stored in readable form | Passwords stored **only as a one-way BCrypt hash**. No password in logs, screens or exports. | Automated test checks the stored value is a hash and that the password never appears in the log | Test report on every change |
| T7 | Access rules enforced on the server | **Every** server address checks the user's role and institution itself. Hiding a button is never the only protection. | Automated tests: each role is refused the others' actions; a user from a second institution gets "not found" on every record, including downloads (AC-1) | Test report on every change |
| T8 | A restore from backup, demonstrated once | Daily backup, plus one taken just before each round is run. **Restore in under 30 minutes**, losing at most one day. The restored data must match: same row counts and same round result fingerprint. | Restore into a separate database, then compare | Recorded restore with timings, before UAT (5 Jan); part of the release evidence |
| T9 | Personal data never in logs (BRD A.4, added here because it is measurable) | **Zero** names, dates of birth, phones, marks or categories in logs, audit entries or import reports | Automated scan of the test-run logs for the invented test people's details | Test report on every change |

T1 and T8 depend on the hosting plan (risk R5 below). We will confirm the exact test-server set-up before measuring them.

---

## 6. Risks

Likelihood and impact: H = high, M = medium, L = low.

| # | Risk | L | I | What we do about it |
|---|---|---|---|---|
| R1 | **Allotment order undecided, with no date, so design approval waits.** Until approval the build cannot go past the first slice (BRD §13), which puts the 31 Dec milestone at risk. Q6 (which seats each category may take) is also open. | H | H | The order is open assumption A-1, kept as in the signed BRD. It is **one setting** (§3.6), so deciding it later does not change the rest of the design. We ask whether the design can be approved with A-1 left open (§8). We raise it in every Friday status note until it is decided. |
| R2 | ~~Final tie-break not confirmed~~ **Closed:** lower application number, accepted 17 Dec (D-012). | – | – | – |
| R3 | **The 200-applicant hand-checked answer (AC-2) arrives late** (Q30). We can't prove the round matches your method before release. | M | H | We build our own invented test cases for each rule now. We ask for the 200 cases by 22 Dec so there is time to fix differences before 31 Dec. |
| R4 | **Last year's file is messier than described**, so many rows are set aside and the test merit list is thin. | H | M | Setting rows aside is safe and visible. The row report shows exactly which decision (Q22–Q29) would bring each group of rows in. HSC-marks rows stay incomplete by your decision (D-007). |
| R5 | **Hosting limits.** The free Render database has no backups and expires after a time limit. Free web services have no permanent disk for uploaded documents, and they sleep when idle, which slows the first status checks. | H | H | Raised with LogicVeda (hosting, storage). Meanwhile: our own scheduled backups, documents kept in separate private storage (not on the web server), and a paid or always-on plan for UAT and release if LogicVeda agrees. Affects T1 and T8. |
| R6 | **Applicant sign-in method undecided** (Q20). An SMS one-time code needs an SMS service the institute may not have. | M | M | *Proposal:* mobile number or email with a password for Release 1.0, plus password reset by email. SMS can come later. |
| R7 | **Deadline calendar unknown** (Q15: Saturdays, holidays). A wrong deadline would wrongly release a seat. | M | H | The office enters the holiday list. Each offer stores the deadline it was given, so a later calendar change never moves an existing deadline. Deadlines are not set until you confirm the calendar. |
| R8 | **Accept vs pay unclear** (Q14). Last year about 10 seats were lost to non-payment. | M | M | Acceptance and fee receipt are recorded separately, so either rule can apply. The default waits for your answer. |
| R9 | **Personal data exposure** through logs, the public code repository, screenshots or the demo video. | L | H | Your file is never in the repository (an automatic check blocks it). Logs carry no personal data (T9). Demos and tests use invented people only. |
| R10 | **Short timeline over the holidays**, and the one change request in the week of 21 Dec. | M | M | We build in thin, complete slices (first slice 22 Dec, all main flows 31 Dec), so something working is always on the test server. We answer a change request within 2 working days with its impact, effort and risk. |
| R11 | **Should-haves (TFWS, betterment) have no confirmed rules** (Q9, Q17). | H | L | Not started until their rules are confirmed. If they come after 22 Dec, we propose moving them to after Release 1.0. |

---

## 7. Decisions we need from you

All are in our question list of 16 Dec. In order of urgency:

| By | Questions | Unblocks |
|---|---|---|
| **When decided (no date yet)** | **Allotment order, A-1** (§3.2, §3.6): OPEN first or category first | The setting in §3.6, and your AC-2 answer |
| **19 Dec** | Q6 category seat rights | Round rules |
| **22 Dec** | Q14 accept vs pay, Q15 working days, Q20 applicant sign-in, Q30 the 200-applicant test set | Rounds, deadlines, applicant login, AC-2 |
| **Before the load (26 Dec)** | Q21–Q29 file questions | Last year's data load |
| When convenient | Q7–Q13, Q16–Q19, Q31–Q33 | Forms, letters, merit-list print |

Each answer goes into our decision log and is treated as part of the requirements (BRD §13).

---

## 8. Approval

We ask you to approve this design, including the targets in §5 and the proposals marked *Proposal*. As §3.6 shows, the
allotment order (A-1) is a single setting that does not change the rest of the design. If it suits you, the design could be
approved with A-1 left open and decided later. Approval lets the build go past the
first slice. Changes after approval are recorded in the decision log with the reason.

| | For Vidyanidhi Institute of Engineering | For the project team |
|---|---|---|
| Name | Dr. Meenal Deshpande | |
| Decision | *"The design now meets what I asked for. You may proceed with the first slice."* A-1 stays open until decided in writing (D-018) | |
| Date | 17 Dec 2026, 12:36 pm (Team Workspace) | |

---

<details>
<summary><b>Appendix: technical notes for reviewers</b></summary>

- **Stack (BRD A.1):** Java 21, Spring Boot 3.5, PostgreSQL 17 with Flyway migrations (schema `admitflow`), React 18 +
  TypeScript, JUnit 5 + Testcontainers, Docker, GitHub Actions, Render.
- **API:** the ten fixed addresses of BRD A.3, unchanged. Payloads follow JSON:API v1.1. See
  [api-conventions.md](api-conventions.md).
- **Tenancy:** `institution_id NOT NULL` on every tenant table, composite foreign keys `(institution_id, id)`, and PostgreSQL
  row-level security via `SET LOCAL app.institution_id`. The runtime role neither owns tables nor has `BYPASSRLS`. The
  tenant always comes from the signed-in user. A cross-tenant request gets 404.
- **Round run:** `SELECT … FOR UPDATE` on the round row, plus a partial unique index allowing one active execution per round.
  Canonical input snapshot → SHA-256 `input_fingerprint` + `algorithm_version`. The whole result commits or rolls back as one
  unit. The allotment algorithm is plain Java with no framework code, so its unit tests are fast and deterministic.
- **Append-only:** `document_submission`, `document_review`, `round_execution`, `round_approval`, `audit_event`. All admissions
  foreign keys are `ON DELETE RESTRICT`, and there are no hard-delete endpoints.
- **Types:** UUID keys, `numeric(6,3)` percentiles with a 0–100 CHECK, `date` DOB, `timestamptz` (UTC) events, statuses as
  `varchar` + CHECK.
- **Migrations:** V1 tenant core → V2 configuration/cycles → V3 applicant/documents → V4 rounds/allotments →
  V5 acceptance/import/audit → V6 indexes/RLS. Applied migrations are never edited.
- **Allotment order:** `admission_cycle.seat_pool_order varchar` with CHECK in (`OPEN_FIRST`, `CATEGORY_FIRST`), default
  `OPEN_FIRST`. It is included in the round's `input_fingerprint`, and the engine takes it as a plain parameter.
- **Import:** outcomes are IMPORTED, SKIPPED_DUPLICATE, REJECTED and QUARANTINED. "Not in this system" (Mgmt) is REJECTED with reason
  `NOT_IN_SYSTEM`, and "incomplete" (HSC marks, blank CET) is QUARANTINED. Idempotency key = file SHA-256 + mapping version. `import_row` is unique on (batch, sheet, row), and outcomes are
  reconciled to 1,866 or the batch fails. CI uses a synthetic workbook only.
- **Full detail:** the team's SRS v1.0, Logical Data Model v1.0 and Database Design v1.0, available to the project team.

</details>
