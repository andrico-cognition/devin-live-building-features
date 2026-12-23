# DEVINLIVE-2: Cancel an order

**Type:** Feature · **Priority:** Medium · **Used in:** practice (feature flag)

## Why

When a customer changes their mind straight after ordering, staff have to ask an
engineer to remove the order. They should be able to cancel it themselves.

## What

Let staff cancel a recently placed order from the order page. Ship it behind a feature
flag that is off by default, so it can be switched on per environment once the warehouse
team is ready.

## Acceptance criteria

1. A new flag `features.order-cancellation` exists and is off by default.
2. With the flag on, `POST /api/orders/{id}/cancel` changes a `PLACED` order to
   `CANCELLED` and returns the order.
3. Cancelling puts every item in the order back into stock.
4. An order can only be cancelled within 30 minutes of being placed. After that the
   request is rejected with HTTP 422 and error code `CANCELLATION_WINDOW_CLOSED`.
5. Cancelling an order that is already cancelled is rejected with HTTP 422 and error
   code `ORDER_ALREADY_CANCELLED`. Stock is not added twice.
6. With the flag off, the endpoint answers HTTP 404 and the page shows no cancel control.
7. With the flag on, each `placed` row in "Recent orders" has a Cancel button, and the
   row shows `cancelled` afterwards.
8. `README.md` documents the endpoint and the flag.

## Notes

- `features.express-shipping` is the existing flag to copy, including how it is tested.
