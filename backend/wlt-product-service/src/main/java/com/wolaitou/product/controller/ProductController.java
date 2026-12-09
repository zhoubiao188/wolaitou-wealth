package com.wolaitou.product.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.product.dto.ProductQuery;
import com.wolaitou.product.dto.ProductView;
import com.wolaitou.product.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ProductView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String bank,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String termRange,
            @RequestParam(required = false) BigDecimal rateMin,
            @RequestParam(defaultValue = "default") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "9") int size) {
        return ApiResponse.ok(productService.search(
                ProductQuery.publicQuery(keyword, bank, riskLevel, termRange, rateMin, sort, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductView> detail(@PathVariable Long id) {
        return ApiResponse.ok(productService.getPublic(id));
    }

    @GetMapping("/featured")
    public ApiResponse<List<ProductView>> featured(@RequestParam(defaultValue = "4") int limit) {
        return ApiResponse.ok(productService.featured(limit));
    }

    @GetMapping("/banks")
    public ApiResponse<List<String>> banks() {
        return ApiResponse.ok(productService.banks());
    }

    @GetMapping("/{id}/related")
    public ApiResponse<List<ProductView>> related(@PathVariable Long id,
                                                  @RequestParam(defaultValue = "3") int limit) {
        return ApiResponse.ok(productService.related(id, limit));
    }
}
