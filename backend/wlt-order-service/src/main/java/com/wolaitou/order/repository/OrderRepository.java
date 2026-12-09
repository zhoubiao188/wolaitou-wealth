package com.wolaitou.order.repository;

import com.wolaitou.order.domain.Order;
import com.wolaitou.order.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByOrderNo(String orderNo);

    Optional<Order> findByOrderNoAndUserId(String orderNo, Long userId);

    boolean existsByOrderNo(String orderNo);

    long countByStatus(OrderStatus status);

    long countByStatusIn(Collection<OrderStatus> statuses);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, OrderStatus status);

    long countByUserIdAndStatusIn(Long userId, Collection<OrderStatus> statuses);

    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<Order> findByUserIdAndStatusIn(Long userId, Collection<OrderStatus> statuses);

    List<Order> findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(LocalDateTime time);

    List<Order> findTop20ByOrderByCreatedAtDesc();

    List<Order> findByStatusAndInterestStartAtLessThanEqual(OrderStatus status, LocalDateTime time);

    List<Order> findByStatusAndMaturityAtLessThanEqual(OrderStatus status, LocalDateTime time);

    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime time);

    @Query("select coalesce(sum(o.amount), 0) from Order o where o.status in :statuses")
    BigDecimal sumAmountByStatusIn(@Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(o.amount), 0) from Order o where o.userId = :userId and o.status in :statuses")
    BigDecimal sumAmountByUserAndStatusIn(@Param("userId") Long userId,
                                          @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(o.expectedInterest), 0) from Order o where o.userId = :userId and o.status in :statuses")
    BigDecimal sumInterestByUserAndStatusIn(@Param("userId") Long userId,
                                            @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(o.amount), 0) from Order o where o.createdAt between :start and :end")
    BigDecimal sumAmountCreatedBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
