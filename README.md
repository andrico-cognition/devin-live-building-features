# Orders Desk

Demo repo for the Devin Live session **Building features with Devin**.

Orders Desk is a Java and Spring Boot service with a React front end. Support staff use
it to place orders for customers. It is deliberately small, but it has the parts a real
service has: an API, business rules, a database with migrations, a feature flag, a React
page, tests on both sides, and a CI pipeline with a coverage threshold.

**Following the session, or trying it yourself? Start with [DEMO_GUIDE.md](DEMO_GUIDE.md).**

## Run it

You need Java 17 and Node 20 or later.

```bash
./verify.sh               # every check CI runs: tests and coverage, backend and frontend
```

Start the API and the page in two terminals:

```bash
./mvnw spring-boot:run            # API on http://localhost:8080
cd frontend && npm ci && npm run dev   # page on http://localhost:5173
```

Then open <http://localhost:5173>. The database is in-memory, so restarting the API
resets products, stock and orders.

## Checks

CI (`.github/workflows/ci.yml`) runs on every pull request and must pass before merge:

| Job | What it checks |
|-----|----------------|
| Backend | Build, all JUnit tests, at least 80% line coverage (JaCoCo) |
| Frontend | All page tests, at least 80% line coverage (Vitest), production build |

`./verify.sh` runs the same checks on your machine.

## The tickets

| Ticket | Feature | What it exercises |
|--------|---------|-------------------|
| [ORD-101](docs/tickets/ORD-101.md) | Discount codes at checkout | Cross-stack: React page, API, pricing rules, data |
| [ORD-102](docs/tickets/ORD-102.md) | Cancel an order | Shipping behaviour behind a feature flag |
| [ORD-103](docs/tickets/ORD-103.md) | Delivery instructions | A feature that needs a schema migration |

None of them is built on `main`. That is the point.

## API

| Method and path | What it does |
|-----------------|--------------|
| `GET /api/products` | Products with price and stock |
| `GET /api/config` | Feature flags and shipping prices for the page |
| `POST /api/orders` | Place an order |
| `GET /api/orders/{id}` | One order |
| `GET /api/orders` | The 20 most recent orders |

Place an order:

```bash
curl -s -X POST localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{
        "customerEmail": "sam@example.com",
        "shippingMethod": "STANDARD",
        "discountCode": "WELCOME10",
        "lines": [{"sku": "MUG-001", "quantity": 2}]
      }'
```

```json
{
  "id": 1,
  "customerEmail": "sam@example.com",
  "status": "PLACED",
  "shippingMethod": "STANDARD",
  "lines": [
    {"sku": "MUG-001", "name": "Stoneware mug", "unitPrice": 12.50, "quantity": 2, "lineTotal": 25.00}
  ],
  "subtotal": 25.00,
  "discountCode": "WELCOME10",
  "discount": 2.50,
  "shipping": 4.99,
  "total": 27.49,
  "placedAt": "2026-03-10T09:30:00Z"
}
```

`discountCode` is optional, and an order takes one code. Letter case and surrounding spaces
do not matter: `" welcome10 "` is `WELCOME10`. A percentage code takes that percentage off
the subtotal and a fixed-amount code takes that amount off, never more than the subtotal.
The discount applies to goods, not to shipping, and `total` is `subtotal - discount + shipping`.
Without a code, `discountCode` is `null` and `discount` is `0.00`. `GET /api/orders/{id}`
returns the same figures. Codes are rows in the `discount_codes` table, each with optional
first and last valid dates (inclusive, UTC).

`shippingMethod` is `STANDARD` or `EXPRESS`. Standard shipping is £4.99 and free once the
subtotal reaches £50.00, judged before any discount. Express is £9.99 and is only offered while the
`features.express-shipping` flag is on.

Errors are always `{"code": "...", "message": "..."}`:

| Status | Code | When |
|--------|------|------|
| 400 | `VALIDATION_FAILED` | A required field is missing or malformed |
| 404 | `ORDER_NOT_FOUND` | No order with that id |
| 422 | `UNKNOWN_PRODUCT` | A SKU does not exist |
| 422 | `OUT_OF_STOCK` | Not enough stock for a line |
| 422 | `SHIPPING_METHOD_UNAVAILABLE` | Express requested while its flag is off |
| 422 | `DISCOUNT_CODE_INVALID` | The discount code does not exist or is outside its valid dates |

## Conventions

See [AGENTS.md](AGENTS.md).
