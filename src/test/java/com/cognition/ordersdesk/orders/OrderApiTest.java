package com.cognition.ordersdesk.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cognition.ordersdesk.TestClockConfig;
import com.cognition.ordersdesk.catalog.ProductRepository;
import com.cognition.ordersdesk.pricing.DiscountCode;
import com.cognition.ordersdesk.pricing.DiscountCodeRepository;
import com.cognition.ordersdesk.pricing.DiscountType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** API tests run against the real schema and seed data. Each test rolls back. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestClockConfig.class)
@Transactional
class OrderApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductRepository products;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private DiscountCodeRepository discountCodes;

    @Test
    void placesAnOrderAndReturnsThePriceSummary() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD",
                 "lines": [{"sku": "MUG-001", "quantity": 2}, {"sku": "TEA-014", "quantity": 1}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.lines[0].lineTotal").value(25.00))
                .andExpect(jsonPath("$.subtotal").value(33.75))
                .andExpect(jsonPath("$.shipping").value(4.99))
                .andExpect(jsonPath("$.total").value(38.74))
                .andExpect(jsonPath("$.placedAt").value(TestClockConfig.NOW.toString()));
    }

    @Test
    void placingAnOrderTakesTheItemsOutOfStock() throws Exception {
        int before = stockOf("MUG-001");

        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD",
                 "lines": [{"sku": "MUG-001", "quantity": 3}]}
                """).andExpect(status().isCreated());

        assertThat(stockOf("MUG-001")).isEqualTo(before - 3);
    }

    @Test
    void rejectsAnOrderForMoreThanIsInStockAndCreatesNothing() throws Exception {
        long ordersBefore = orders.count();
        int stockBefore = stockOf("GRD-110");

        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD",
                 "lines": [{"sku": "GRD-110", "quantity": 4}]}
                """)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));

        assertThat(orders.count()).isEqualTo(ordersBefore);
        assertThat(stockOf("GRD-110")).isEqualTo(stockBefore);
    }

    @Test
    void rejectsAnUnknownProduct() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD",
                 "lines": [{"sku": "NOPE-000", "quantity": 1}]}
                """)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNKNOWN_PRODUCT"));
    }

    @Test
    void rejectsARequestWithNoLines() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "lines": []}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void chargesExpressShippingEvenAboveTheFreeShippingThreshold() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "EXPRESS",
                 "lines": [{"sku": "KET-203", "quantity": 1}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shipping").value(9.99))
                .andExpect(jsonPath("$.total").value(73.99));
    }

    @Test
    void returnsAPlacedOrderById() throws Exception {
        String body = placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD",
                 "lines": [{"sku": "FLT-050", "quantity": 1}]}
                """).andReturn().getResponse().getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(body, "$.id");

        mvc.perform(get("/api/orders/{id}", id.longValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerEmail").value("sam@example.com"))
                .andExpect(jsonPath("$.total").value(9.19));
    }

    @Test
    void returnsNotFoundForAnOrderThatDoesNotExist() throws Exception {
        mvc.perform(get("/api/orders/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void anOrderWithoutADiscountCodeIsPricedAsBefore() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(25.00))
                .andExpect(jsonPath("$.discountCode").value(nullValue()))
                .andExpect(jsonPath("$.discount").value(0.00))
                .andExpect(jsonPath("$.shipping").value(4.99))
                .andExpect(jsonPath("$.total").value(29.99));
    }

    @Test
    void aBlankDiscountCodeMeansNoCode() throws Exception {
        placeOrder(mugs(2, "   "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value(nullValue()))
                .andExpect(jsonPath("$.discount").value(0.00))
                .andExpect(jsonPath("$.total").value(29.99));
    }

    @Test
    void aPercentageCodeTakesItsPercentageOffTheSubtotal() throws Exception {
        placeOrder(mugs(2, "WELCOME10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(25.00))
                .andExpect(jsonPath("$.discountCode").value("WELCOME10"))
                .andExpect(jsonPath("$.discount").value(2.50))
                .andExpect(jsonPath("$.shipping").value(4.99))
                .andExpect(jsonPath("$.total").value(27.49));
    }

    @Test
    void aFixedAmountCodeTakesItsAmountOffTheSubtotal() throws Exception {
        placeOrder(mugs(2, "SAVE5"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value("SAVE5"))
                .andExpect(jsonPath("$.discount").value(5.00))
                .andExpect(jsonPath("$.total").value(24.99));
    }

    @Test
    void theDiscountIsNeverMoreThanTheSubtotal() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "SAVE5",
                 "lines": [{"sku": "FLT-050", "quantity": 1}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(4.20))
                .andExpect(jsonPath("$.discount").value(4.20))
                .andExpect(jsonPath("$.total").value(4.99));
    }

    @Test
    void aDatedCodeWorksInsideItsValidDates() throws Exception {
        placeOrder(mugs(2, "SPRING15"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value("SPRING15"))
                .andExpect(jsonPath("$.discount").value(3.75))
                .andExpect(jsonPath("$.total").value(26.24));
    }

    @Test
    void validDatesAreInclusiveOnBothEnds() throws Exception {
        LocalDate today = LocalDate.of(2026, 3, 10);
        discountCodes.save(new DiscountCode("ENDSTODAY", DiscountType.FIXED, new BigDecimal("1.00"), null, today));
        discountCodes.save(new DiscountCode("STARTSTODAY", DiscountType.FIXED, new BigDecimal("1.00"), today, null));

        placeOrder(mugs(1, "ENDSTODAY")).andExpect(status().isCreated());
        placeOrder(mugs(1, "STARTSTODAY")).andExpect(status().isCreated());
    }

    @Test
    void codesWorkRegardlessOfLetterCaseAndSurroundingSpaces() throws Exception {
        placeOrder(mugs(2, " welcome10 "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value("WELCOME10"))
                .andExpect(jsonPath("$.discount").value(2.50));
    }

    @Test
    void codesWorkWithPastedNonBreakingSpacesAroundThem() throws Exception {
        placeOrder(mugs(2, "\u00a0WELCOME10\u00a0 "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value("WELCOME10"));
        placeOrder(mugs(2, "\u00a0"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value(nullValue()));
    }

    @Test
    void freeShippingIsJudgedOnTheSubtotalBeforeTheDiscount() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "SAVE5",
                 "lines": [{"sku": "TEA-014", "quantity": 5}, {"sku": "FLT-050", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(52.15))
                .andExpect(jsonPath("$.discount").value(5.00))
                .andExpect(jsonPath("$.shipping").value(0.00))
                .andExpect(jsonPath("$.total").value(47.15));
    }

    @Test
    void theDiscountIsStoredWithTheOrderAndReturnedById() throws Exception {
        String body = placeOrder(mugs(2, "WELCOME10")).andReturn().getResponse().getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(body, "$.id");

        mvc.perform(get("/api/orders/{id}", id.longValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(25.00))
                .andExpect(jsonPath("$.discountCode").value("WELCOME10"))
                .andExpect(jsonPath("$.discount").value(2.50))
                .andExpect(jsonPath("$.shipping").value(4.99))
                .andExpect(jsonPath("$.total").value(27.49));
    }

    @Test
    void rejectsACodeThatDoesNotExistAndCreatesNothing() throws Exception {
        long ordersBefore = orders.count();
        int stockBefore = stockOf("MUG-001");

        placeOrder(mugs(2, "NOSUCHCODE"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DISCOUNT_CODE_INVALID"))
                .andExpect(jsonPath("$.message").value("Discount code NOSUCHCODE is not valid"));

        assertThat(orders.count()).isEqualTo(ordersBefore);
        assertThat(stockOf("MUG-001")).isEqualTo(stockBefore);
    }

    @Test
    void rejectsAnExpiredCodeAndCreatesNothing() throws Exception {
        discountCodes.save(new DiscountCode("WINTER20", DiscountType.PERCENT, new BigDecimal("20.00"),
                LocalDate.of(2025, 12, 1), LocalDate.of(2026, 3, 9)));
        long ordersBefore = orders.count();
        int stockBefore = stockOf("MUG-001");

        placeOrder(mugs(2, "WINTER20"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DISCOUNT_CODE_INVALID"));

        assertThat(orders.count()).isEqualTo(ordersBefore);
        assertThat(stockOf("MUG-001")).isEqualTo(stockBefore);
    }

    @Test
    void rejectsACodeThatHasNotStartedYet() throws Exception {
        discountCodes.save(new DiscountCode("SUMMER20", DiscountType.PERCENT, new BigDecimal("20.00"),
                LocalDate.of(2026, 3, 11), null));

        placeOrder(mugs(2, "SUMMER20"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DISCOUNT_CODE_INVALID"));
    }

    private static String mugs(int quantity, String discountCode) {
        return """
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "%s",
                 "lines": [{"sku": "MUG-001", "quantity": %d}]}
                """.formatted(discountCode, quantity);
    }

    private ResultActions placeOrder(String json) throws Exception {
        return mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int stockOf(String sku) {
        return products.findBySku(sku).orElseThrow().getStock();
    }
}
