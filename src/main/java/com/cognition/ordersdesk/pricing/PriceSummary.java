package com.cognition.ordersdesk.pricing;

import java.math.BigDecimal;

public record PriceSummary(BigDecimal subtotal, BigDecimal shipping, BigDecimal total) {
}
