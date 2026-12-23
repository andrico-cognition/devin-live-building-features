package com.cognition.ordersdesk.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DiscountCodeTest {

    private static final LocalDate FROM = LocalDate.of(2026, 3, 1);
    private static final LocalDate UNTIL = LocalDate.of(2026, 5, 31);

    @Test
    void aCodeIsValidOnItsFirstAndLastDay() {
        DiscountCode code = code(FROM, UNTIL);

        assertThat(code.isValidOn(FROM)).isTrue();
        assertThat(code.isValidOn(UNTIL)).isTrue();
    }

    @Test
    void aCodeIsNotValidBeforeItStartsOrAfterItEnds() {
        DiscountCode code = code(FROM, UNTIL);

        assertThat(code.isValidOn(FROM.minusDays(1))).isFalse();
        assertThat(code.isValidOn(UNTIL.plusDays(1))).isFalse();
    }

    @Test
    void aCodeWithoutDatesIsAlwaysValid() {
        assertThat(code(null, null).isValidOn(LocalDate.of(2031, 1, 1))).isTrue();
    }

    private static DiscountCode code(LocalDate from, LocalDate until) {
        return new DiscountCode("TEST", DiscountKind.PERCENT, new BigDecimal("10"), from, until);
    }
}
