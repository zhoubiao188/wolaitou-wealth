package com.wolaitou.order.repository;

import com.wolaitou.order.domain.Withdrawal;
import com.wolaitou.order.domain.WithdrawalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WithdrawalRepository extends JpaRepository<Withdrawal, Long>, JpaSpecificationExecutor<Withdrawal> {

    Optional<Withdrawal> findByWithdrawalNo(String withdrawalNo);

    Optional<Withdrawal> findByWithdrawalNoAndUserId(String withdrawalNo, Long userId);

    boolean existsByWithdrawalNo(String withdrawalNo);

    Page<Withdrawal> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Withdrawal w where w.withdrawalNo = :withdrawalNo")
    Optional<Withdrawal> findByWithdrawalNoForUpdate(@Param("withdrawalNo") String withdrawalNo);

    List<Withdrawal> findByStatusInOrderByCreatedAtAsc(Collection<WithdrawalStatus> statuses, Pageable pageable);

    long countByStatus(WithdrawalStatus status);
}
