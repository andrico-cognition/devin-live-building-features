package com.cognition.ordersdesk.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import com.cognition.ordersdesk.config.PricingProperties;
import com.cognition.ordersdesk.pricing.PricingService.PricedLine;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private final PricingService pricing = new PricingService(
            new PricingProperties(new BigDecimal("4.99"), new BigDecimal("9.99"), new BigDecimal("50.00")));

    @Test
    void addsLineTotalsAndStandardShipping() {
        PriceSummary price = pricing.price(
                List.of(line("12.50", 2), line("8.75", 1)), ShippingMethod.STANDARD);

        assertThat(price.subtotal()).isEqualByComparingTo("33.75");
        assertThat(price.shipping()).isEqualByComparingTo("4.99");
        assertThat(price.total()).isEqualByComparingTo("38.74");
    }

    @Test
    void standardShippingIsFreeAtTheThreshold() {
        PriceSummary price = pricing.price(List.of(line("12.50", 4)), ShippingMethod.STANDARD);

        assertThat(price.subtotal()).isEqualByComparingTo("50.00");
        assertThat(price.shipping()).isEqualByComparingTo("0.00");
        assertThat(price.total()).isEqualByComparingTo("50.00");
    }

    @Test
    void standardShippingIsChargedJustBelowTheThreshold() {
        PriceSummary price = pricing.price(List.of(line("49.99", 1)), ShippingMethod.STANDARD);

        assertThat(price.shipping()).isEqualByComparingTo("4.99");
        assertThat(price.total()).isEqualByComparingTo("54.98");
    }

    @Test
    void expressShippingIsNeverFree() {
        PriceSummary price = pricing.price(List.of(line("64.00", 1)), ShippingMethod.EXPRESS);

        assertThat(price.shipping()).isEqualByComparingTo("9.99");
        assertThat(price.total()).isEqualByComparingTo("73.99");
    }

    @Test
    void amountsAlwaysHaveTwoDecimalPlaces() {
        PriceSummary price = pricing.price(List.of(line("4.2", 3)), ShippingMethod.STANDARD);

        assertThat(price.subtotal().scale()).isEqualTo(2);
        assertThat(price.total().scale()).isEqualTo(2);
    }

    @Test
    void aPercentageCodeTakesThatPercentageOffTheSubtotal() {
        PriceSummary price = pricing.price(
                List.of(line("12.50", 2), line("8.75", 1)), ShippingMethod.STANDARD, percent("10"));

        assertThat(price.subtotal()).isEqualByComparingTo("33.75");
        assertThat(price.discountCode()).isEqualTo("TEST");
        assertThat(price.discount()).isEqualByComparingTo("3.38");
        assertThat(price.shipping()).isEqualByComparingTo("4.99");
        assertThat(price.total()).isEqualByComparingTo("35.36");
    }

    @Test
    void aFixedCodeTakesThatAmountOffTheSubtotal() {
        PriceSummary price = pricing.price(List.of(line("12.50", 2)), ShippingMethod.STANDARD, fixed("5.00"));

        assertThat(price.discount()).isEqualByComparingTo("5.00");
        assertThat(price.total()).isEqualByComparingTo("24.99");
    }

    @Test
    void theDiscountIsNeverMoreThanTheSubtotal() {
        PriceSummary price = pricing.price(List.of(line("4.20", 1)), ShippingMethod.STANDARD, fixed("5.00"));

        assertThat(price.discount()).isEqualByComparingTo("4.20");
        assertThat(price.total()).isEqualByComparingTo("4.99");
    }

    @Test
    void theDiscountDoesNotChangeShipping() {
        PriceSummary price = pricing.price(List.of(line("12.50", 4)), ShippingMethod.STANDARD, percent("10"));

        assertThat(price.shipping()).isEqualByComparingTo("0.00");
        assertThat(price.total()).isEqualByComparingTo("45.00");

        PriceSummary express = pricing.price(List.of(line("64.00", 1)), ShippingMethod.EXPRESS, percent("100"));

        assertThat(express.discount()).isEqualByComparingTo("64.00");
        assertThat(express.total()).isEqualByComparingTo("9.99");
    }

    @Test
    void withoutACodeThereIsNoDiscount() {
        PriceSummary price = pricing.price(List.of(line("12.50", 2)), ShippingMethod.STANDARD);

        assertThat(price.discountCode()).isNull();
        assertThat(price.discount()).isEqualByComparingTo("0.00");
        assertThat(price.discount().scale()).isEqualTo(2);
        assertThat(price.total()).isEqualByComparingTo("29.99");
    }

    private static DiscountCode percent(String amount) {
        return new DiscountCode("TEST", DiscountKind.PERCENT, new BigDecimal(amount), null, null);
    }

    private static DiscountCode fixed(String amount) {
        return new DiscountCode("TEST", DiscountKind.FIXED, new BigDecimal(amount), null, null);
    }

    private static PricedLine line(String unitPrice, int quantity) {
        return new PricedLine(new BigDecimal(unitPrice), quantity);
    }
}
