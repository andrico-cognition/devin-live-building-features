package com.cognition.ordersdesk.pricing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

@Entity
@Table(name = "discount_codes")
public class DiscountCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType type;

    /** A percentage for PERCENT, an amount of money for FIXED. */
    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    protected DiscountCode() {
    }

    public DiscountCode(String code, DiscountType type, BigDecimal amount, LocalDate validFrom, LocalDate validTo) {
        this.code = normalise(code);
        this.type = type;
        this.amount = amount;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /** Codes are stored in upper case and matched regardless of case and surrounding spaces. */
    public static String normalise(String code) {
        int start = 0;
        int end = code.length();
        while (start < end && isSpace(code.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(code.charAt(end - 1))) {
            end--;
        }
        return code.substring(start, end).toUpperCase(Locale.ROOT);
    }

    /** Whitespace and Unicode space separators, such as the non-breaking space a paste can carry. */
    private static boolean isSpace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    /** Both dates are inclusive. A missing date means no limit on that side. */
    public boolean isValidOn(LocalDate date) {
        return (validFrom == null || !date.isBefore(validFrom)) && (validTo == null || !date.isAfter(validTo));
    }

    public String getCode() {
        return code;
    }

    public DiscountType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
