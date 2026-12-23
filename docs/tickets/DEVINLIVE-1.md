# DEVINLIVE-1: Discount codes at checkout

**Type:** Feature · **Priority:** High · **Used in:** the live demo

## Why

Support staff place orders for customers by phone. Marketing sends customers discount
codes, and today staff have no way to apply one. They take the order at full price and
refund the difference by hand.

## What

Let a discount code be entered on the order page and applied when the order is placed.

Marketing wants two kinds of code to start with:

| Code        | Effect            | Valid                      |
|-------------|-------------------|----------------------------|
| `WELCOME10` | 10% off           | always                     |
| `SAVE5`     | £5.00 off         | always                     |
| `SPRING15`  | 15% off           | 1 March to 31 May 2026     |

Codes are data, not code: marketing will add more later without a release.

## Acceptance criteria

1. `POST /api/orders` accepts an optional `discountCode`. Leaving it out behaves exactly as today.
2. The order response shows `subtotal`, `discountCode`, `discount`, `shipping` and `total`.
   The same figures are stored with the order and returned by `GET /api/orders/{id}`.
3. A percentage code takes that percentage off the subtotal. A fixed-amount code takes
   that amount off the subtotal. The discount is never more than the subtotal.
4. A code that does not exist, or is outside its valid dates, rejects the order with
   HTTP 422 and error code `DISCOUNT_CODE_INVALID`. No order is created and no stock is taken.
5. Codes work regardless of letter case and surrounding spaces: ` welcome10 ` is `WELCOME10`.
6. The order page has a discount code field. The "Order placed" summary shows the
   discount as its own line, and an invalid code shows the error message on the page.
7. Every new rule is covered by a test, and CI passes with coverage at or above the
   existing thresholds on both the backend and the frontend.
8. `README.md` documents the new request field and response fields with an example.

## Notes

- The discount applies to goods, not to shipping.
- Valid dates are inclusive and judged in UTC.
- A blank discount code means no code.
- Tests freeze time at 10 March 2026 (`TestClockConfig`), inside the `SPRING15` dates.
  A test for an expired code needs its own code.
