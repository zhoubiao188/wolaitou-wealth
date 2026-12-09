package com.wolaitou.product.dto;

public record ProductStats(
        long totalProducts,
        long onSaleProducts,
        long presaleProducts,
        long soldOutProducts
) {
}
