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

/** A discount code. Codes are rows, so marketing can add one without a release. */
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
    private DiscountKind kind;

    /** A percentage for PERCENT, pounds for FIXED. */
    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    protected DiscountCode() {
    }

    public DiscountCode(String code, DiscountKind kind, BigDecimal amount, LocalDate validFrom,
            LocalDate validUntil) {
        this.code = code;
        this.kind = kind;
        this.amount = amount;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
    }

    /** Both dates are inclusive. A missing date means no limit on that side. */
    public boolean isValidOn(LocalDate date) {
        return (validFrom == null || !date.isBefore(validFrom))
                && (validUntil == null || !date.isAfter(validUntil));
    }

    public String getCode() {
        return code;
    }

    public DiscountKind getKind() {
        return kind;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
