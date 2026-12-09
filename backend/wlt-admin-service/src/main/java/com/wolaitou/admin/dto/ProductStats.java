package com.wolaitou.admin.dto;

public record ProductStats(
        long totalProducts,
        long onSaleProducts,
        long presaleProducts,
        long soldOutProducts
) {
}
