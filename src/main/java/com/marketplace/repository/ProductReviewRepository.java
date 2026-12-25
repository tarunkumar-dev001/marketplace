package com.marketplace.repository;

import com.marketplace.entity.ProductReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
	Page<ProductReview> findByProductIdAndStatus(Long productId, String status, Pageable pageable);
	Page<ProductReview> findAllByOrderByCreatedAtDesc(Pageable pageable);
	boolean existsByCustomerIdAndProductIdAndOrderId(Long customerId, Long productId, Long orderId);
}
