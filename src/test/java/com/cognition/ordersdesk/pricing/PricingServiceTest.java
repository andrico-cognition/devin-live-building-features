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
    void anOrderWithNoDiscountCodeHasAZeroDiscount() {
        PriceSummary price = pricing.price(List.of(line("12.50", 2)), ShippingMethod.STANDARD, null);

        assertThat(price.discountCode()).isNull();
        assertThat(price.discount()).isEqualByComparingTo("0.00");
        assertThat(price.discount().scale()).isEqualTo(2);
        assertThat(price.total()).isEqualByComparingTo("29.99");
    }

    @Test
    void aPercentageCodeTakesThatPercentageOffTheSubtotal() {
        PriceSummary price = pricing.price(List.of(line("12.50", 2)), ShippingMethod.STANDARD, percent("WELCOME10", "10"));

        assertThat(price.subtotal()).isEqualByComparingTo("25.00");
        assertThat(price.discountCode()).isEqualTo("WELCOME10");
        assertThat(price.discount()).isEqualByComparingTo("2.50");
        assertThat(price.shipping()).isEqualByComparingTo("4.99");
        assertThat(price.total()).isEqualByComparingTo("27.49");
    }

    @Test
    void aPercentageDiscountIsRoundedHalfUpToThePenny() {
        PriceSummary price = pricing.price(List.of(line("8.75", 1)), ShippingMethod.STANDARD, percent("SPRING15", "15"));

        // 15% of 8.75 is 1.3125
        assertThat(price.discount()).isEqualByComparingTo("1.31");
        assertThat(price.discount().scale()).isEqualTo(2);
        assertThat(price.total()).isEqualByComparingTo("12.43");
    }

    @Test
    void aFixedAmountCodeTakesThatAmountOffTheSubtotal() {
        PriceSummary price = pricing.price(List.of(line("12.50", 2)), ShippingMethod.STANDARD, fixed("SAVE5", "5.00"));

        assertThat(price.discount()).isEqualByComparingTo("5.00");
        assertThat(price.total()).isEqualByComparingTo("24.99");
    }

    @Test
    void theDiscountIsNeverMoreThanTheSubtotal() {
        PriceSummary price = pricing.price(List.of(line("4.20", 1)), ShippingMethod.STANDARD, fixed("SAVE5", "5.00"));

        assertThat(price.discount()).isEqualByComparingTo("4.20");
        assertThat(price.shipping()).isEqualByComparingTo("4.99");
        assertThat(price.total()).isEqualByComparingTo("4.99");
    }

    @Test
    void theDiscountAppliesToGoodsAndNotToShipping() {
        PriceSummary price = pricing.price(List.of(line("64.00", 1)), ShippingMethod.EXPRESS, percent("WELCOME10", "10"));

        assertThat(price.discount()).isEqualByComparingTo("6.40");
        assertThat(price.shipping()).isEqualByComparingTo("9.99");
        assertThat(price.total()).isEqualByComparingTo("67.59");
    }

    @Test
    void freeShippingIsJudgedOnTheSubtotalBeforeTheDiscount() {
        PriceSummary price = pricing.price(List.of(line("52.00", 1)), ShippingMethod.STANDARD, fixed("SAVE5", "5.00"));

        assertThat(price.subtotal()).isEqualByComparingTo("52.00");
        assertThat(price.discount()).isEqualByComparingTo("5.00");
        assertThat(price.shipping()).isEqualByComparingTo("0.00");
        assertThat(price.total()).isEqualByComparingTo("47.00");
    }

    private static DiscountCode percent(String code, String percentage) {
        return new DiscountCode(code, DiscountType.PERCENT, new BigDecimal(percentage), null, null);
    }

    private static DiscountCode fixed(String code, String amount) {
        return new DiscountCode(code, DiscountType.FIXED, new BigDecimal(amount), null, null);
    }

    private static PricedLine line(String unitPrice, int quantity) {
        return new PricedLine(new BigDecimal(unitPrice), quantity);
    }
}
