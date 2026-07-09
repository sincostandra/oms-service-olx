# Order Service

A small REST API for a simple e-commerce order lifecycle: create, read, update,
delete orders and drive them through a constrained status flow. Built with a focus
on structure, correctness, and tested failure paths rather than feature volume.

## Tech stack (exact versions)

| Component            | Version                    |
|----------------------|----------------------------|
| Java                 | 21 (LTS)                   |
| Spring Boot          | 3.5.3                      |
| Spring Data JPA / Hibernate | 6.6.x               |
| Database             | H2 2.3.x (in-memory)       |
| API docs             | springdoc-openapi 2.8.9    |
| Build tool           | Maven (wrapper included)   |

Persistence is H2 in-memory: zero setup, and state lives for the life of the
process. Swap in a real database by changing `application.yml` only.

## Build, run, test

All commands use the bundled Maven wrapper; no local Maven needed.

```bash
# Run the full test suite (single command)
./mvnw test

# Run the service (http://localhost:8080)
./mvnw spring-boot:run
```

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:orders`, user `sa`, no password)

## API

| Method & path                     | Purpose                                        | Success |
|-----------------------------------|------------------------------------------------|---------|
| `POST /api/orders`                | Create an order (server computes total)        | 201     |
| `GET /api/orders/{id}`            | Fetch one order                                | 200     |
| `GET /api/orders`                 | List orders, paginated + sortable              | 200     |
| `PUT /api/orders/{id}`           | Edit customer name / items                     | 200     |
| `POST /api/orders/{id}/status`   | Drive the lifecycle                            | 200     |
| `DELETE /api/orders/{id}`        | Hard-delete an order                           | 204     |

List sorting: `GET /api/orders?sort=newest|highest_total|oldest_unpaid&page=0&size=20`
(defaults: `newest`, page 0, size 20).

Status codes: `201` create, `200` read/update/status, `204` delete, `400`
validation / bad input, `404` unknown id, `409` illegal transition or editing
items after PAID, `500` unexpected (generic body, no internal detail).

### Example: exercise the API

```bash
# Create -> 201, status CREATED, totalAmount computed server-side (3*0.50 + 1*2.20 = 3.70)
curl -s -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Alice","items":[
        {"productName":"Apple","quantity":3,"unitPrice":0.50},
        {"productName":"Bread","quantity":1,"unitPrice":2.20}]}'

# Fetch by id
curl -s http://localhost:8080/api/orders/{id}

# Illegal transition: a CREATED order cannot ship before it is PAID -> 409
curl -s -X POST http://localhost:8080/api/orders/{id}/status \
  -H 'Content-Type: application/json' -d '{"status":"SHIPPED"}'

# Cancel without a reason -> 400; with a reason -> 200
curl -s -X POST http://localhost:8080/api/orders/{id}/status \
  -H 'Content-Type: application/json' -d '{"status":"CANCELLED","reason":"out of stock"}'

# Sorted list
curl -s 'http://localhost:8080/api/orders?sort=highest_total'
```

## Design decisions

**`totalAmount` is server-owned, never trusted from the client.**
`total = sum(quantity * unitPrice)`, `BigDecimal` at scale 2, `RoundingMode.HALF_UP`,
recomputed on every create and item edit. A single implicit currency is assumed.

**Server-managed fields are absent from request bodies, and injecting them is rejected.**
`orderId`, `status`, `totalAmount`, `createdAt`, `updatedAt` do not appear in any
request DTO. Jackson runs with `fail-on-unknown-properties: true`, so a request that
smuggles e.g. `"totalAmount": 0.01` returns `400` instead of being silently ignored.
This is the security posture: the client cannot set fields it does not own.

**Field edits and lifecycle changes are separate concerns.**
`PUT /api/orders/{id}` edits data (customer name, items). `POST /api/orders/{id}/status`
drives the state machine. Keeping them apart means each has one clear contract and one
set of rules.

**The status lifecycle is a guarded state machine.**
`CREATED -> PAID -> SHIPPED -> DELIVERED`, with `CANCELLED` reachable from any
non-terminal state; `DELIVERED` and `CANCELLED` are terminal. Each `OrderStatus`
declares its own legal successors, so the transition graph lives in one place. An
illegal transition returns `409`. Data requirements per transition (e.g. cancel needs
a reason) are expressed as `TransitionRule` beans collected into a registry: **adding a
guarded transition means adding one bean, with no change to existing code.**

**Items are immutable once an order leaves `CREATED`.**
After `PAID`, `PUT` may still edit the customer name, but changing items returns `409`.
The comparison is scale-safe (`BigDecimal.compareTo`) and idempotent: re-submitting the
same items is a no-op, so editing the name while PAID is not blocked.

**List ordering is a strategy, not a switch.**
Each ordering rule (`newest`, `highest_total`, `oldest_unpaid`) is an
`OrderQueryStrategy` that produces a JPA `Specification` filter plus a `Sort`, resolved
from a bean-collected registry. **Adding a new ordering rule means adding one class**;
existing rules and the service are untouched. An unknown `sort` value returns `400`.

**Errors share one shape and leak nothing.**
Every error is `{ timestamp, status, error, message, path, fieldErrors? }` from a single
`@RestControllerAdvice`. Validation failures carry per-field messages; unexpected errors
are logged server-side and returned as a generic `500` with no stack trace, SQL, or class
names.

### How Part 2 shaped Part 1

The brief asks to read Part 2 first, and it changed Part 1's shape in two places:

- **Status was modeled as a state machine from the start**, not a plain setter. That is
  why `OrderStatus` owns its transitions and why lifecycle changes go through a dedicated
  endpoint rather than a general `PUT` — Part 2's "reject illegal transitions cleanly" and
  "cancel needs a reason" then dropped in as rules, not rewrites.
- **Listing was built on `JpaSpecificationExecutor` immediately**, so Part 2's
  "extensible multi-rule ordering" is a registry of strategies rather than a growing
  `if/else` in the controller.

### What I would improve given more time

- **Optimistic locking** (`@Version`) to make concurrent status changes safe.
- **A real database + migrations** (PostgreSQL + Flyway) instead of in-memory H2.
- **Auditing** via Spring Data `@CreatedDate` / `@LastModifiedDate` instead of manual
  `@PrePersist` / `@PreUpdate`.
- **Richer money handling** (explicit currency, a `Money` type).
- **Authentication / authorization** (Spring Security) if the Security dimension were
  taken further.
