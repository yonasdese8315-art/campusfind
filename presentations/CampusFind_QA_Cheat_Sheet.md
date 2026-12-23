# CampusFind — Q&A Cheat Sheet

**Advanced Programming · Final presentation**  
Keep answers short. Explain the idea first; add implementation detail only if asked.

## 15 likely questions

### 1. What does CampusFind do?
It gives campus users one place to report lost or found items, search possible matches, submit ownership claims, and track a verified return.

### 2. Why Spring Boot and Vue?
Spring Boot gives us a structured Java backend for REST APIs, security and database work. Vue lets us build a responsive page interface with reusable components and client-side navigation.

### 3. How does JWT authentication work here?
After login, the backend issues a signed token with the user's identity, roles and expiration. The frontend sends it as a Bearer token. Spring Security checks it on protected requests.

### 4. How are passwords stored?
The backend stores a BCrypt hash, not the original password. During login, it checks the entered password against that hash.

### 5. What is JPA?
JPA maps Java entity classes to relational database tables. Spring Data JPA repositories provide common database operations without writing every query by hand.

### 6. How is the database organized?
It separates users and roles, item reports, claims, private claim evidence, handovers and supporting records. Foreign keys link the records. For example, a claim points to a found report and its claimant.

### 7. Why are there many SQL files?
There is a complete setup script for a fresh database and numbered scripts for schema changes over time, plus verification or test scripts. I explain that approach; I do not need to open every script during a five-minute presentation.

### 8. How does matching work?
The service compares opposite report types in the same category. It scores item-name and description similarity, location and date, then returns the strongest candidates. A match is only a suggestion; it does not decide ownership.

### 9. How do you verify a claim?
The claimant describes evidence that identifies the item. An authorized officer reviews the claim and private evidence, can request more information, and then approves or rejects it. A previous lost report or match does not automatically prove ownership.

### 10. How is private information protected?
Public item responses omit private verification information. Claim evidence is handled through claim review, and role checks restrict review and handover actions.

### 11. What can each role do?
USERs report, search and claim. OFFICERs review reports and claims and record handovers. ADMINs manage user roles and system settings such as categories and locations.

### 12. Can one person report both lost and found items? Can a finder claim their own item?
Yes, one user may submit both kinds of report. But a finder is not the owner, so the person who reported finding an item cannot claim that same item. A prior lost report can help find a match but does not approve a claim.

### 13. What if multiple people claim one item? Does approval mean it was returned?
Multiple users may submit competing claims, but only one claim can be approved for an item. Approval is not the physical return: an officer separately verifies identity and records the handover, which marks the item returned.

### 14. What testing, challenges and improvements can you discuss?
The repository has 21 JUnit test classes across services, controllers and security. A key challenge is separating a suggested match, claim decision and physical custody. I would improve matching with feedback and add optional email/SMS alerts and production monitoring.

### 15. How was the team work divided?
The documented split is: Yonas—users, authentication, security and audit; Biruk and Amanuel—frontend; Addisu—items, categories, locations, images, history and matching; Eyob—claims, handovers and notifications. I will describe only the parts I personally worked on.

## What to leave out of the five-minute talk

- Do not list the many root-level audit, deployment, improvement and completion documents. They are reference material, not separate presentation topics.
- Do not walk through migration scripts one by one. Explain the setup-script-plus-migrations idea in one sentence.
- Do not open `target/`, `.m2-test-repo`, SQL Server driver samples under `lib/`, or uploads during the talk. They are build, support or runtime files, not the system's main story.
- Focus the database slide on the relationships among users, reports, claims, evidence and handovers. Mention other tables only as supporting records.
- For a demo, use test accounts and sample evidence. Never project real ownership evidence or private account details.

## Demo order

1. USER submits a LOST report and checks its status.
2. OFFICER reviews and approves a FOUND report.
3. Matching displays a possible pair.
4. USER submits a claim with sample evidence.
5. OFFICER reviews the claim and separately records the verified handover.

**If time is short:** skip browsing documentation and SQL files; show only the report, match, claim and handover path.
