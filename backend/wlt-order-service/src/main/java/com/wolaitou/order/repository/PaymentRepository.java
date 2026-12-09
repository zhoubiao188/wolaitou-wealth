package com.wolaitou.order.repository;

import com.wolaitou.order.domain.Payment;
import com.wolaitou.order.domain.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByPaymentNo(String paymentNo);

    Optional<Payment> findByPaymentNoAndUserId(String paymentNo, Long userId);

    Optional<Payment> findFirstByOrderNoAndStatusOrderByCreatedAtDesc(String orderNo, PaymentStatus status);

    Optional<Payment> findFirstByOrderNoAndBizTypeAndStatusOrderByCreatedAtDesc(String orderNo,
                                                                                String bizType,
                                                                                PaymentStatus status);

    List<Payment> findByOrderNo(String orderNo);

    void deleteByOrderNo(String orderNo);
}
