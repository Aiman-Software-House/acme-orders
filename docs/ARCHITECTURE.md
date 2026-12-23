# Architecture

## Overview

`acme-orders` is a two-tier ordering and payments system backed by PostgreSQL 17:

- **Backend (`backend/`)**: Java 21, Spring Boot 4.2.1, Spring MVC, Spring Data JPA (Hibernate), Flyway, PostgreSQL driver, Bean Validation, Spring Boot Actuator, and springdoc-openapi.
- **Frontend (`frontend/`)**: React 19, TypeScript, Vite 6, React Router, plain `fetch` API client, hand-written CSS, Vitest + React Testing Library, ESLint, and Prettier.
- **Database**: PostgreSQL 17 with Flyway SQL migrations (`db/migration`) and dev-only seed data (`db/dev`).

## Backend Package Structure

Root package: `com.acme.orders`, organized by feature:

- `config`: `AcmeProperties` (`acme.tax.rate`, `acme.cors.allowed-origins`), `TimeConfig` (`Asia/Kuala_Lumpur` business zone and UTC `Clock` bean), `WebConfig` (CORS for `/api/**`).
- `common`: domain exceptions (`BadRequestException`, `ConflictException`, `NotFoundException`) and `GlobalExceptionHandler` returning RFC 9457 `ProblemDetail` payloads (including field-level validation errors).
- `customer`: customer entity, repository, DTO records, service, and REST controller.
- `product`: product entity, repository (with pessimistic write lock query for stock updates), DTO records, service, and REST controller.
- `payment`: payment entity, enums (`PaymentMethod`, `PaymentStatus`), `PaymentGateway` interface, deterministic `FakePaymentGateway` (declines amounts ending in `.13`), and `PaymentService`.
- `order`: `Order`, `OrderItem`, `OrderStatus`, repositories, DTO records, `OrderService` (creation, listing, detail loading, placement, payment orchestration, cancellation, pricing, stock handling, daily MYT summary, and plain-text receipt formatting), and `OrderController`.

## Domain Model & Migrations

Schema defined in `backend/src/main/resources/db/migration/V1__init.sql`:

- `customers`: `id`, `name`, `email` (unique), `phone` (nullable), `created_at`
- `products`: `id`, `sku` (unique), `name`, `price_myr` (`numeric(12,2)`), `stock_qty`, `active`
- `orders`: `id`, `customer_id`, `status`, `subtotal`, `tax`, `total`, `created_at`, `updated_at`
- `order_items`: `id`, `order_id`, `product_id`, `quantity`, `unit_price`
- `payments`: `id`, `order_id`, `amount`, `method`, `status`, `provider_ref`, `created_at`

Hibernate runs with `ddl-auto: validate` and `open-in-view: false`.

## Order Lifecycle & Business Rules

- Order statuses: `DRAFT -> PLACED -> PAID -> SHIPPED -> DELIVERED`, plus `CANCELLED`.
- Pricing uses `BigDecimal` (`HALF_UP`, scale 2) with configurable tax rate (`acme.tax.rate`, default `0.08`).
- Placing a `DRAFT` order locks referenced products in ascending ID order, checks availability, and decrements stock.
- Only `PLACED` orders can be paid; successful payments move the order to `PAID`. Declined payments (amounts ending in `.13`) are recorded as `FAILED` while leaving the order `PLACED`.
- Only `DRAFT` or `PLACED` orders can be cancelled; cancelling a `PLACED` order restores reserved stock.
- All timestamps are persisted in UTC (`timestamptz`). Daily summaries convert the requested `Asia/Kuala_Lumpur` calendar date into `[startOfDay, nextDayStart)` UTC instants.

## REST API Surface (`/api`)

| Method | Path | Purpose |
|---|---|---|
| `GET` / `POST` | `/customers` | List or create customers |
| `GET` | `/customers/{id}` | Fetch a customer by ID |
| `GET` | `/customers/search?name=` | Case-insensitive search by customer name |
| `GET` / `POST` | `/products` | List or create products |
| `GET` / `PUT` | `/products/{id}` | Fetch or update a product |
| `POST` | `/orders` | Create a `DRAFT` order with line items |
| `GET` | `/orders` | List orders (filters: `status`, `customerId`, `from`, `to`) |
| `GET` | `/orders/{id}` | Fetch order detail with items and payments |
| `GET` | `/orders/{id}/receipt` | Plain-text MYR receipt |
| `POST` | `/orders/{id}/place` | Reserve stock and move `DRAFT -> PLACED` |
| `POST` | `/orders/{id}/pay` | Attempt payment via `PaymentGateway` |
| `POST` | `/orders/{id}/cancel` | Cancel `DRAFT` or `PLACED` order |
| `GET` | `/orders/summary?date=YYYY-MM-DD` | Daily count, total, and status breakdown in MYT |

## Frontend Architecture

- `src/api/types.ts` & `src/api/client.ts`: typed `fetch` wrapper reading `VITE_API_BASE_URL` and normalizing RFC 9457 error responses into `ApiError`.
- `src/utils/format.ts`: MYR currency formatting and UTC ↔ `Asia/Kuala_Lumpur` date conversion.
- `src/pages/`: `OrdersPage`, `OrderDetailPage`, `NewOrderPage`, and `ProductsPage`.
- `src/components/StatusBadge.tsx`: shared badge rendering for order, payment, and product statuses.

## CI, Containers & Tooling

- `.github/workflows/ci.yml`: runs backend `./mvnw -B verify` (Java 21, Testcontainers PostgreSQL 17, Spotless check) and frontend `npm ci`, `lint`, `test`, and `build` (Node 22).
- `.github/workflows/sonar.yml`: manual-only (`workflow_dispatch`) SonarCloud workflow using `sonar-project.properties` placeholders.
- `.github/dependabot.yml`: weekly dependency checks for Maven, npm, and GitHub Actions.
- `docker-compose.yml`: default `db` service (`postgres:17` on port `5433`), plus `backend` and `frontend` under `--profile full` built via multi-stage Dockerfiles (`frontend` served by nginx with SPA fallback routing).
