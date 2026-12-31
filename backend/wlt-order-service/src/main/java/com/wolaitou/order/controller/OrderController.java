package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.security.SecurityUtils;
import com.wolaitou.order.dto.CreateOrderRequest;
import com.wolaitou.order.dto.OrderSummary;
import com.wolaitou.order.dto.OrderView;
import com.wolaitou.order.dto.PaymentView;
import com.wolaitou.order.service.OrderService;
import com.wolaitou.order.service.OrderStatisticsService;
import com.wolaitou.order.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final OrderStatisticsService statistics;

    public OrderController(OrderService orderService, PaymentService paymentService,
                           OrderStatisticsService statistics) {
        this.statistics = statistics;
        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    @PostMapping
    public ApiResponse<OrderView> create(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.ok(orderService.create(
                SecurityUtils.userId(jwt), SecurityUtils.username(jwt), request));
    }

    @GetMapping
    public ApiResponse<PageResponse<OrderView>> list(@AuthenticationPrincipal Jwt jwt,
                                                     @RequestParam(required = false) String status,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(orderService.listForUser(SecurityUtils.userId(jwt), status, page, size));
    }

    @GetMapping("/summary")
    public ApiResponse<OrderSummary> summary(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(statistics.summary(SecurityUtils.userId(jwt)));
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<OrderView> detail(@AuthenticationPrincipal Jwt jwt, @PathVariable String orderNo) {
        return ApiResponse.ok(orderService.detailForUser(SecurityUtils.userId(jwt), orderNo));
    }

    @PostMapping("/{orderNo}/cancel")
    public ApiResponse<OrderView> cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable String orderNo) {
        return ApiResponse.ok(orderService.cancel(SecurityUtils.userId(jwt), orderNo));
    }

    @PostMapping("/{orderNo}/pay")
    public ApiResponse<PaymentView> pay(@AuthenticationPrincipal Jwt jwt, @PathVariable String orderNo) {
        return ApiResponse.ok(paymentService.createPayment(SecurityUtils.userId(jwt), orderNo));
    }
}
