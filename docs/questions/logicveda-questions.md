# Questions for LogicVeda (programme and platform)

**To:** LogicVeda: Veda / project mentor
**From:** AdmitFlow project team
**About:** Platform, hosting and submission matters that aren't for the client. Business questions go to Dr. Deshpande
separately (see `client-questions.md`).

---

## Hosting and infrastructure

**1. Render account.** Does LogicVeda provide a Render workspace or credits, or should we use Render's free tier on our own accounts?
Two things on the free tier would block BRD requirements:
- Its PostgreSQL databases expire after a limited period and include no backups. The BRD requires a demonstrated restore.
- Its web services have no persistent disk for uploaded documents.

**2. File storage.** Applicants upload documents (up to 2 MB each). Is there a storage service we should use (for example an
S3-compatible bucket), or should we choose one ourselves?

**3. SMS and email.** If the client wants applicants to sign in with a one-time code, or wants status notifications, does
LogicVeda provide an SMS or email service? Or should we keep to email and password for Release 1.0?

**4. Starter kit: Redis and RabbitMQ.** The starter kit lists Redis and RabbitMQ, but the BRD's fixed stack (Annexure A.1) does
not. Are they expected, or optional? We plan to add them only if a feature needs them.

## Platform checks and the test server

**5. Automated platform tests (BRD Annexure A.3).** Where do we register our live address for these tests, and from which date
do they run? Do they run against the "test server" from 22 Dec, or only the release on 12 Jan?

**6. Test logins.** Release deliverables include "a test login for each role". Where do we submit these credentials securely?
Not in the public repository, we assume.

## Repository and confidentiality

**7. Public repository and confidential documents.** The platform asks for a **public** GitHub repository. The BRD is marked
"Confidential, project team only". We have kept the BRD, the client's Excel file and our design PDFs **out** of the repository.
Is that right? May our own design documents be committed in Markdown?

**8. Individual contribution.** Each member must commit from their own account and present their own part. Is contribution
assessed from the repository (commits and PRs), or from the presentation only?

## Submission and assessment

**9. Security-scan results.** Is a specific tool expected for the "test and security-scan results" deliverable, such as OWASP
Dependency-Check, GitHub code scanning or Trivy? We plan to use GitHub code scanning and dependency alerts.

**10. Submission.** How are the release deliverables submitted: the Submission tab, a tagged GitHub release, or both? Is there a
format or size limit for the demo video (8 minutes maximum)?

**11. Client walkthrough (8–11 Jan).** Is the walkthrough booked by the team in the Team Workspace, or scheduled by LogicVeda?

---

Thank you. We will record the answers in `docs/decision-log.md`.
