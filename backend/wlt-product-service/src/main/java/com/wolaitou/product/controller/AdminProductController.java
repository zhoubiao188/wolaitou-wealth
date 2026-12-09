package com.wolaitou.product.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.product.dto.ProductQuery;
import com.wolaitou.product.dto.ProductRequest;
import com.wolaitou.product.dto.ProductView;
import com.wolaitou.product.dto.StatusUpdateRequest;
import com.wolaitou.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ProductView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String bank,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(productService.search(ProductQuery.adminQuery(keyword, status, bank, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductView> detail(@PathVariable Long id) {
        return ApiResponse.ok(productService.getAny(id));
    }

    @PostMapping
    public ApiResponse<ProductView> create(@Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok(productService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductView> update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok(productService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<ProductView> updateStatus(@PathVariable Long id,
                                                 @Valid @RequestBody StatusUpdateRequest request) {
        return ApiResponse.ok(productService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.ok();
    }
}
