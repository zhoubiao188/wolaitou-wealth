package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.order.dto.OrderStats;
import com.wolaitou.order.dto.OrderView;
import com.wolaitou.order.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {

    private final OrderService orderService;

    public InternalOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/stats")
    public ApiResponse<OrderStats> stats() {
        return ApiResponse.ok(orderService.stats());
    }

    @GetMapping("/recent")
    public ApiResponse<List<OrderView>> recent(@RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(orderService.recent(limit));
    }
}
