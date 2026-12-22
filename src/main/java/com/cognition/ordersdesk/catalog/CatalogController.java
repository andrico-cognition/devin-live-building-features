package com.cognition.ordersdesk.catalog;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogController {

    private final ProductRepository products;

    public CatalogController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping("/api/products")
    public List<ProductResponse> list() {
        return products.findAll(Sort.by("name")).stream()
                .map(p -> new ProductResponse(p.getSku(), p.getName(), p.getUnitPrice(), p.getStock()))
                .toList();
    }

    public record ProductResponse(String sku, String name, BigDecimal unitPrice, int stock) {
    }
}
