package com.wolaitou.order.client;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.order.dto.ProductSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "wlt-product-service", path = "/internal/products")
public interface ProductClient {

    @GetMapping("/{id}")
    ApiResponse<ProductSummary> summary(@PathVariable("id") Long id);

    @PostMapping("/{id}/sales")
    ApiResponse<Void> incrementSales(@PathVariable("id") Long id);
}
