package com.cognition.ordersdesk.orders;

import com.cognition.ordersdesk.pricing.PriceSummary;
import com.cognition.ordersdesk.pricing.ShippingMethod;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_email", nullable = false)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "shipping_method", nullable = false)
    private ShippingMethod shippingMethod;

    @Column(nullable = false)
    private BigDecimal subtotal;

    @Column(name = "discount_code")
    private String discountCode;

    @Column(nullable = false)
    private BigDecimal discount;

    @Column(nullable = false)
    private BigDecimal shipping;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id", nullable = false)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
    }

    public Order(String customerEmail, ShippingMethod shippingMethod, List<OrderLine> lines,
            PriceSummary price, Instant placedAt) {
        this.customerEmail = customerEmail;
        this.status = OrderStatus.PLACED;
        this.shippingMethod = shippingMethod;
        this.lines.addAll(lines);
        this.subtotal = price.subtotal();
        this.discountCode = price.discountCode();
        this.discount = price.discount();
        this.shipping = price.shipping();
        this.total = price.total();
        this.placedAt = placedAt;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public ShippingMethod getShippingMethod() {
        return shippingMethod;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public String getDiscountCode() {
        return discountCode;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public BigDecimal getShipping() {
        return shipping;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public List<OrderLine> getLines() {
        return lines;
    }
}
