import type { RegisteredUser } from './auth'
import type { Product } from './product'

export interface AdminProduct extends Product {
  vendorId: number | null
  vendorEmail: string | null
}

export interface AdminPage<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type AdminUserPage = AdminPage<RegisteredUser>
export type AdminProductPage = AdminPage<AdminProduct>

export interface AdminDashboard {
  overview: {
    grossSales: number | string
    paidRevenue: number | string
    totalOrders: number
    deliveredOrders: number
    pendingOrders: number
    cancelledOrders: number
    totalCustomers: number
    totalVendors: number
    approvedVendors: number
    pendingVendorApprovals: number
    activeProducts: number
    totalUsers: number
    averageOrderValue: number | string
    inactiveProducts: number
    activeCustomers: number
    lowStockProducts: number
    outOfStockProducts: number
  }
  revenueTrend: AdminTrendPoint[]
  orderTrend: AdminTrendPoint[]
  orderStatusDistribution: AdminNamedValue[]
  fulfillmentStatusDistribution: AdminNamedValue[]
  categoryDistribution: AdminNamedValue[]
  topProducts: AdminProductSales[]
  topVendors: AdminVendorSales[]
  productInventory: {
    lowStockProducts: number
    outOfStockProducts: number
    categories: AdminNamedValue[]
  }
  recentOrders: AdminRecentOrder[]
  recentActivity: AdminRecentActivity[]
}

export interface AdminTrendPoint {
  date: string
  revenue: number | string
  orders: number
}

export interface AdminNamedValue {
  name: string
  value: number
}

export interface AdminProductSales {
  productId: number | null
  name: string
  quantity: number
  revenue: number | string
}

export interface AdminVendorSales {
  vendorId: number | null
  name: string | null
  email: string | null
  revenue: number | string
  orderCount: number
}

export interface AdminRecentOrder {
  orderId: number
  customerEmail: string | null
  createdAt: string
  amount: number | string
  orderStatus: string | null
  paymentStatus: string | null
}

export interface AdminRecentActivity {
  type: string
  description: string
  occurredAt: string
}
