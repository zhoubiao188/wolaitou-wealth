package com.wolaitou.product.repository;

import com.wolaitou.product.domain.Product;
import com.wolaitou.product.domain.ProductStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsByCode(String code);

    List<Product> findByFeaturedTrueAndStatusInOrderByAttentionCountDesc(Collection<ProductStatus> statuses, Pageable pageable);

    @Query("select distinct p.bank from Product p where p.status in :statuses order by p.bank")
    List<String> findDistinctBanks(@Param("statuses") Collection<ProductStatus> statuses);

    long countByStatus(ProductStatus status);
}
