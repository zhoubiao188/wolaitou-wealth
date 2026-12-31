package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.order.dto.OrderStats;
import com.wolaitou.order.dto.OrderView;
import com.wolaitou.order.service.OrderStatisticsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {

    private final OrderStatisticsService statistics;

    public InternalOrderController(OrderStatisticsService statistics) {
        this.statistics = statistics;
    }

    @GetMapping("/stats")
    public ApiResponse<OrderStats> stats() {
        return ApiResponse.ok(statistics.stats());
    }

    @GetMapping("/recent")
    public ApiResponse<List<OrderView>> recent(@RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(statistics.recent(limit));
    }
}
