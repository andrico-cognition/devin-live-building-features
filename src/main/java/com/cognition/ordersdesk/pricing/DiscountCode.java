package com.cognition.ordersdesk.pricing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "discount_codes")
public class DiscountCode {

    @Id
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType type;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    protected DiscountCode() {
    }

    public DiscountCode(String code, DiscountType type, BigDecimal amount, LocalDate validFrom, LocalDate validTo) {
        this.code = code;
        this.type = type;
        this.amount = amount;
        this.validFrom = validFrom;
        this.validTo = validTo;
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
