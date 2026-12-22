package com.cognition.ordersdesk.config;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the order page which optional features are switched on. */
@RestController
public class ConfigController {

    private final FeatureFlags flags;
    private final PricingProperties pricing;

    public ConfigController(FeatureFlags flags, PricingProperties pricing) {
        this.flags = flags;
        this.pricing = pricing;
    }

    @GetMapping("/api/config")
    public ConfigResponse config() {
        return new ConfigResponse(flags, pricing);
    }

    public record ConfigResponse(FeatureFlags features, PricingProperties pricing) {
    }
}
