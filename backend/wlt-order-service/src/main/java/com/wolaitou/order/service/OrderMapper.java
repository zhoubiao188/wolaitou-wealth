package com.wolaitou.order.service;

import com.wolaitou.order.domain.Order;
import com.wolaitou.order.dto.OrderView;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public OrderView toView(Order order) {
        return new OrderView(
                order.getId(),
                order.getOrderNo(),
                order.getUserId(),
                order.getUsername(),
                order.getProductId(),
                order.getProductName(),
                order.getProductImage(),
                order.getBank(),
                order.getAmount(),
                order.getAnnualRate(),
                order.getTermDays(),
                order.getExpectedInterest(),
                order.getStatus().name(),
                order.getPaymentChannel(),
                order.getPaidAt(),
                order.getInterestStartAt(),
                order.getMaturityAt(),
                order.getCancelledAt(),
                order.getCreatedAt()
        );
    }
}
