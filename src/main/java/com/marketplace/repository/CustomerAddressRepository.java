package com.marketplace.repository;

import com.marketplace.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {
	List<CustomerAddress> findByCustomerIdOrderByDefaultAddressDescIdAsc(Long customerId);
}
