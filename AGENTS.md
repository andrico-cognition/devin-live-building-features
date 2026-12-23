# AGENTS.md

Guidance for AI agents (and people) changing this repo.

## What this is

Orders Desk is a Spring Boot service with a React front end. Support staff use it to
place orders for customers. It is the demo app for the Devin Live "Building features" session.

## Commands

| Task                               | Command                                        |
|------------------------------------|------------------------------------------------|
| Run every check CI runs            | `./verify.sh`                                  |
| Backend build, tests and coverage  | `./mvnw -B verify`                             |
| One backend test class             | `./mvnw -B test -Dtest=OrderApiTest`           |
| Frontend tests and coverage        | `cd frontend && npm test`                      |
| Run the API on port 8080           | `./mvnw spring-boot:run`                       |
| Run the page on port 5173          | `cd frontend && npm run dev` (proxies `/api` to 8080) |

`./verify.sh` must pass before you open a pull request. It runs the same checks as CI
(`.github/workflows/ci.yml`): backend and frontend tests, and at least 80% line coverage
on each side. Do not lower a threshold or exclude code to make it pass.

Java 17 and Node 20 or later. No other setup: the database is in-memory H2 and is rebuilt
from the migrations on every start.

## Layout

```
src/main/java/com/cognition/ordersdesk/
  catalog/   products and GET /api/products
  orders/    placing and reading orders, POST and GET /api/orders
  pricing/   all price arithmetic (PricingService)
  config/    Clock, feature flags, pricing settings, GET /api/config
  web/       ApiException and the JSON error format
src/main/resources/
  db/migration/   Flyway migrations (schema and seed data)
frontend/src/
  App.jsx         loads data and holds page state
  api.js          every call to the API
  components/     OrderForm, OrderConfirmation, RecentOrders
  format.js       display helpers such as money()
  App.test.jsx    page tests (Vitest and Testing Library)
docs/tickets/     the feature tickets
```

## Conventions

- **Money** is `BigDecimal`, never `double`. Round with `PricingService.money(...)`
  (scale 2, HALF_UP). All price arithmetic belongs in `PricingService`; the page never
  calculates money.
- **Time** comes from the injected `java.time.Clock`. Do not call `Instant.now()` or
  `LocalDate.now()` without it. Tests freeze time with `TestClockConfig`.
- **Errors** the caller can act on are thrown as `ApiException` with a stable
  `UPPER_SNAKE_CASE` code. Business-rule failures are HTTP 422, bad input is 400.
  A rejected order must leave stock and orders unchanged.
- **Schema changes** are a new `V<n>__description.sql` file in `db/migration`. Never
  edit a migration that already exists. Hibernate validates the schema on start.
- **Feature flags** are fields on `FeatureFlags`, bound from `features.*`, default off,
  and exposed to the page through `GET /api/config`. Copy `expressShipping`.
- **API shapes** are Java records (`CreateOrderRequest`, `OrderResponse`). Entities are
  never returned from controllers.
- **The page** is React function components with hooks, in plain JavaScript. All calls
  to the API go through `frontend/src/api.js`. Show the API's own error `message` to the
  user. No new dependencies without saying why in the pull request.

## Tests

- Pricing rules: plain unit tests like `PricingServiceTest`.
- API behaviour: `@SpringBootTest` with MockMvc like `OrderApiTest`. Tests run against
  the real migrations and seed data and roll back after each test.
- A flag state other than the default gets its own class, like `ExpressShippingFlagTest`.
- The page: tests in `App.test.jsx` render the whole page against a faked API and act as
  a user would (type, click, read the screen). Find elements by label, role or text.
- Name tests as sentences describing behaviour. Every acceptance criterion in a ticket
  should map to at least one test.

## Pull requests

- One ticket per pull request. Put the ticket ID in the title.
- In the description, list each acceptance criterion with the test that covers it.
- Update `README.md` when the API changes.
- Commit in review order, one commit per layer: migration, backend with tests, page with
  tests, README. A reviewer should be able to read the change one commit at a time.
- If the change touches the page, start the app, use the feature in the browser and record
  it. Attach the recording and screenshots to the pull request itself. A link to a session
  is not enough: reviewers may not have access to it.
