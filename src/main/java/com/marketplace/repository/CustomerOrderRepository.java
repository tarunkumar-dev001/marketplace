package com.marketplace.repository;

import com.marketplace.entity.CustomerOrder;
import com.marketplace.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

	boolean existsByCustomerId(Long customerId);
	boolean existsByItemsProductId(Long productId);

	Page<CustomerOrder> findByCustomerId(Long customerId, Pageable pageable);

	@EntityGraph(attributePaths = {"items", "items.product", "items.vendor", "customer"})
	@Query("select o from CustomerOrder o where o.id = :id")
	Optional<CustomerOrder> findByIdWithItems(@Param("id") Long id);

	@EntityGraph(attributePaths = {"items", "items.product"})
	Optional<CustomerOrder> findByIdAndCustomerId(Long id, Long customerId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = {"items", "items.product"})
	@Query("select o from CustomerOrder o where o.id = :id and o.customer.id = :customerId")
	Optional<CustomerOrder> findByIdAndCustomerIdForUpdate(@Param("id") Long id, @Param("customerId") Long customerId);

	@EntityGraph(attributePaths = {"items", "items.product"})
	@Query("select distinct o from CustomerOrder o where o.customer.id = :customerId and o.id in :orderIds")
	List<CustomerOrder> findByCustomerIdAndIdInWithItems(@Param("customerId") Long customerId,
			@Param("orderIds") List<Long> orderIds);

	@Query("select distinct o from CustomerOrder o join o.items i where i.vendor.id = :vendorId")
	Page<CustomerOrder> findDistinctByVendorId(@Param("vendorId") Long vendorId, Pageable pageable);

	@EntityGraph(attributePaths = {"items", "items.product"})
	@Query("select distinct o from CustomerOrder o join o.items i where i.vendor.id = :vendorId and o.id in :orderIds")
	List<CustomerOrder> findByVendorIdAndIdInWithItems(@Param("vendorId") Long vendorId,
			@Param("orderIds") List<Long> orderIds);

	@EntityGraph(attributePaths = {"items", "items.product"})
	@Query("select o from CustomerOrder o")
	Page<CustomerOrder> findAllWithItems(Pageable pageable);

	@EntityGraph(attributePaths = {"items", "items.product", "items.vendor", "customer"})
	@Query("select o from CustomerOrder o where o.id in :ids")
	List<CustomerOrder> findAllWithItemsById(@Param("ids") List<Long> ids);

	@Query("select count(distinct o) from CustomerOrder o join o.items i where i.vendor.id = :vendorId")
	long countVendorOrders(@Param("vendorId") Long vendorId);

	@Query("select count(distinct o) from CustomerOrder o join o.items i where i.vendor.id = :vendorId and o.status = :status")
	long countVendorOrdersByStatus(@Param("vendorId") Long vendorId, @Param("status") OrderStatus status);

	@Query("select coalesce(sum(i.quantity), 0) from CustomerOrder o join o.items i where i.vendor.id = :vendorId and o.status <> com.marketplace.enums.OrderStatus.CANCELLED")
	long sumVendorUnits(@Param("vendorId") Long vendorId);

	@Query("select coalesce(sum(i.lineTotal), 0) from CustomerOrder o join o.items i where i.vendor.id = :vendorId and o.status <> com.marketplace.enums.OrderStatus.CANCELLED")
	java.math.BigDecimal sumVendorSales(@Param("vendorId") Long vendorId);

	@Query("select count(o) from CustomerOrder o")
	long countAllOrders();

	@Query("select count(o) from CustomerOrder o where o.status = :status")
	long countAllOrdersByStatus(@Param("status") OrderStatus status);

	@Query("select coalesce(sum(i.quantity), 0) from OrderItem i where i.order.status <> com.marketplace.enums.OrderStatus.CANCELLED")
	long sumAllUnits();

	@Query("select coalesce(sum(o.totalAmount), 0) from CustomerOrder o where o.status <> com.marketplace.enums.OrderStatus.CANCELLED")
	java.math.BigDecimal sumAllSales();

	@Query("select coalesce(sum(o.totalAmount), 0) from CustomerOrder o where o.status <> com.marketplace.enums.OrderStatus.CANCELLED and o.createdAt >= :from and o.createdAt <= :to")
	java.math.BigDecimal sumSalesBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select coalesce(sum(o.totalAmount), 0) from CustomerOrder o where o.status <> com.marketplace.enums.OrderStatus.CANCELLED and o.paymentStatus = com.marketplace.enums.PaymentStatus.PAID and o.createdAt >= :from and o.createdAt <= :to")
	java.math.BigDecimal sumPaidRevenueBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select count(o) from CustomerOrder o where o.createdAt >= :from and o.createdAt <= :to")
	long countOrdersBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select count(o) from CustomerOrder o where o.status <> com.marketplace.enums.OrderStatus.CANCELLED and o.createdAt >= :from and o.createdAt <= :to")
	long countNonCancelledOrdersBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select count(distinct o) from CustomerOrder o join o.items i where o.status <> com.marketplace.enums.OrderStatus.CANCELLED and i.fulfillmentStatus = com.marketplace.enums.FulfillmentStatus.DELIVERED and o.createdAt >= :from and o.createdAt <= :to")
	long countDeliveredBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select count(o) from CustomerOrder o where o.status = :status and o.createdAt >= :from and o.createdAt <= :to")
	long countOrdersByStatusBetween(@Param("status") OrderStatus status, @Param("from") Instant from, @Param("to") Instant to);

	@Query("select o.status, count(o) from CustomerOrder o where o.createdAt >= :from and o.createdAt <= :to group by o.status")
	List<Object[]> countOrdersByStatusBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select i.fulfillmentStatus, count(distinct o.id) from CustomerOrder o join o.items i where o.createdAt >= :from and o.createdAt <= :to group by i.fulfillmentStatus")
	List<Object[]> countFulfillmentBetween(@Param("from") Instant from, @Param("to") Instant to);

	@Query("select i.product.id, i.productName, sum(i.quantity), sum(i.lineTotal) from CustomerOrder o join o.items i where o.status <> com.marketplace.enums.OrderStatus.CANCELLED and o.createdAt >= :from and o.createdAt <= :to group by i.product.id, i.productName order by sum(i.quantity) desc")
	List<Object[]> topProductsBetween(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

	@Query("select i.vendor.id, i.vendor.displayName, i.vendor.email, sum(i.lineTotal), count(distinct o.id) from CustomerOrder o join o.items i where i.vendor is not null and o.status <> com.marketplace.enums.OrderStatus.CANCELLED and o.createdAt >= :from and o.createdAt <= :to group by i.vendor.id, i.vendor.displayName, i.vendor.email order by sum(i.lineTotal) desc")
	List<Object[]> topVendorsBetween(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

	@Query("select o from CustomerOrder o where o.createdAt >= :from and o.createdAt <= :to order by o.createdAt desc")
	List<CustomerOrder> findRecentOrdersBetween(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

	@Query(value = """
			select date(o.created_at at time zone 'UTC') as day,
			       count(case when o.status <> 'CANCELLED' then o.id end) as orders,
			       coalesce(sum(case when o.status <> 'CANCELLED' then o.total_amount else 0 end), 0) as revenue
			from customer_orders o
			where o.created_at >= :from and o.created_at <= :to
			group by date(o.created_at at time zone 'UTC')
			order by day
			""", nativeQuery = true)
	List<Object[]> salesByDay(@Param("from") Instant from, @Param("to") Instant to);
}
