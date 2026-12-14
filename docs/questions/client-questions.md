# Questions for Vidyanidhi Institute of Engineering

**To:** Dr. Meenal Deshpande, Admissions In-charge (through the Team Workspace)
**From:** AdmitFlow project team
**List:** No. 1 · due **16 Dec 2026** (BRD §13)
**Reference:** BRD LV/DEL/BRD/2026-161 v1.0

Dear Dr. Deshpande,

Thank you for the requirements document and last year's file. We have read both. Below are our questions in one list, as you
asked. Where we can, we have suggested an answer, so a simple "agreed" is enough. Four questions are already listed as open
points in the BRD (§15). Those have dates, so we have marked them **⏰** and put them first.

---

## A. Open points from the BRD (dated)

**1. ⏰ Are NT-B, NT-C, NT-D and VJ separate seat categories?** *(BRD §15.1, due 19 Dec)*
Last year's file uses NT-B, NT-C, VJ and VJNT. We need to know whether each one has its own seats in the seat matrix, or whether
some share seats.
*Our suggestion:* each is a separate category with its own seats, and "VJNT" in the old file means VJ. Please correct us.

**2. ⏰ Does a Maratha (SEBC) applicant without a validity certificate compete as OPEN?** *(BRD §15.2, due 19 Dec, for the Principal)*
*Our suggestion:* yes. They are considered only for OPEN seats until a validity certificate is verified.

**3. ⏰ How should CET scores recorded as marks out of 600 be treated?** *(BRD §15.3, before the data load)*
Some rows in last year's file show marks out of 600 instead of a percentile, and some are blank.
*Our suggestion:* we don't convert marks to a percentile. Those rows, and the blank ones, are loaded as "needs review" and
listed in the row report, unless you give us an official conversion.

**4. ⏰ Are Management (Mgmt) seats part of this system?** *(BRD §15.4, due 22 Dec, for the Principal)*
*Our suggestion:* no. Mgmt rows in last year's file are recorded in the row report but are not used for institute-level rounds.

## B. Merit and allotment rules

**5. Final tie-break.** If two applicants have the same CET, Mathematics and Physics percentiles **and** the same date of birth,
who ranks higher? The system must never decide this by chance.
*Our suggestion:* lower application number first (earlier application). Or tell us the official rule.

**6. Which categories can use which seats?** Please confirm, for each category (OPEN, OBC, SC, ST, VJ, NT-B, NT-C, NT-D, SEBC,
EWS and any others), which seats it may take. We understand the rule as: every applicant is tried for an OPEN seat first, then
for a seat in their own category only.

**7. Branch preferences.** Can an applicant choose fewer than five branches? Can they change preferences after submitting, before
the round runs?

**8. Other eligibility conditions.** Apart from verified documents, is there any other condition for entering a round? For
example, a minimum CET percentile, Maharashtra domicile, or a limit on gap years? The old file mentions "gap year" in remarks.

**9. TFWS (tuition fee waiver).** Last year's intake sheet says "TFWS 5% extra".
a) Are TFWS seats **in addition to** the normal seats, at 5% of each branch's intake?
b) What family-income limit qualifies, and which document proves it?
c) If this cannot be confirmed by 22 Dec, may we deliver TFWS after Release 1.0? It is a "should have" in the BRD.

## C. Documents

**10. Which marksheets?** The BRD says "marksheets"; the letter format lists only the HSC marksheet. Is it HSC only, or SSC as well?

**11. Domicile certificate.** Is it required from every applicant, including those from outside Maharashtra?

**12. Which categories are "reserved"** and need a caste certificate **and** caste validity? Is SEBC included?

**13. Document file types.** Is it acceptable to allow PDF, JPG and PNG, each up to 2 MB?

## D. Acceptance, fees and next rounds

**14. Accept or pay?** The BRD says an applicant **accepts** within 3 working days, and Accounts records the fee receipt. Is the
seat kept when the applicant accepts online, or only when the fee receipt is recorded by the deadline? Last year's lost seats
were due to non-payment, so this matters.

**15. Working days.** For the "3 working days, 5 pm" deadline:
a) Are Saturdays working days?
b) Which holiday list should we use? Can the office enter holidays themselves?
c) All times are India time (IST). Correct?

**16. Fee details for the allotment letter.** What fee amount appears on the letter? Is it the same for every branch and category?
Can one acceptance have more than one bank receipt, for example a partial payment?

**17. Betterment.** If an applicant who has already accepted a seat is allotted a higher preference in the next round, is their
first seat released automatically for others? *(BRD R17, a "should have")*

**18. Cancellation.** Who may cancel an application (the applicant, the office, or both), and is a reason always required?

## E. Applicants and their accounts

**19. Application form fields.** Please send the full list of fields on the application form, and which ones are mandatory.

**20. Applicant sign-in.** How should applicants (or parents) sign in? *Our suggestion:* mobile number with a one-time code
sent by SMS, or email and password. Is an SMS service available to the institute?

**21. Duplicates.** The BRD says a duplicate mobile number or CET roll number is refused. Is the same email also a duplicate?
Can two siblings share one parent's mobile number?

## F. Last year's file (`VIE_admissions_2026_export.xlsx`)

**22. Category names.** May we treat these as the same: OPEN = Open = GEN = General; OBC = O.B.C = OBC-NCL; SEBC = Maratha?

**23. Branch names.** May we treat these as the same: AI&DS = AIDS; E&TC = ENTC? Are the six branches CSE, IT, AIDS, ENTC, MECH and CIVIL?

**24. AIDS appears twice in the INTAKE sheet.** The second row says "started 2025" with a note "check". Is AIDS intake 60 in total,
or is there a second AIDS batch?

**25. Dates of birth.** Some dates such as 03.03.2008 or 10.12.2008 could be read as day-month or month-day. May we read all
of them as **day-month-year** (the Indian convention)?

**26. Status and fee columns.** The note says some statuses weren't updated after cancellations. Should we trust the STATUS
column, or the FEE column, or neither? What do "Y" and "Partial" in FEE mean?

**27. Columns not described in the BRD.** The file also has GENDER, TFWS and ALLOTTED columns. Should we load them?

**28. Mathematics and Physics percentiles** are not in last year's file, so tied applicants can't be ranked by the full tie-break.
Is that acceptable for test data, or can you supply those columns?

**29. Admission routes.** Last year's rows include CAP, Institute, IL and Against CAP. Do "Institute" and "IL" mean the same thing?
Should CAP rows be loaded only as history?

## G. Testing and walkthrough

**30. The 200-applicant test (acceptance criterion 2).** When can we receive the 200 applicants, the seat matrix and your
hand-checked answer? Mid-December would let us test before 31 December.

**31. Post-CAP vacant seats.** Could you share a sample vacant-seat table (by branch and category), like the one the office
types in each August, so our seat entry screen matches your real format?

**32. Office stamp.** Should the allotment letter carry a printed stamp image, or a blank space for a physical stamp?

**33. Public merit list.** Should the notice-board list show every applicant in the round, or only those allotted a seat?

---

We will add your answers to our decision log and treat them as part of the requirements, as the BRD says. Thank you for your time.

Kind regards,
AdmitFlow project team
