package com.marketplace.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AdminDashboardResponse(
		Overview overview,
		List<TrendPoint> revenueTrend,
		List<TrendPoint> orderTrend,
		List<NamedValue> orderStatusDistribution,
		List<NamedValue> fulfillmentStatusDistribution,
		List<NamedValue> categoryDistribution,
		List<ProductSales> topProducts,
		List<VendorSales> topVendors,
		ProductInventory productInventory,
		List<RecentOrder> recentOrders,
		List<RecentActivity> recentActivity
) {
	public record Overview(
			BigDecimal grossSales,
			BigDecimal paidRevenue,
			long totalOrders,
			long deliveredOrders,
			long pendingOrders,
			long cancelledOrders,
			long totalCustomers,
			long totalVendors,
			long approvedVendors,
			long pendingVendorApprovals,
			long activeProducts,
			long totalUsers,
			BigDecimal averageOrderValue,
			long inactiveProducts,
			long activeCustomers,
			long lowStockProducts,
			long outOfStockProducts
	) {}

	public record TrendPoint(Instant date, BigDecimal revenue, long orders) {}
	public record NamedValue(String name, long value) {}
	public record ProductSales(Long productId, String name, long quantity, BigDecimal revenue) {}
	public record VendorSales(Long vendorId, String name, String email, BigDecimal revenue, long orderCount) {}
	public record ProductInventory(long lowStockProducts, long outOfStockProducts, List<NamedValue> categories) {}
	public record RecentOrder(Long orderId, String customerEmail, Instant createdAt, BigDecimal amount, String orderStatus,
			String paymentStatus) {}
	public record RecentActivity(String type, String description, Instant occurredAt) {}
}
