package com.cognition.ordersdesk.pricing;

import java.math.BigDecimal;

/** discountCode is null and discount is 0.00 when the order has no discount code. */
public record PriceSummary(BigDecimal subtotal, String discountCode, BigDecimal discount, BigDecimal shipping,
        BigDecimal total) {
}
