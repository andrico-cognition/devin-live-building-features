# DEVINLIVE-3: Delivery instructions

**Type:** Feature · **Priority:** Medium · **Used in:** practice (schema change)

## Why

Customers often give staff a note for the courier ("leave with the neighbour at 12").
There is nowhere to record it, so it gets lost.

## What

Let staff add optional delivery instructions when placing an order, store them with the
order, and show them wherever the order is shown.

## Acceptance criteria

1. `POST /api/orders` accepts an optional `deliveryInstructions` text field.
2. The text is stored with the order in a new column added by a new Flyway migration.
   Existing migrations are not edited.
3. Text longer than 200 characters is rejected with HTTP 400 and error code `VALIDATION_FAILED`.
4. Surrounding spaces are removed. Text that is empty after that is stored as no instructions.
5. `GET /api/orders/{id}` and `GET /api/orders` return `deliveryInstructions`.
6. The order page has a delivery instructions field with a visible 200-character limit,
   and "Recent orders" shows the instructions for orders that have them.
7. `README.md` documents the new field.
