package com.marketplace.repository;

import com.marketplace.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {
	List<WishlistItem> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
	boolean existsByCustomerIdAndProductId(Long customerId, Long productId);
	Optional<WishlistItem> findByCustomerIdAndProductId(Long customerId, Long productId);
}
