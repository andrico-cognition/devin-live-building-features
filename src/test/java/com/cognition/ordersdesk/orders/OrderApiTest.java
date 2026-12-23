package com.cognition.ordersdesk.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cognition.ordersdesk.TestClockConfig;
import com.cognition.ordersdesk.catalog.ProductRepository;
import com.cognition.ordersdesk.pricing.DiscountCode;
import com.cognition.ordersdesk.pricing.DiscountCodeRepository;
import com.cognition.ordersdesk.pricing.DiscountKind;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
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
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "   ",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value(nullValue()))
                .andExpect(jsonPath("$.discount").value(0.00))
                .andExpect(jsonPath("$.total").value(29.99));
    }

    @Test
    void aPercentageCodeTakesItsPercentageOffTheSubtotal() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "WELCOME10",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal").value(25.00))
                .andExpect(jsonPath("$.discountCode").value("WELCOME10"))
                .andExpect(jsonPath("$.discount").value(2.50))
                .andExpect(jsonPath("$.shipping").value(4.99))
                .andExpect(jsonPath("$.total").value(27.49));
    }

    @Test
    void aFixedAmountCodeTakesItsAmountOffTheSubtotal() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "SAVE5",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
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
                .andExpect(jsonPath("$.shipping").value(4.99))
                .andExpect(jsonPath("$.total").value(4.99));
    }

    @Test
    void aDatedCodeWorksInsideItsValidDates() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "SPRING15",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discount").value(3.75))
                .andExpect(jsonPath("$.total").value(26.24));
    }

    @Test
    void aCodeWorksWhateverItsCaseAndSurroundingSpaces() throws Exception {
        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": " welcome10 ",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value("WELCOME10"))
                .andExpect(jsonPath("$.discount").value(2.50));
    }

    @Test
    void aCodeStoredInMixedCaseStillMatches() throws Exception {
        discountCodes.save(new DiscountCode("Summer20", DiscountKind.PERCENT, new BigDecimal("20.00"), null, null));

        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "summer20",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountCode").value("Summer20"))
                .andExpect(jsonPath("$.discount").value(5.00));
    }

    @Test
    void aCodeCannotBeStoredTwiceInDifferentCase() {
        assertThatThrownBy(() -> discountCodes.saveAndFlush(
                new DiscountCode("welcome10", DiscountKind.PERCENT, new BigDecimal("50.00"), null, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aCodeCannotBeStoredWithANegativeAmount() {
        assertThatThrownBy(() -> discountCodes.saveAndFlush(
                new DiscountCode("OOPS", DiscountKind.FIXED, new BigDecimal("-5.00"), null, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDiscountIsStoredWithTheOrderAndReturnedById() throws Exception {
        String body = placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "WELCOME10",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """).andReturn().getResponse().getContentAsString();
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

        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "NOPE",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DISCOUNT_CODE_INVALID"))
                .andExpect(jsonPath("$.message").value("Discount code NOPE is not valid"));

        assertThat(orders.count()).isEqualTo(ordersBefore);
        assertThat(stockOf("MUG-001")).isEqualTo(stockBefore);
    }

    @Test
    void rejectsACodeOutsideItsValidDatesAndCreatesNothing() throws Exception {
        discountCodes.save(new DiscountCode("WINTER20", DiscountKind.PERCENT, new BigDecimal("20.00"),
                LocalDate.of(2025, 12, 1), LocalDate.of(2026, 3, 9)));
        discountCodes.save(new DiscountCode("SUMMER20", DiscountKind.PERCENT, new BigDecimal("20.00"),
                LocalDate.of(2026, 3, 11), null));
        long ordersBefore = orders.count();
        int stockBefore = stockOf("MUG-001");

        for (String code : new String[] {"WINTER20", "SUMMER20"}) {
            placeOrder("""
                    {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "%s",
                     "lines": [{"sku": "MUG-001", "quantity": 2}]}
                    """.formatted(code))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("DISCOUNT_CODE_INVALID"));
        }

        assertThat(orders.count()).isEqualTo(ordersBefore);
        assertThat(stockOf("MUG-001")).isEqualTo(stockBefore);
    }

    @Test
    void aCodeIsValidOnTheLastDayOfItsDates() throws Exception {
        discountCodes.save(new DiscountCode("TODAY20", DiscountKind.PERCENT, new BigDecimal("20.00"),
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 10)));

        placeOrder("""
                {"customerEmail": "sam@example.com", "shippingMethod": "STANDARD", "discountCode": "TODAY20",
                 "lines": [{"sku": "MUG-001", "quantity": 2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discount").value(5.00));
    }

    private ResultActions placeOrder(String json) throws Exception {
        return mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int stockOf(String sku) {
        return products.findBySku(sku).orElseThrow().getStock();
    }
}
