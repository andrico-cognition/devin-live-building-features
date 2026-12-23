package com.cognition.ordersdesk.pricing;

import java.math.BigDecimal;

public record PriceSummary(BigDecimal subtotal, String discountCode, BigDecimal discount, BigDecimal shipping,
        BigDecimal total) {
}
