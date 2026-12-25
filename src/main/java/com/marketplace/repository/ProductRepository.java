package com.marketplace.repository;

import com.marketplace.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

	Page<Product> findByActiveTrue(Pageable pageable);

	Page<Product> findByActiveTrueAndCategoryIgnoreCase(String category, Pageable pageable);

	Page<Product> findByActiveTrueAndNameContainingIgnoreCase(String name, Pageable pageable);

	Page<Product> findByActiveTrueAndCategoryIgnoreCaseAndNameContainingIgnoreCase(String category, String name,
			Pageable pageable);

	Page<Product> findByVendorId(Long vendorId, Pageable pageable);

	boolean existsByNameAndVendorId(String name, Long vendorId);

	Product findByNameAndVendorId(String name, Long vendorId);

	@Query(value = "select p from Product p left join fetch p.vendor", countQuery = "select count(p) from Product p")
	Page<Product> findAllForAdmin(Pageable pageable);

	Optional<Product> findByIdAndActiveTrue(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Product p where p.id = :id and p.active = true")
	Optional<Product> findByIdAndActiveTrueForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Product p where p.id = :id")
	Optional<Product> findByIdForUpdate(@Param("id") Long id);

	long countByActive(boolean active);

	long countByStockQuantity(int stockQuantity);

	long countByStockQuantityBetween(int minimum, int maximum);

	@Query("select p.category, count(p) from Product p group by p.category order by count(p) desc")
	List<Object[]> countByCategory();
}
