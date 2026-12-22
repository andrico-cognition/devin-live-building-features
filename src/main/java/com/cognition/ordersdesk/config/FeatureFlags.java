package com.cognition.ordersdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Feature flags, bound from {@code features.*} in application.properties.
 * New flags default to off and are exposed to the page through /api/config.
 */
@ConfigurationProperties(prefix = "features")
public record FeatureFlags(@DefaultValue("false") boolean expressShipping) {
}
