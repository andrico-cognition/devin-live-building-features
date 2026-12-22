package com.cognition.ordersdesk.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pricing")
public record PricingProperties(
        BigDecimal standardShipping,
        BigDecimal expressShipping,
        BigDecimal freeShippingThreshold) {
}
