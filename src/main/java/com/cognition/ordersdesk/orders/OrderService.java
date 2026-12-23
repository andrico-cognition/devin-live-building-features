package com.cognition.ordersdesk.orders;

import com.cognition.ordersdesk.catalog.Product;
import com.cognition.ordersdesk.catalog.ProductRepository;
import com.cognition.ordersdesk.config.FeatureFlags;
import com.cognition.ordersdesk.pricing.DiscountCode;
import com.cognition.ordersdesk.pricing.DiscountCodeRepository;
import com.cognition.ordersdesk.pricing.PriceSummary;
import com.cognition.ordersdesk.pricing.PricingService;
import com.cognition.ordersdesk.pricing.PricingService.PricedLine;
import com.cognition.ordersdesk.pricing.ShippingMethod;
import com.cognition.ordersdesk.web.ApiException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final ProductRepository products;
    private final OrderRepository orders;
    private final DiscountCodeRepository discountCodes;
    private final PricingService pricing;
    private final FeatureFlags flags;
    private final Clock clock;

    public OrderService(ProductRepository products, OrderRepository orders, DiscountCodeRepository discountCodes,
            PricingService pricing, FeatureFlags flags, Clock clock) {
        this.products = products;
        this.orders = orders;
        this.discountCodes = discountCodes;
        this.pricing = pricing;
        this.flags = flags;
        this.clock = clock;
    }

    /** Places an order, or throws an ApiException and leaves stock and orders untouched. */
    @Transactional
    public Order place(CreateOrderRequest request) {
        if (request.shippingMethod() == ShippingMethod.EXPRESS && !flags.expressShipping()) {
            throw ApiException.unprocessable("SHIPPING_METHOD_UNAVAILABLE", "Express shipping is not available");
        }

        DiscountCode discountCode = discountCodeFor(request.discountCode());

        List<OrderLine> lines = new ArrayList<>();
        List<PricedLine> priced = new ArrayList<>();
        for (CreateOrderRequest.Line requested : request.lines()) {
            Product product = products.findBySku(requested.sku())
                    .orElseThrow(() -> ApiException.unprocessable("UNKNOWN_PRODUCT",
                            "No product with SKU " + requested.sku()));
            if (product.getStock() < requested.quantity()) {
                throw ApiException.unprocessable("OUT_OF_STOCK",
                        "Only " + product.getStock() + " of " + product.getName() + " in stock");
            }
            product.removeStock(requested.quantity());

            PricedLine pricedLine = new PricedLine(product.getUnitPrice(), requested.quantity());
            priced.add(pricedLine);
            lines.add(new OrderLine(product.getSku(), product.getName(), product.getUnitPrice(),
                    requested.quantity(), pricedLine.lineTotal()));
        }

        PriceSummary price = pricing.price(priced, request.shippingMethod(), discountCode);
        return orders.save(new Order(request.customerEmail().trim(), request.shippingMethod(), lines, price,
                clock.instant()));
    }

    /** A blank code means no code. Codes match whatever their case, and are valid by today's date in UTC. */
    private DiscountCode discountCodeFor(String requested) {
        if (requested == null || requested.isBlank()) {
            return null;
        }
        String code = requested.trim().toUpperCase(Locale.ROOT);
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        return discountCodes.findByCodeIgnoreCase(code)
                .filter(found -> found.isValidOn(today))
                .orElseThrow(() -> ApiException.unprocessable("DISCOUNT_CODE_INVALID",
                        "Discount code " + code + " is not valid"));
    }

    @Transactional(readOnly = true)
    public Order get(long id) {
        return orders.findById(id)
                .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "No order with id " + id));
    }

    @Transactional(readOnly = true)
    public List<Order> recent() {
        return orders.findTop20ByOrderByPlacedAtDescIdDesc();
    }
}
