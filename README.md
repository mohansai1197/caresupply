# CareSupply

A Java and MySQL portfolio application for hospital supply procurement, with explainable supplier evaluation and optional AI commentary.

**Workflow:** request → independent approval → issue existing stock → collect quotations → compare suppliers → staff selects supplier → purchase order → inspect partial deliveries → track batches → match invoices → approve for payment.

This is a local, single-hospital demonstration using fictional business data. It does not manage patients, recommend treatments, process payments, or claim regulatory certification.

## Problem the project solves

Hospital purchasing involves more than ordering supplies. A department's request must be approved, existing stock checked, suppliers compared, deliveries inspected, and invoices reconciled. CareSupply connects these steps so staff can see what was requested, accepted, issued, and approved for payment.

For example, if 500 units are ordered but a delivery has only 280 accepted and 20 rejected, the system keeps 220 units outstanding and flags an invoice that charges for all 500.

## Interface

The application uses a blue-and-white theme, top navigation, and representative product photographs.

Screenshots are omitted from this source export to avoid publishing local session information.

## Technology stack

- Java 21 source target, Spring Boot 3.5.16, Spring MVC, Thymeleaf and responsive CSS
- MySQL / InnoDB, Spring Data JPA / Hibernate, Flyway migrations
- Spring Security, BCrypt passwords, session authentication, CSRF protection
- Spring AI 1.1.8 with optional Ollama integration; all business rules remain Java
- Maven, JUnit, MockMvc, MySQL integration tests; Testcontainers when Docker is available

## Prerequisites

- A JDK capable of compiling Java 21 source code. This workspace was verified using Java 25.0.4.
- Maven installed and available in the terminal.
- A working local MySQL server installation, or Docker Compose for the container option below.
- Internet access for the first Maven dependency download.
- Ollama with an installed model only if you want live AI commentary.

## Start locally

Open a terminal in the `caresupply` project directory, then run:

```sh
scripts/local-db.sh
scripts/dev.sh
```

Open [CareSupply](http://127.0.0.1:8800).

The first command creates a separate MySQL instance under `.data/mysql`, bound to `127.0.0.1:3317`. It does not use, migrate, or overwrite existing MySQL databases. It creates `caresupply` and a separate `caresupply_test` database, with credentials generated into `.data/db.env` (private permissions, ignored by Git). `MYSQL_BASE` can select a working installation, for example `/usr/local/mysql`.

To see your generated local demo login password:

```sh
source .data/db.env
printf '%s\n' "$DEMO_PASSWORD"
```

All six synthetic staff accounts initially use that local demonstration password:

| Username | Role | Main action |
| --- | --- | --- |
| `requester` | Emergency department staff | Submit supply requests |
| `approver` | Emergency department manager | Approve or reject department requests |
| `procurement` | Procurement officer | Record quotations, compare, select suppliers and create orders |
| `receiver` | Central stores | Inspect deliveries, track stock and issue supplies |
| `finance` | Finance officer | Record, recheck and approve matching invoices |
| `admin` | Demonstration administrator | Explore all roles; self-approval is still prohibited |

Seeding runs only when explicitly enabled, and only if the user table is empty. `scripts/dev.sh` enables it for local demonstration. Restarting preserves data. The demo password is not a production account-management system.

The packaged application can also be started with `scripts/run.sh` after the database is running. Rebuild it after source changes with `mvn -Dmaven.repo.local=.m2 -DskipTests package`.

Stop the application with Ctrl+C. Stop this project's database with `scripts/local-db.sh stop`. Keep `.data/` to preserve your work.

## Docker alternative

Requires Docker Compose. Copy `.env.example` to `.env`, fill in three unique passwords (demo password at least 12 characters), then:

```sh
docker compose up --build
```

This uses MySQL 8.4 in a dedicated Docker volume. It does not share data with the native database. Avoid running both on port 3317 simultaneously. The supplied Compose setup leaves AI disabled.

## Features

- Authenticated staff roles, service-level permission checks and department-scoped request approval
- Request submission, independent approval/rejection and reasons
- Earliest-expiry-first stock issuing; expired and expiring-today batches blocked
- Supplier directory and purchasing approval flag
- Supplier quotations with all-inclusive prices, validity, offered quantity, delivery and terms
- Eligibility exclusions and documented weighted comparison; unknown and small history explicitly identified
- Human selection reason stored on each purchase order
- Partial inspections, rejected quantities, replacement receipts, batch and expiry tracking
- Duplicate delivery replay protection; resubmitting the same key with changed contents is rejected
- Three-way invoice matching against order prices and accepted, unbilled quantities
- Revalidation at approval time to prevent competing invoices from billing the same accepted units
- Append-only application audit events and stored comparison evidence snapshots
- Dashboard stock thresholds, expiry labels, outstanding order tracking and invoice discrepancies
- Representative supply photographs in request/order lists, detail pages and inventory; [image credits](docs/image-credits.md)
- Optional AI explanation of supplier trade-offs, with structured response validation and explicit fallback

## Supplier scoring policy

The Java eligibility checks require an approved supplier, sufficient offered quantity, an unexpired quotation, and a delivery promise between today and the required date.

For eligible quotations:

- **Cost (50):** `50 × lowest eligible unit price / quoted unit price`
- **Speed (30):** `30 / max(1, days until promised delivery)`
- **Recorded reliability (20):** `20 × on-time completed orders / completed orders`
- No completed history receives neutral **10/20** reliability points and a visible warning.

All prices include tax and freight. History comes from completed purchase orders. Open orders are excluded. Fewer than five completed orders produces a small-sample warning. This simple policy is deliberately visible and deterministic; its weights are a business assumption, not a learned prediction.

## Optional AI

Run an Ollama service and install a model of your choice before enabling the integration. Model downloads are not automatic. In the terminal used to run `scripts/dev.sh`:

```sh
export AI_ENABLED=true
export AI_PROVIDER=ollama
export OLLAMA_MODEL='your-installed-model-name'
export OLLAMA_BASE_URL='http://127.0.0.1:11434'
scripts/dev.sh
```

On an approved request with quotations, choose **Explain this comparison**. Java calculates eligibility and scores; Spring AI requests commentary based on that JSON evidence. The model does not choose a supplier or mutate orders. Staff verify the commentary and record their own selection reason.

Unknown or duplicate quotation IDs, omitted quotations, invalid lists and excessive response lengths are rejected. Structural validation does not prove factual accuracy: staff must compare model statements to the table. Supplier terms are treated as untrusted data, and generated text is HTML-escaped. AI failures produce an explicit unavailable message while ordinary procurement continues. Each explanation attempt stores its input evidence and output/mode in `comparison_runs`.

## Testing

With the local project database running:

```sh
scripts/test.sh
```

Tests are restricted to a database named **caresupply_test**. They delete that database's application records before each test. They never use `caresupply`. Without `TEST_DB_URL`, tests start a MySQL 8.4 Testcontainer instead and require Docker.

The suite exercises real MySQL transactions and parallel requests, including overselling prevention, competing invoice approvals, over-receipt prevention, duplicate order creation, CSRF, role checks, invoice discrepancies, rendering and AI fallback/validation. See [verification.md](docs/verification.md) for actual run results.

## Project structure

```text
caresupply/
├── pom.xml                        # Maven dependencies and build configuration
├── compose.yml                    # MySQL and application containers
├── Dockerfile                     # Packaged Java application image
├── scripts/
│   ├── local-db.sh                # Start or stop the separate project database
│   ├── dev.sh                     # Run from source
│   ├── run.sh                     # Run the packaged application
│   └── test.sh                    # Run the integration tests
├── src/main/java/com/caresupply/   # Models, permissions, services and controllers
├── src/main/resources/
│   ├── db/migration/              # Versioned database migrations
│   ├── templates/                 # Server-rendered application pages
│   └── static/assets/             # Styles, product photos and image credits
├── src/test/java/com/caresupply/   # Workflow, security, concurrency and AI checks
└── docs/                          # Architecture, learning guide and demo walkthrough
```

Generated application data and local credentials stay in `.data/`; downloaded Maven dependencies stay in `.m2/`. Both directories are excluded from Git.

## Learn and demonstrate

- [Learning guide](docs/learning-guide.md): how to read the Java application
- [Demo script](docs/demo-script.md): a practical interview walkthrough
- [Architecture and decisions](docs/architecture.md): transactions, schema and trade-offs

## Current boundaries and next steps

The working first version handles one catalogue item per request and one purchase order per request. It assumes one hospital, a single currency (INR), integer quantities and manually entered all-inclusive prices. This keeps its transaction rules inspectable.

Multi-hospital transfers, multiple suppliers for one request, multi-line purchase orders, cancellations, returns after acceptance, PDF quotation extraction, email notifications, payments, production account administration, pagination and scheduled expiry notifications are future work. Expiry and low-stock indicators are calculated when pages are viewed. Audit entries are protected through application behavior; this is not a tamper-proof ledger against database administrators.

## Development notes

Developed with Codex assistance as a portfolio and learning project. The learning guide and demo walkthrough explain the Java implementation, transaction rules, tests, and current limitations. All demo hospitals, supplier records, quotations, and transaction histories are fictional. Product photo sources and licenses are documented in [image credits](docs/image-credits.md).
