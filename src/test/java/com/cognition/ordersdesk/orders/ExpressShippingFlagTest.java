package com.cognition.ordersdesk.orders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** The pattern for testing a feature flag: one test class per flag state that differs from the default. */
@SpringBootTest(properties = "features.express-shipping=false")
@AutoConfigureMockMvc
@Transactional
class ExpressShippingFlagTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void expressShippingIsRejectedWhenTheFlagIsOff() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerEmail": "sam@example.com", "shippingMethod": "EXPRESS",
                         "lines": [{"sku": "MUG-001", "quantity": 1}]}
                        """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SHIPPING_METHOD_UNAVAILABLE"));
    }

    @Test
    void thePageIsToldTheFlagIsOff() throws Exception {
        mvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.features.expressShipping").value(false));
    }
}
