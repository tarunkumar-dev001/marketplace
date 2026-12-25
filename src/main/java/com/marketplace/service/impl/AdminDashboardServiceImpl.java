package com.marketplace.service.impl;

import com.marketplace.dto.AdminDashboardResponse;
import com.marketplace.entity.CustomerOrder;
import com.marketplace.entity.User;
import com.marketplace.enums.OrderStatus;
import com.marketplace.enums.Role;
import com.marketplace.enums.VendorStatus;
import com.marketplace.repository.CustomerOrderRepository;
import com.marketplace.repository.ProductRepository;
import com.marketplace.repository.UserRepository;
import com.marketplace.service.AdminDashboardService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {
	private final UserRepository userRepository;
	private final ProductRepository productRepository;
	private final CustomerOrderRepository customerOrderRepository;

	public AdminDashboardServiceImpl(UserRepository userRepository, ProductRepository productRepository,
			CustomerOrderRepository customerOrderRepository) {
		this.userRepository = userRepository;
		this.productRepository = productRepository;
		this.customerOrderRepository = customerOrderRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public AdminDashboardResponse getDashboard(Long actorUserId, Role actorRole, Instant from, Instant to,
			String granularity) {
		findActiveAdmin(actorUserId, actorRole);
		Instant safeFrom = from == null ? Instant.EPOCH : from;
		Instant safeTo = to == null ? Instant.now() : to;

		BigDecimal grossSales = safe(customerOrderRepository.sumSalesBetween(safeFrom, safeTo));
		BigDecimal paidRevenue = safe(customerOrderRepository.sumPaidRevenueBetween(safeFrom, safeTo));
		long totalOrders = customerOrderRepository.countNonCancelledOrdersBetween(safeFrom, safeTo);
		long delivered = customerOrderRepository.countDeliveredBetween(safeFrom, safeTo);
		long pending = customerOrderRepository.countOrdersByStatusBetween(OrderStatus.PLACED, safeFrom, safeTo);
		long cancelled = customerOrderRepository.countOrdersByStatusBetween(OrderStatus.CANCELLED, safeFrom, safeTo);
		BigDecimal average = totalOrders == 0 ? BigDecimal.ZERO
				: grossSales.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);

		AdminDashboardResponse.Overview overview = new AdminDashboardResponse.Overview(
				grossSales, paidRevenue, totalOrders, delivered, pending, cancelled,
				userRepository.countByRole(Role.CUSTOMER),
				userRepository.countByRole(Role.VENDOR),
				userRepository.countByRoleAndVendorStatus(Role.VENDOR, VendorStatus.APPROVED),
				userRepository.countByRoleAndVendorStatus(Role.VENDOR, VendorStatus.PENDING),
				productRepository.countByActive(true),
				userRepository.count(),
				average,
				productRepository.countByActive(false),
				userRepository.countByRoleAndActive(Role.CUSTOMER, true),
				productRepository.countByStockQuantityBetween(1, 10),
				productRepository.countByStockQuantity(0));

		List<AdminDashboardResponse.TrendPoint> dailyRevenue = dailyRevenue(safeFrom, safeTo);
		List<Object[]> statusRows = customerOrderRepository.countOrdersByStatusBetween(safeFrom, safeTo);
		List<AdminDashboardResponse.NamedValue> statuses = statusRows.stream()
				.map(row -> new AdminDashboardResponse.NamedValue(row[0] == null ? "UNKNOWN" : String.valueOf(row[0]),
						((Number) row[1]).longValue()))
				.toList();
		List<Object[]> fulfillmentRows = customerOrderRepository.countFulfillmentBetween(safeFrom, safeTo);
		List<AdminDashboardResponse.NamedValue> fulfillment = fulfillmentRows.stream()
				.map(row -> new AdminDashboardResponse.NamedValue(row[0] == null ? "UNKNOWN" : String.valueOf(row[0]),
						((Number) row[1]).longValue()))
				.toList();
		List<AdminDashboardResponse.NamedValue> categories = productRepository.countByCategory().stream()
				.map(row -> new AdminDashboardResponse.NamedValue(String.valueOf(row[0]), ((Number) row[1]).longValue()))
				.toList();

		List<AdminDashboardResponse.ProductSales> topProducts = customerOrderRepository.topProductsBetween(safeFrom, safeTo,
				PageRequest.of(0, 5)).stream().map(row -> new AdminDashboardResponse.ProductSales(
				((Number) row[0]).longValue(), String.valueOf(row[1]), ((Number) row[2]).longValue(), safe((BigDecimal) row[3])))
				.toList();
		List<AdminDashboardResponse.VendorSales> topVendors = customerOrderRepository.topVendorsBetween(safeFrom, safeTo,
				PageRequest.of(0, 5)).stream().map(row -> new AdminDashboardResponse.VendorSales(
				((Number) row[0]).longValue(), row[1] == null ? null : String.valueOf(row[1]),
				row[2] == null ? null : String.valueOf(row[2]), safe((BigDecimal) row[3]),
				((Number) row[4]).longValue())).toList();

		List<CustomerOrder> recent = customerOrderRepository.findRecentOrdersBetween(safeFrom, safeTo,
				PageRequest.of(0, 8));
		List<AdminDashboardResponse.RecentOrder> recentOrders = recent.stream()
				.map(order -> new AdminDashboardResponse.RecentOrder(order.getId(),
						order.getCustomer() == null ? null : order.getCustomer().getEmail(),
						order.getCreatedAt(), order.getTotalAmount(),
						order.getStatus() == null ? null : order.getStatus().name(),
						order.getPaymentStatus() == null ? null : order.getPaymentStatus().name()))
				.toList();

		List<AdminDashboardResponse.RecentActivity> activity = new ArrayList<>();
		for (User user : userRepository.findRecentCustomers(PageRequest.of(0, 5))) {
			activity.add(new AdminDashboardResponse.RecentActivity("CUSTOMER_REGISTERED",
					"A new customer registered.", user.getCreatedAt()));
		}
		for (User user : userRepository.findRecentVendors(PageRequest.of(0, 5))) {
			activity.add(new AdminDashboardResponse.RecentActivity("VENDOR_REGISTERED",
					"A new vendor registered.", user.getCreatedAt()));
		}
		for (CustomerOrder order : recent) {
			activity.add(new AdminDashboardResponse.RecentActivity("ORDER_PLACED",
					"Order #" + order.getId() + " was placed.", order.getCreatedAt()));
		}
		activity.sort(Comparator.comparing(AdminDashboardResponse.RecentActivity::occurredAt).reversed());

		return new AdminDashboardResponse(overview, dailyRevenue, dailyRevenue, statuses, fulfillment,
				categories, topProducts, topVendors,
				new AdminDashboardResponse.ProductInventory(overview.lowStockProducts(), overview.outOfStockProducts(), categories),
				recentOrders, activity.stream().limit(10).toList());
	}

	private List<AdminDashboardResponse.TrendPoint> dailyRevenue(Instant from, Instant to) {
		List<Object[]> rows = customerOrderRepository.salesByDay(from, to);
		List<AdminDashboardResponse.TrendPoint> points = new ArrayList<>();
		for (Object[] row : rows) {
			Instant day;
			if (row[0] instanceof java.sql.Date date) {
				day = date.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
			} else if (row[0] instanceof java.sql.Timestamp timestamp) {
				day = timestamp.toInstant();
			} else if (row[0] instanceof Instant instant) {
				day = instant;
			} else if (row[0] instanceof LocalDate localDate) {
				day = localDate.atStartOfDay(ZoneOffset.UTC).toInstant();
			} else {
				day = LocalDate.parse(String.valueOf(row[0])).atStartOfDay(ZoneOffset.UTC).toInstant();
			}
			points.add(new AdminDashboardResponse.TrendPoint(day, number(row[2]), ((Number) row[1]).longValue()));
		}
		return points;
	}

	private User findActiveAdmin(Long actorUserId, Role actorRole) {
		if (actorUserId == null || actorRole != Role.ADMIN) throw new AccessDeniedException("Access denied");
		return userRepository.findById(actorUserId)
				.filter(user -> user.isActive() && user.getRole() == Role.ADMIN)
				.orElseThrow(() -> new AccessDeniedException("Access denied"));
	}

	private BigDecimal safe(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private BigDecimal number(Object value) {
		if (value == null) return BigDecimal.ZERO;
		if (value instanceof BigDecimal decimal) return decimal;
		return new BigDecimal(String.valueOf(value));
	}
}
