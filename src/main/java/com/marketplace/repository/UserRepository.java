package com.marketplace.repository;

import com.marketplace.entity.User;
import com.marketplace.enums.Role;
import com.marketplace.enums.VendorStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByRole(Role role);

	long countByRole(Role role);

	long countByRoleAndActive(Role role, boolean active);

	long countByRoleAndVendorStatus(Role role, VendorStatus vendorStatus);

	@Query("select u from User u where u.role = com.marketplace.enums.Role.CUSTOMER order by u.createdAt desc")
	List<User> findRecentCustomers(Pageable pageable);

	@Query("select u from User u where u.role = com.marketplace.enums.Role.VENDOR order by u.createdAt desc")
	List<User> findRecentVendors(Pageable pageable);
}
