package com.cognition.ordersdesk.pricing;

import java.math.BigDecimal;

/** The total is subtotal minus discount plus shipping. discountCode is null when no code was used. */
public record PriceSummary(BigDecimal subtotal, String discountCode, BigDecimal discount, BigDecimal shipping,
        BigDecimal total) {
}
