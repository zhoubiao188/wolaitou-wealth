package com.wolaitou.user.repository;

import com.wolaitou.user.domain.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    boolean existsByReferenceNo(String referenceNo);

    Optional<WalletTransaction> findByReferenceNo(String referenceNo);
}
