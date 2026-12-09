package com.wolaitou.admin.client;

import com.wolaitou.admin.dto.OrderStatsView;
import com.wolaitou.admin.dto.RecentOrderView;
import com.wolaitou.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "wlt-order-service", path = "/internal/orders")
public interface OrderStatsClient {

    @GetMapping("/stats")
    ApiResponse<OrderStatsView> stats();

    @GetMapping("/recent")
    ApiResponse<List<RecentOrderView>> recent(@RequestParam("limit") int limit);
}
