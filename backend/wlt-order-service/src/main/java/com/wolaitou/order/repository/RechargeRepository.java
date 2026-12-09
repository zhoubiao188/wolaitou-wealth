package com.wolaitou.order.repository;

import com.wolaitou.order.domain.Recharge;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RechargeRepository extends JpaRepository<Recharge, Long> {

    Optional<Recharge> findByRechargeNo(String rechargeNo);

    Optional<Recharge> findByRechargeNoAndUserId(String rechargeNo, Long userId);

    Page<Recharge> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    boolean existsByRechargeNo(String rechargeNo);
}
