package com.cognition.ordersdesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OrdersDeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrdersDeskApplication.class, args);
    }
}
