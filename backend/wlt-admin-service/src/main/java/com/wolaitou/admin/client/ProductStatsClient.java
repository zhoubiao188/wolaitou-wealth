package com.wolaitou.admin.client;

import com.wolaitou.admin.dto.ProductStats;
import com.wolaitou.admin.dto.TopProductView;
import com.wolaitou.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "wlt-product-service", path = "/internal/products")
public interface ProductStatsClient {

    @GetMapping("/stats")
    ApiResponse<ProductStats> stats();

    @GetMapping("/top")
    ApiResponse<List<TopProductView>> top(@RequestParam("limit") int limit);
}
