package com.wolaitou.product.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.product.dto.ProductStats;
import com.wolaitou.product.dto.ProductSummary;
import com.wolaitou.product.dto.ProductView;
import com.wolaitou.product.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 服务间只读接口，网关不暴露。
 */
@RestController
@RequestMapping("/internal/products")
public class InternalProductController {

    private final ProductService productService;

    public InternalProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductSummary> summary(@PathVariable Long id) {
        return ApiResponse.ok(productService.summary(id));
    }

    @GetMapping("/stats")
    public ApiResponse<ProductStats> stats() {
        return ApiResponse.ok(productService.stats());
    }

    @GetMapping("/top")
    public ApiResponse<List<ProductView>> top(@RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(productService.top(limit));
    }

    @PostMapping("/{id}/sales")
    public ApiResponse<Void> incrementSales(@PathVariable Long id) {
        productService.incrementSales(id);
        return ApiResponse.ok();
    }
}
