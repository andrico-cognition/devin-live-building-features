package com.cognition.ordersdesk.orders;

import com.cognition.ordersdesk.pricing.ShippingMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String customerEmail,
        OrderStatus status,
        ShippingMethod shippingMethod,
        List<Line> lines,
        BigDecimal subtotal,
        String discountCode,
        BigDecimal discount,
        BigDecimal shipping,
        BigDecimal total,
        Instant placedAt) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerEmail(),
                order.getStatus(),
                order.getShippingMethod(),
                order.getLines().stream()
                        .map(l -> new Line(l.getSku(), l.getName(), l.getUnitPrice(), l.getQuantity(), l.getLineTotal()))
                        .toList(),
                order.getSubtotal(),
                order.getDiscountCode(),
                order.getDiscount(),
                order.getShipping(),
                order.getTotal(),
                order.getPlacedAt());
    }

    public record Line(String sku, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
    }
}
