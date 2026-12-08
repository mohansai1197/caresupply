# Architecture and design decisions

## One Java application, separate responsibilities

```text
Browser
  → Spring Security: session, CSRF, staff identity
  → WebController: form inputs and page models
  → ProcurementService: business rules and transaction boundaries
  → Spring Data repositories: queries and row locks
  → MySQL / InnoDB: durable records, constraints and concurrency

SupplierComparisonService
  → reads quotation and completed-order evidence
  → calculates eligibility and score in Java
  → optionally asks Spring AI / Ollama to explain the evidence
  → validates the response shape and quotation IDs
  → stores the evidence snapshot and commentary
```

Controllers do not contain inventory or invoice calculations. The AI has no database tools and cannot approve requests or place orders. Thymeleaf renders escaped text; no model output is interpreted as HTML.

## Main relationships

- `app_users`: identity, department, one staff role, BCrypt password hash
- `supply_requests` → item, requester, reviewer; quantities requested and issued
- `quotations` → request and supplier; supplier-scoped unique quotation reference
- `purchase_orders` → one request and selected quotation; accepted and rejected totals
- `deliveries` → order and receiving staff; globally unique submission key
- `stock_batches` → item and optional delivery; expiry and remaining quantity
- `stock_issues` → request and batch; records the department allocation
- `invoices` → order, supplier and optional approving staff; supplier-scoped unique invoice reference
- `audit_events`: actor, action, target, detail, timestamp
- `comparison_runs`: request, actor, mode, model and serialized input/output evidence

Opening stock in the synthetic seed has no delivery reference. All new stock created through the application comes from accepted deliveries.

## Transaction boundaries

`ProcurementService` uses `@Transactional` with **READ_COMMITTED** isolation. This is deliberate: a transaction that waits for the order lock must see invoice approvals committed by its predecessor, rather than an older repeatable-read snapshot.

- **Issue stock:** lock request → lock item → lock usable batches in expiry/id order → decrement batches and append issue records → update request quantity/status → append audit event → commit.
- **Receive goods:** lock order → check replay key and outstanding quantity → save inspection → lock item and create accepted batch → update order totals → append audit event → commit.
- **Place order:** lock request → lock item → lock the supplier and verify available stock was issued, quotation eligibility and absence of another order → create order → append audit event → commit.
- **Approve invoice:** lock order → refresh invoice/order state → recompute approved quantity → reject excess billing or set approved status → append audit event → commit.

Locked requests/orders are refreshed because eager entity relationships may have loaded them before the locking query. JPA optimistic versions provide an additional guard against stale updates. MySQL uniqueness and check constraints protect important invariants at the database boundary.

Do not hold a database transaction open while waiting for an AI model. AI explanation is optional, and its snapshots are saved separately from purchasing transactions.

## Partial-delivery example

An order has 500 units at ₹100 each. A delivery contains 300: 280 accepted, 20 rejected.

- Accepted stock: **280**
- Outstanding supplier obligation: **220** (`500 - 280`)
- Rejected to date: **20** (informational; does not reduce the outstanding obligation)
- Invoice for 500: flagged
- Invoice for 280 at ₹100, total ₹28,000: eligible for staff approval
- A later replacement/final delivery accepts 220: order becomes fully received

Accepted quantities, rather than total physically delivered including rejections, determine completion. A completed order is counted on time if its completion date is no later than its promised date. This first-version metric does not model delivery quality or performance on still-open overdue orders; the UI explains that open orders are excluded.

## Why use Java rules alongside AI?

Eligibility, arithmetic and stock changes require reproducible decisions. AI can help read quotation language and explain competing priorities. Those responsibilities are separate. The model's language is advisory, and structured-output checks are not a factual guarantee.

## Technology documentation

- Spring Boot SQL integration: https://docs.spring.io/spring-boot/reference/data/sql.html
- MySQL locking reads: https://dev.mysql.com/doc/refman/8.0/en/innodb-locking-reads.html
- Spring AI ChatClient: https://docs.spring.io/spring-ai/reference/1.1/api/chatclient.html
