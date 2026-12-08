# Learn CareSupply one workflow at a time

You already know some Java. Start with the business rules; learn framework annotations as you encounter them.

## 1. Understand the data

Open `SupplyRequest.java`, `PurchaseOrder.java` and `Invoice.java`.

- A class represents a kind of record.
- `@Entity` asks JPA to persist that class.
- `@ManyToOne` means many records can refer to the same related record.
- `@Enumerated` stores states such as SUBMITTED or APPROVED as readable text.
- `BigDecimal` represents money; avoid `double` for invoice arithmetic.
- `BaseEntity` supplies an ID and a version used to detect stale changes.

Draw the relationship between request → quotation → purchase order → delivery → batch. Then explain where the invoice attaches.

## 2. Trace a request from browser to database

1. Find the form in `templates/requests.html`.
2. Follow its URL to `WebController.createRequest`.
3. Follow the call to `ProcurementService.createRequest`.
4. Read the role check, quantity/date checks, entity creation and repository save.
5. Find the matching table in `db/migration/V1__procurement_schema.sql`.

Explain this sequence aloud without reading the code. Repeat it for approval.

## 3. Learn the hardest rule: receiving goods

Read `ProcurementService.receive` and its integration tests.

Explain these questions:

- Why do rejected units remain outstanding?
- Why must accepting expired goods fail before creating stock?
- Why is a submission key stored?
- Why must retrying the same key with different contents fail?
- Why must the order be locked while checking outstanding quantities?
- What should roll back if saving a batch fails?

Modify an inspection note in a test and observe how replay validation responds.

## 4. Understand stock allocation

Read `StockBatchRepository.lockUsable` and `issueStock`.

An eligible batch must have a positive remaining quantity and an expiry strictly after today. Batches are sorted by expiry and ID. Stock is allocated until the request is satisfied or usable stock runs out.

Explain why we lock both the item and batches, and why two departments requesting 80 units each cannot receive 160 when only 100 exist.

## 5. Explain invoice matching

Read `recordInvoice`, `reconcile`, `reviewInvoice` and the competing-approval test.

The comparison is not merely invoice versus purchase order. It is invoice versus **accepted, not already approved for billing** quantity. A price mismatch or arithmetic mismatch is recorded even when enough goods were accepted.

Try recording two invoices for 80 units against a 100-unit accepted delivery. Both may initially look valid individually. Only one can be approved, because approval recalculates availability while holding the order lock.

## 6. Understand AI boundaries

Read `SupplierComparisonService.compare` before `explain`.

Calculate one supplier's score by hand. Explain how absent history differs from a zero on-time rate. Then inspect the prompt and validation methods.

Be able to say what is checked mechanically (known quotation IDs, completeness, lengths), and what still requires a human (whether the explanation accurately interprets the evidence).

## 7. Make a change yourself

Good exercises:

- Add a separate MEDIUM urgency and display it correctly.
- Change the supplier-scoring weights and update an expected test result.
- Add a warning for a quotation expiring tomorrow.
- Add an invoice note field through a new Flyway migration.
- Write a failing test for an invalid receipt, then make the Java rule pass it.

Avoid rewriting the original migration after a database has already applied it. Add `V2__...sql` for schema changes.

## Honest interview description

This is a Codex-assisted portfolio implementation. Explain which parts you personally traced, tested, changed and can maintain. As your own work grows, describe those concrete contributions. The repository and test results support claims about application behavior; they do not establish independent authorship or real hospital adoption.
