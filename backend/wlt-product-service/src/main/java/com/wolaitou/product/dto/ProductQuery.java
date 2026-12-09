package com.wolaitou.product.dto;

public record ProductQuery(
        String keyword,
        String bank,
        String riskLevel,
        String termRange,
        java.math.BigDecimal rateMin,
        String status,
        String sort,
        int page,
        int size,
        boolean admin
) {
    public static ProductQuery publicQuery(String keyword, String bank, String riskLevel, String termRange,
                                           java.math.BigDecimal rateMin, String sort, int page, int size) {
        return new ProductQuery(keyword, bank, riskLevel, termRange, rateMin, null, sort, page, size, false);
    }

    public static ProductQuery adminQuery(String keyword, String status, String bank, int page, int size) {
        return new ProductQuery(keyword, bank, null, null, null, status, "recent", page, size, true);
    }
}
