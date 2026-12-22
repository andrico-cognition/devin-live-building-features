package com.cognition.ordersdesk.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DiscountCodeTest {

    private final DiscountCode spring = new DiscountCode("SPRING15", DiscountType.PERCENT, new BigDecimal("15"),
            LocalDate.parse("2026-03-01"), LocalDate.parse("2026-05-31"));

    @Test
    void aCodeIsValidOnItsFirstAndLastDay() {
        assertThat(spring.isValidOn(LocalDate.parse("2026-03-01"))).isTrue();
        assertThat(spring.isValidOn(LocalDate.parse("2026-05-31"))).isTrue();
    }

    @Test
    void aCodeIsNotValidBeforeItStartsOrAfterItEnds() {
        assertThat(spring.isValidOn(LocalDate.parse("2026-02-28"))).isFalse();
        assertThat(spring.isValidOn(LocalDate.parse("2026-06-01"))).isFalse();
    }

    @Test
    void aCodeWithNoDatesIsAlwaysValid() {
        DiscountCode welcome = new DiscountCode("WELCOME10", DiscountType.PERCENT, new BigDecimal("10"), null, null);

        assertThat(welcome.isValidOn(LocalDate.parse("1999-01-01"))).isTrue();
        assertThat(welcome.isValidOn(LocalDate.parse("2099-12-31"))).isTrue();
    }

    @Test
    void codesAreNormalisedToUpperCaseWithoutSurroundingSpaces() {
        assertThat(DiscountCode.normalise(" welcome10 ")).isEqualTo("WELCOME10");
        assertThat(new DiscountCode(" save5 ", DiscountType.FIXED, new BigDecimal("5"), null, null).getCode())
                .isEqualTo("SAVE5");
    }

    @Test
    void nonBreakingSpacesAroundAPastedCodeAreRemoved() {
        assertThat(DiscountCode.normalise("\u00A0welcome10\u00A0")).isEqualTo("WELCOME10");
        assertThat(DiscountCode.normalise(" \u00A0\tsave5\u202F ")).isEqualTo("SAVE5");
        assertThat(DiscountCode.normalise("\u00A0")).isEmpty();
    }

    @Test
    void aVeryLongRunOfSpacesInsideACodeIsNormalisedQuickly() {
        String spaces = " ".repeat(200_000);

        assertThat(org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
                () -> DiscountCode.normalise(" a" + spaces + "b "))).isEqualTo("A" + spaces + "B");
    }
}
