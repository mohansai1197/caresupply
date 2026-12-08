# Verification results

Verified on **6 November 2026** in this workspace.

## Automated integration suite

**20 tests passed, zero failures, zero errors, zero skipped.**

- Java 25.0.4 runtime, Java 21 source target
- Spring Boot 3.5.16, Spring AI 1.1.8
- Real, project-owned MySQL 8.0.37 / InnoDB on localhost:3317
- Flyway V1 applied and Hibernate schema validation passed
- Dedicated `caresupply_test` database; main demonstration records were not used or cleared by tests

Covered scenarios:

1. Request → independent approval → order → partial receipt → replacement receipt → stock issue → invoice approval.
2. Rejected units stay outstanding; only accepted units create usable stock.
3. Self-approval and wrong-role actions are blocked.
4. Earliest-expiry-first allocation excludes expired and expiring-today batches.
5. Replaying an identical delivery produces no additional stock; altered replays fail.
6. Invalid and expired accepted deliveries roll back all changes.
7. Late quotations, blocked suppliers and unnecessary purchases while stock is available are rejected.
8. Supplier scoring explicitly identifies absent history and excludes ineligible offers.
9. Invoice price differences, arithmetic differences and duplicate references are rejected or flagged as appropriate.
10. Two simultaneous stock issues cannot oversell stock.
11. Two simultaneous deliveries cannot over-receive an order.
12. Two simultaneous invoice approvals cannot bill accepted quantities twice.
13. Two simultaneous attempts cannot create duplicate purchase orders.
14. All nine authenticated page routes render through real Thymeleaf templates.
15. Authentication, bad passwords, role checks and CSRF protection work.
16. Untrusted quotation HTML is escaped.
17. Unavailable AI leaves the comparison operational and saves an explicit fallback result.
18. AI output must cover exactly the known quotation IDs.
19. The actual Spring AI ChatClient parses a controlled structured response and stores its evidence; invalid model output falls back without blocking a staff purchase decision.
20. A department reviewer cannot approve another department's request, and requesters cannot read others' requests.

The expected duplicate-invoice test logs a MySQL unique-key violation. That log is intentional; the test checks that the write is rejected.

## Browser walkthrough

Used the running application at `http://127.0.0.1:8800`:

- Signed in with the locally generated administrator account.
- Inspected the overview, request details and supplier comparison.
- Verified that supplier evidence displayed actual synthetic completed-order counts, scores and exclusion reasons.
- Requested an explanation while AI was disabled and verified the explicit standard-comparison message.
- Selected BridgeCare for the seeded examination-glove request and recorded the selection reason.
- Created PO-8 for 500 boxes at ₹108 each.
- Recorded a delivery with 280 accepted, 20 rejected and 220 outstanding; the accepted batch entered stock.
- Recorded invoice `BRG-BROWSER-280` for 280 × ₹108 = ₹30,240 and approved it.
- Verified the separate seeded 500-unit invoice remained flagged and its approval button disabled.
- Visually inspected the desktop overview layout and saved `docs/overview.png`.

These browser-created fictional records remain in the demonstration database so the user can inspect them.

## Packaging

`mvn -o -Dmaven.repo.local=.m2 -DskipTests package` succeeded after the test suite. The executable application is `target/caresupply-0.1.0.jar`.

## Not verified

- No real LLM inference: Ollama and a model are not installed/configured on this computer. Successful AI response handling was tested using a controlled ChatModel, not a live model.
- Docker Compose / MySQL 8.4 Testcontainers could not run because Docker is not installed. The native MySQL integration suite did run.
- No public deployment or production security/load audit.
- Desktop browser layout inspected; no explicit mobile-viewport override was used.

## Red-and-white visual refresh

On 6 November 2026, updated the shared theme to red and white, moved role-aware navigation and account controls into a top header, and removed the sidebar offset. The existing all-page rendering/permission smoke test passed. Inspected the running dashboard in the browser and refreshed the saved preview.

## Web-sourced product photographs

On 6 November 2026, added four representative Wikimedia Commons product photographs, stored locally with source/author/license credits. Added thumbnails to the dashboard, request/order lists and inventory, plus larger images on request/order detail pages. The existing all-page rendering/permission smoke test passed with a known photographed catalogue item. Browser checks confirmed all four photos loaded, and the purchase-order image fit beside its details. Saved previews: `docs/overview-with-photos.png` and `docs/order-with-photo.png`. No generated images were used.

## Blue-and-white theme

On 6 November 2026, changed the shared red/pink palette to blue and cool neutrals across navigation, buttons, badges, highlights and the sign-in screen. Kept the white surfaces, top navigation and representative product photos. Amber discrepancy/warning styling remains distinct. Verified the rebuilt application in the browser.
