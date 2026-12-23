package com.cognition.ordersdesk.orders;

import com.cognition.ordersdesk.pricing.ShippingMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CreateOrderRequest(
        @NotBlank @Email String customerEmail,
        @NotNull ShippingMethod shippingMethod,
        @NotEmpty @Valid List<Line> lines,
        String discountCode) {

    public record Line(@NotBlank String sku, @Min(1) int quantity) {
    }
}
