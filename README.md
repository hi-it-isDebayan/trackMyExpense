# trackMyExpense

A full-stack personal expense tracker: record income and expenses, then watch a live dashboard,
a filterable ledger and twelve months of analytics update from the database.

Built as a portfolio / interview project with **Spring Boot + Spring Data JPA + PostgreSQL** on the
back end and **plain HTML, CSS and JavaScript (Fetch API + Chart.js)** on the front end — no React,
Angular, Vue or Node build step anywhere.

<p align="center">
  <img src="docs/screenshots/dashboard.png" alt="Dashboard" width="880">
</p>

---

## Table of contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Database setup](#database-setup)
- [Install and run](#install-and-run)
- [Sample data](#sample-data)
- [API documentation](#api-documentation)
- [Data model](#data-model)
- [Validation rules](#validation-rules)
- [Testing](#testing)
- [Screenshots](#screenshots)
- [Switching to MySQL](#appendix-switching-to-mysql)
- [License](#license)

---

## Features

**Dashboard**

- Total balance, total income, total expenses and monthly savings, all derived from database rows
- Recent transactions table (latest six)
- Income vs expenses bar chart for the last 12 months
- Expense distribution doughnut chart for the current month
- Monthly spending trend line chart with a current-month snapshot panel
- Quick "Add transaction" action in the header and sidebar

**Transactions**

- Full CRUD: create, read, update and delete
- Server-side search across title and description
- Filters for type, category and a from/to date range (all combinable)
- Live income / expense / net totals for the current result set
- Confirmation modal before deleting

**Add / edit transaction**

- One page handles both modes (`/transactions/new` and `/transactions/add-transaction.html?id=…`)
- Income/expense segmented control that swaps the available categories
- Client-side validation mirrored by the backend, with field-level error messages
- Amounts handled as `BigDecimal`, dates as `LocalDate`

**Analytics**

- Twelve-month income, expense and savings trend (bar + line combo)
- Category distribution with amounts and percentages
- Top spending category, peak spending month, best savings month
- Average monthly income and expense, savings rate, month-over-month expense change
- Month-by-month table of income, expenses and savings

**Platform**

- Single Spring Boot process serves both the REST API and the static frontend (no CORS setup)
- Consistent JSON error responses, including per-field validation errors
- About page summarising the project, its architecture and the API
- Seed data inserted once only, so restarts never duplicate rows
- Responsive layout with a collapsible sidebar drawer on small screens
- Automated tests for services, business rules, aggregates and the HTTP layer

---

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.4.5 (Web MVC, Validation) |
| Persistence | Spring Data JPA, Hibernate 6, JPQL aggregate queries, Specifications |
| Database | PostgreSQL 17 (hosted on Neon) |
| Build | Maven |
| Frontend | HTML5, custom CSS (no framework), vanilla JavaScript (ES2017+), Fetch API |
| Charts | Chart.js 4 (vendored locally) |
| Tests | JUnit 5, AssertJ, MockMvc, H2 in PostgreSQL compatibility mode |

---

## Architecture

```
Browser (HTML / CSS / JS)
        │  Fetch API (JSON)
        ▼
Spring MVC controllers        @RestController, request validation, HTTP status codes
        │
        ▼
Service layer                 business rules + all dashboard / analytics maths
        │
        ▼
Spring Data JPA repository    JPQL constructor projections, Specification filtering
        │
        ▼
Hibernate → PostgreSQL        transactions table
```

Design decisions worth noting:

- **DTOs at the edges.** Entities never leave the service layer; requests and responses use
  dedicated DTO classes, so the API shape is independent of the table.
- **Maths in SQL where it belongs.** Totals, per-category aggregates and monthly sums are computed
  with JPQL aggregate queries (`SUM`, `GROUP BY`) rather than loading rows into Java.
- **Deterministic charts.** The 12-month series is built by the `InsightsCalculator` and always
  contains exactly twelve points, including months with zero activity.
- **One source of truth for validation.** `TransactionRequest` carries Bean Validation annotations
  for shape, and `TransactionService` enforces the business rules (category/type compatibility,
  positive money, no future dates).
- **One deployable.** Maven copies `frontend/` into `target/classes/static` during
  `process-resources`, so `java -jar` serves the UI at `/` and the API at `/api/**`.
- **Money never touches `double`.** The column is `NUMERIC(12,2)` and the Java type is `BigDecimal`.

---

## Project structure

```
trackMyExpense/
├─ backend/
│  ├─ pom.xml
│  └─ src/
│     ├─ main/
│     │  ├─ java/com/trackmyexpense/
│     │  │  ├─ ExpenseTrackerApplication.java
│     │  │  ├─ config/SampleDataInitializer.java
│     │  │  ├─ controller/       Transaction, Dashboard, Analytics, Category, Page controllers
│     │  │  ├─ dto/              request/response records and chart projections
│     │  │  ├─ entity/           Transaction, TransactionType, Category
│     │  │  ├─ exception/        ApiError, GlobalExceptionHandler, custom exceptions
│     │  │  ├─ repository/       TransactionRepository, TransactionSpecifications
│     │  │  └─ service/          TransactionService, DashboardService, AnalyticsService, InsightsCalculator
│     │  └─ resources/
│     │     ├─ application.properties
│     │     └─ application-local.properties.example
│     └─ test/
│        ├─ java/com/trackmyexpense/…  service + controller tests
│        └─ resources/application-test.properties
├─ frontend/
│  ├─ index.html                 dashboard
│  ├─ transactions.html          ledger + filters + delete modal
│  ├─ add-transaction.html       create / edit form
│  ├─ analytics.html             charts and insights
│  ├─ about.html                 project overview
│  ├─ css/style.css              complete design system
│  └─ js/
│     ├─ api.js                  fetch wrapper with typed errors
│     ├─ app.js                  formatting, toasts, sidebar, active nav
│     ├─ dashboard.js
│     ├─ transactions.js
│     ├─ transaction-form.js
│     ├─ analytics.js
│     └─ vendor/chart.umd.min.js vendored Chart.js
├─ docs/screenshots/
├─ .gitignore
└─ README.md
```

---

## Database setup

The app expects a PostgreSQL database and creates the `transactions` table automatically on first
start (`spring.jpa.hibernate.ddl-auto=update`).

### Option A — Neon (what this project is configured for)

1. Create a free project at [neon.tech](https://neon.tech).
2. Open **Connect** and copy the connection string. It looks like:

   ```
   postgresql://USER:PASSWORD@HOST/DBNAME?sslmode=require
   ```

3. Change the scheme to `jdbc:postgresql://` and keep `sslmode=require`:

   ```
   jdbc:postgresql://HOST/DBNAME?sslmode=require
   ```

> **Direct vs pooled host.** Use the *direct* (non-pooler) hostname for JDBC. Neon's PgBouncer
> pooled endpoint can reject the server-side prepared statements Hibernate uses.

### Option B — local PostgreSQL

```sql
CREATE DATABASE expense_tracker;
CREATE USER expense_app WITH PASSWORD 'change-me';
GRANT ALL PRIVILEGES ON DATABASE expense_tracker TO expense_app;
```

Connection URL: `jdbc:postgresql://localhost:5432/expense_tracker?sslmode=require`

### Where the credentials go

**Never in source control.** Copy the example file and edit it:

```bash
cp backend/src/main/resources/application-local.properties.example \
   backend/src/main/resources/application-local.properties
```

```properties
spring.datasource.url=jdbc:postgresql://HOST/expense_tracker?sslmode=require
spring.datasource.username=YOUR_USER
spring.datasource.password=YOUR_PASSWORD
```

`application-local.properties` is listed in `.gitignore`.

Prefer environment variables? Leave the file out and set:

```bash
DB_URL=jdbc:postgresql://HOST/expense_tracker?sslmode=require
DB_USERNAME=YOUR_USER
DB_PASSWORD=YOUR_PASSWORD
```

`application.properties` reads `${DB_URL}`, `${DB_USERNAME}` and `${DB_PASSWORD}` as fallbacks.

---

## Install and run

### Prerequisites

- JDK 17 or newer (the build targets release 17, so a newer JDK is fine)
- Maven 3.9+ (or use an IDE's bundled Maven)
- A PostgreSQL database (see above)

### Commands

```bash
cd backend

# compile, run tests and build the executable jar (also copies frontend/ into the jar)
mvn clean package

# run the application
mvn spring-boot:run

# or run the built jar
java -jar target/expense-tracker-1.0.0.jar
```

Then open <http://localhost:8080>.

The port can be overridden with `PORT=9090` (or `-Dserver.port=9090`).

### Useful switches

| Variable / property | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `SPRING_PROFILES_ACTIVE` | `local` | Active Spring profile |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | — | Database connection |
| `SEED_DATA` (`app.seed-data`) | `true` | Insert demo data when the table is empty |

To run against a completely empty database:

```bash
SEED_DATA=false mvn spring-boot:run
```

---

## Sample data

`SampleDataInitializer` runs at startup and inserts roughly 150 realistic transactions spread over
the last twelve months: a monthly salary, occasional freelance and business income, rent, utilities,
groceries, transport, entertainment, shopping, healthcare and education expenses.

- It runs **only when `transactions` is empty**, so restarting the app never creates duplicates.
- Rows dated after today are skipped, so the current month stays consistent.
- Disable it entirely with `app.seed-data=false` / `SEED_DATA=false`.

To wipe everything and let it reseed, delete the rows and restart:

```sql
TRUNCATE TABLE transactions RESTART IDENTITY;
```

---

## API documentation

Base URL: `http://localhost:8080/api`

### Transactions

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| `GET` | `/transactions` | List transactions, newest first | `200` |
| `GET` | `/transactions/{id}` | Fetch one transaction | `200` |
| `POST` | `/transactions` | Create a transaction | `201` |
| `PUT` | `/transactions/{id}` | Replace a transaction | `200` |
| `DELETE` | `/transactions/{id}` | Delete a transaction | `204` |

**Query parameters for `GET /transactions`** (all optional, all combinable):

| Parameter | Type | Example | Meaning |
| --- | --- | --- | --- |
| `q` | string | `grocery` | Case-insensitive match on title or description |
| `type` | enum | `INCOME` / `EXPENSE` | Transaction type |
| `category` | enum | `FOOD` / `Salary` | Category (enum name or label) |
| `from` | date | `2026-01-01` | Inclusive start date |
| `to` | date | `2026-03-31` | Inclusive end date |

**Request body** (`POST` / `PUT`):

```json
{
  "title": "Monthly salary",
  "amount": 85000.00,
  "type": "INCOME",
  "category": "Salary",
  "date": "2026-12-01",
  "description": "Salary credited by employer"
}
```

**Response body:**

```json
{
  "id": 42,
  "title": "Monthly salary",
  "amount": 85000.00,
  "type": "INCOME",
  "category": "SALARY",
  "categoryLabel": "Salary",
  "date": "2026-12-01",
  "description": "Salary credited by employer",
  "createdAt": "2026-12-01T09:14:22.481Z"
}
```

### Dashboard

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/dashboard/summary` | Everything the dashboard needs in one call |

```json
{
  "totalIncome": 1104000.00,
  "totalExpense": 612480.50,
  "totalBalance": 491519.50,
  "monthlyIncome": 88500.00,
  "monthlyExpense": 41320.00,
  "monthlySavings": 47180.00,
  "savingsRate": 53.3,
  "currentMonthExpense": 41320.00,
  "monthLabel": "December 2026",
  "transactionCount": 148,
  "recentTransactions": [ { "…": "TransactionResponse" } ],
  "monthlySeries": [
    { "month": "2026-01", "label": "Jan 26", "income": 90000.00, "expense": 48000.00, "savings": 42000.00 }
  ],
  "categoryDistribution": [
    { "category": "FOOD", "categoryLabel": "Food", "amount": 18240.00, "percentage": 44.1 }
  ]
}
```

### Analytics

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/analytics/monthly` | Array of 12 monthly points (`income`, `expense`, `savings`) |
| `GET` | `/analytics/categories` | Expense totals and percentages per category, descending |
| `GET` | `/analytics/summary` | Totals, averages, peak/best months, top category, series |

`/analytics/summary` fields:

```json
{
  "totalIncome": 1104000.00,
  "totalExpense": 612480.50,
  "netSavings": 491519.50,
  "savingsRate": 44.5,
  "averageMonthlyIncome": 92000.00,
  "averageMonthlyExpense": 51040.04,
  "totalTransactions": 148,
  "currentMonthExpense": 41320.00,
  "previousMonthExpense": 52110.00,
  "expenseChangePercent": -20.7,
  "highestSpendingCategory": { "category": "BILLS", "categoryLabel": "Bills", "amount": 128400.00, "percentage": 21.0 },
  "peakSpendingMonth": "Aug 26",
  "peakSpendingAmount": 68420.00,
  "bestSavingsMonth": "Mar 26",
  "bestSavingsAmount": 61200.00,
  "monthlySeries": [ "…" ],
  "categoryDistribution": [ "…" ]
}
```

### Categories

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/categories` | Fixed income and expense category lists |

```json
{
  "income": [
    { "value": "SALARY", "label": "Salary" },
    { "value": "FREELANCING", "label": "Freelancing" },
    { "value": "BUSINESS", "label": "Business" },
    { "value": "INVESTMENTS", "label": "Investments" },
    { "value": "OTHER_INCOME", "label": "Other Income" }
  ],
  "expense": [
    { "value": "FOOD", "label": "Food" },
    { "value": "TRANSPORTATION", "label": "Transportation" },
    { "value": "SHOPPING", "label": "Shopping" },
    { "value": "EDUCATION", "label": "Education" },
    { "value": "HEALTHCARE", "label": "Healthcare" },
    { "value": "ENTERTAINMENT", "label": "Entertainment" },
    { "value": "BILLS", "label": "Bills" },
    { "value": "OTHER_EXPENSES", "label": "Other Expenses" }
  ]
}
```

### Error responses

All errors use one shape:

```json
{
  "timestamp": "2026-12-13T09:20:11.104Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Category 'Food' cannot be used with type INCOME.",
  "path": "/api/transactions",
  "fieldErrors": { "amount": "Amount must be greater than zero" }
}
```

| Status | When |
| --- | --- |
| `400` | Bean Validation failure, bad enum/date, invalid date range, business rule violation |
| `404` | Unknown transaction id |
| `500` | Unexpected server error (message is generic; details are logged) |

---

## Data model

Table `transactions` (created by Hibernate from `com.trackmyexpense.entity.Transaction`):

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `BIGSERIAL` | Primary key |
| `title` | `VARCHAR(120)` | Not null, required |
| `amount` | `NUMERIC(12,2)` | Not null, must be > 0, mapped to `BigDecimal` |
| `type` | `VARCHAR(20)` | `INCOME` or `EXPENSE` |
| `category` | `VARCHAR(30)` | Enum, e.g. `FOOD`, `SALARY` |
| `tx_date` | `DATE` | Not null, cannot be in the future (exposed as `date` in JSON) |
| `description` | `VARCHAR(500)` | Optional |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | Audit timestamp, set on insert |

`TransactionType` holds two values; `Category` is a single enum whose values know both their
display label and the type they belong to, which is what makes category/type validation trivial.

---

## Validation rules

| Rule | Where |
| --- | --- |
| Title required, max 120 chars | `@NotBlank` / `@Size` + service check |
| Amount required, `> 0`, max two decimals | `@DecimalMin` + `BigDecimal` scale check |
| Type required (`INCOME` / `EXPENSE`) | service enum parsing |
| Category must exist **and** belong to the type | service |
| Date required, cannot be in the future | `@PastOrPresent` + service |
| Description max 500 chars | `@Size` |
| `from` must not be after `to` | service |

---

## Testing

```bash
cd backend
mvn test
```

18 tests cover:

- **TransactionServiceTest** — create/read, update/delete, category/type mismatch, non-positive
  amounts, future dates, search/type/category/date filtering, invalid date ranges, lenient
  category-label parsing.
- **DashboardAndAnalyticsTest** — balance/income/expense/savings maths, savings rate, twelve-point
  series, recent transactions, category distribution ordering, peak month, averages, top spending
  category percentages, empty-database behaviour (zeroes, never `null`).
- **TransactionControllerTest** — full CRUD over HTTP, `201`/`204`/`404` semantics, Bean Validation
  field errors, mismatched category rejection, all read endpoints, unparseable date → `400`.

Tests run on **H2 in PostgreSQL mode** (`MODE=PostgreSQL`) with `ddl-auto=create-drop` and seeding
disabled, so they never touch a real database and never depend on internet access.

---

## Screenshots

| Dashboard | Transactions |
| --- | --- |
| ![Dashboard](docs/screenshots/dashboard.png) | ![Transactions](docs/screenshots/transactions.png) |

| Add transaction | Analytics |
| --- | --- |
| ![Add transaction](docs/screenshots/add-transaction.png) | ![Analytics](docs/screenshots/analytics.png) |

| About |
| --- |
| ![About](docs/screenshots/about.png) |

> The screenshots above were captured with demo data. The live database is intentionally empty, so a
> fresh dashboard shows the onboarding card and prompts you to add the first transaction.

---

## Appendix: switching to MySQL

The only vendor-specific pieces are the JDBC driver and the dialect. Everything else is standard
JPA.

1. Add the driver to `backend/pom.xml`:

   ```xml
   <dependency>
       <groupId>com.mysql</groupId>
       <artifactId>mysql-connector-j</artifactId>
       <scope>runtime</scope>
   </dependency>
   ```

2. Point the datasource at MySQL (`application-local.properties` or env vars):

   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/expense_tracker?useSSL=false&serverTimezone=UTC
   spring.datasource.username=expense_app
   spring.datasource.password=change-me
   ```

3. Optionally make the dialect explicit (Hibernate usually auto-detects it):

   ```properties
   spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
   ```

4. Create the schema once:

   ```sql
   CREATE DATABASE expense_tracker CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

No repository, service or entity changes are required — the JPQL aggregates and Specifications are
portable. Leave `spring.jpa.hibernate.ddl-auto=update` for local use, and switch to a migration tool
(Flyway/Liquibase) plus `validate` for anything shared.

---

## License

Released under the MIT License. See [LICENSE](LICENSE).
