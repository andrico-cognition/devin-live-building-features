package com.cognition.ordersdesk.pricing;

import com.cognition.ordersdesk.config.PricingProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;

/** All price arithmetic lives here. Amounts are BigDecimal, scale 2, rounded HALF_UP. */
@Service
public class PricingService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final PricingProperties pricing;

    public PricingService(PricingProperties pricing) {
        this.pricing = pricing;
    }

    public PriceSummary price(List<PricedLine> lines, ShippingMethod shippingMethod) {
        return price(lines, shippingMethod, null);
    }

    /**
     * Prices an order with an optional discount code. The discount comes off the goods, not the
     * shipping, and free shipping is judged on the subtotal before the discount.
     */
    public PriceSummary price(List<PricedLine> lines, ShippingMethod shippingMethod, DiscountCode discountCode) {
        BigDecimal subtotal = lines.stream()
                .map(PricedLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = discountFor(subtotal, discountCode);
        BigDecimal shipping = shippingFor(subtotal, shippingMethod);
        return new PriceSummary(money(subtotal), discountCode == null ? null : discountCode.getCode(),
                discount, money(shipping), money(subtotal.subtract(discount).add(shipping)));
    }

    /** A percentage or a fixed amount off the subtotal, never more than the subtotal. */
    private BigDecimal discountFor(BigDecimal subtotal, DiscountCode discountCode) {
        if (discountCode == null) {
            return money(BigDecimal.ZERO);
        }
        BigDecimal discount = switch (discountCode.getType()) {
            case PERCENT -> subtotal.multiply(discountCode.getAmount()).divide(HUNDRED);
            case FIXED -> discountCode.getAmount();
        };
        return money(discount.min(subtotal));
    }

    /** Standard shipping is free once the subtotal reaches the threshold. Express is never free. */
    private BigDecimal shippingFor(BigDecimal subtotal, ShippingMethod method) {
        if (method == ShippingMethod.EXPRESS) {
            return pricing.expressShipping();
        }
        if (subtotal.compareTo(pricing.freeShippingThreshold()) >= 0) {
            return BigDecimal.ZERO;
        }
        return pricing.standardShipping();
    }

    public static BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public record PricedLine(BigDecimal unitPrice, int quantity) {

        public BigDecimal lineTotal() {
            return money(unitPrice.multiply(BigDecimal.valueOf(quantity)));
        }
    }
}
