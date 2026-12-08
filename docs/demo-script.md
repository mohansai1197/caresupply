# An interview walkthrough

Use fictional data only. The seed creates examples, but IDs should be discovered in the screens rather than memorized.

## 1. Establish the problem

“A hospital department requesting supplies needs more than an approved form. Someone must check stock, compare suppliers, inspect what arrived and verify what was billed. CareSupply connects those steps and records decisions.”

## 2. Show an urgent request

Sign in as `requester`. Create a request with a short deadline. Explain why an account cannot choose its own department or approve its own request.

Sign out and sign in as `approver`. Open the submitted request, enter a reason and approve it.

## 3. Show supplier comparison

Sign in as `procurement`. Open the seeded examination-glove request. Explain why the late supplier and blocked supplier are excluded, even if cheaper.

Show the scoring formula and the small-history warnings. If an actual AI model is configured, request commentary. Otherwise show the explicit “AI is off” behavior. Do not describe rule-generated output as an AI inference.

Record your selection reason and create an order. Returning to the request must not allow a second purchase order.

## 4. Show partial delivery

Sign in as `receiver`. Open the new order. Record a batch with 280 accepted and 20 rejected, against a 500-unit order.

“Only accepted goods enter inventory. We still need 220 units, because rejected goods do not satisfy the order.”

Show the batch ledger. Explain why an expired batch is retained for history but excluded from usable availability.

## 5. Show the invoice exception

Sign in as `finance`. Open the seeded invoice charging for 500 units against an order with only 280 accepted. Show the discrepancy and disabled approval action.

Create a corrected invoice with a different supplier reference for 280 units at the ordered price. Approve it, then explain that the application records approval but does not send a payment.

## 6. Demonstrate transaction correctness

Run `scripts/test.sh`. Open the tests for competing stock issues, duplicate delivery retry, competing invoice approvals and concurrent order creation.

Explain the sequence: read the current state while holding the right row lock, validate, update related records in one transaction, commit. A failure must leave no partial stock or invoice change.

## 7. Discuss boundaries candidly

Version one is a single-hospital, one-item-per-request system with manually entered quotations. Multi-site transfers, PDF extraction, cancellations and production account management are future extensions. Name a trade-off you understand rather than claiming enterprise completeness.
