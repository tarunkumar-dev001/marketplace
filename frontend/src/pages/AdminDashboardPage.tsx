import { isAxiosError } from 'axios'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  getAdminDashboard,
  getAdminOrders,
  getAdminProducts,
  getAdminUsers,
  updateAdminProductStatus,
  updateAdminUserStatus,
  updateAdminVendorStatus,
} from '../api/admin'
import { orderErrorMessage } from '../api/orders'
import { usePageTitle } from '../hooks/usePageTitle'
import type { AdminDashboard, AdminProduct, AdminProductPage, AdminUserPage } from '../types/admin'
import type { RegisteredUser } from '../types/auth'
import type { OrderPage } from '../types/order'
import { useToast } from '../context/ToastContext'
import {
  Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Pie, PieChart,
  ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts'
import {
  CircleDollarSign, Clock3, PackageCheck, ShoppingCart, Store,
  Users, Boxes, UserCheck,
} from 'lucide-react'

const PAGE_SIZE = 20
const COLORS = ['#2563eb', '#10b981', '#f59e0b', '#ef4444', '#8b5cf6', '#06b6d4']

function errorMessage(error: unknown, fallback: string) {
  if (isAxiosError<{ message?: string }>(error)) return error.response?.data?.message ?? fallback
  return error instanceof Error ? error.message : fallback
}

function money(value: number | string) {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 })
    .format(Number(value))
}

export function AdminDashboardPage() {
  usePageTitle('Admin dashboard')
  const showToast = useToast()
  const [range, setRange] = useState('30d')
  const [customFrom, setCustomFrom] = useState('')
  const [customTo, setCustomTo] = useState('')
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null)
  const [dashboardLoading, setDashboardLoading] = useState(true)
  const [dashboardError, setDashboardError] = useState<string | null>(null)
  const [users, setUsers] = useState<AdminUserPage | null>(null)
  const [products, setProducts] = useState<AdminProductPage | null>(null)
  const [orders, setOrders] = useState<OrderPage | null>(null)
  const [userPage, setUserPage] = useState(0)
  const [productPage, setProductPage] = useState(0)
  const [orderPage, setOrderPage] = useState(0)
  const [loadingUsers, setLoadingUsers] = useState(true)
  const [loadingProducts, setLoadingProducts] = useState(true)
  const [loadingOrders, setLoadingOrders] = useState(true)
  const [userError, setUserError] = useState<string | null>(null)
  const [productError, setProductError] = useState<string | null>(null)
  const [orderError, setOrderError] = useState<string | null>(null)
  const [updatingUserId, setUpdatingUserId] = useState<number | null>(null)
  const [updatingProductId, setUpdatingProductId] = useState<number | null>(null)

  const loadDashboard = useCallback(async () => {
    setDashboardLoading(true)
    setDashboardError(null)
    try {
      const now = new Date()
      let from: string | undefined
      let to: string | undefined
      if (range !== 'all') {
        let start = new Date(now)
        if (range === 'today') start.setUTCHours(0, 0, 0, 0)
        else if (range === 'year') start = new Date(Date.UTC(now.getUTCFullYear(), 0, 1))
        else if (range === 'custom' && customFrom) start = new Date(customFrom)
        else {
          const days = range === '7d' ? 7 : range === '30d' ? 30 : 90
          start.setUTCDate(start.getUTCDate() - days)
        }
        from = start.toISOString()
        if (range === 'custom') to = customTo ? new Date(customTo).toISOString() : now.toISOString()
      }
      setDashboard(await getAdminDashboard(from, to ?? now.toISOString(), 'day'))
    } catch (requestError) {
      setDashboardError(errorMessage(requestError, 'We could not load dashboard analytics.'))
    } finally {
      setDashboardLoading(false)
    }
  }, [customFrom, customTo, range])

  const loadUsers = useCallback(async () => {
    setLoadingUsers(true)
    try { setUsers(await getAdminUsers(userPage, PAGE_SIZE)); setUserError(null) }
    catch (e) { setUserError(errorMessage(e, 'We could not load users.')) }
    finally { setLoadingUsers(false) }
  }, [userPage])

  const loadProducts = useCallback(async () => {
    setLoadingProducts(true)
    try { setProducts(await getAdminProducts(productPage, PAGE_SIZE)); setProductError(null) }
    catch (e) { setProductError(errorMessage(e, 'We could not load products.')) }
    finally { setLoadingProducts(false) }
  }, [productPage])

  const loadOrders = useCallback(async () => {
    setLoadingOrders(true)
    try { setOrders(await getAdminOrders(orderPage, PAGE_SIZE)); setOrderError(null) }
    catch (e) { setOrderError(orderErrorMessage(e, 'We could not load marketplace orders.')) }
    finally { setLoadingOrders(false) }
  }, [orderPage])

  useEffect(() => { void loadDashboard() }, [loadDashboard])
  useEffect(() => { void loadUsers() }, [loadUsers])
  useEffect(() => { void loadProducts() }, [loadProducts])
  useEffect(() => { void loadOrders() }, [loadOrders])

  async function updateUser(user: RegisteredUser) {
    const active = !user.active
    if (!window.confirm(`${active ? 'Activate' : 'Deactivate'} ${user.email}?`)) return
    setUpdatingUserId(user.id)
    try {
      await updateAdminUserStatus(user.id, active)
      await Promise.all([loadUsers(), loadDashboard()])
      showToast(active ? 'User activated.' : 'User deactivated.')
    } catch (e) { setUserError(errorMessage(e, 'We could not update this user.')) }
    finally { setUpdatingUserId(null) }
  }

  async function updateVendor(user: RegisteredUser, approved: boolean) {
    try {
      await updateAdminVendorStatus(user.id, approved ? 'APPROVED' : 'REJECTED')
      await Promise.all([loadUsers(), loadDashboard()])
      showToast(approved ? 'Vendor approved.' : 'Vendor rejected.')
    } catch (e) { setUserError(errorMessage(e, 'We could not update this vendor.')) }
  }

  async function updateProduct(product: AdminProduct) {
    const active = !product.active
    if (!window.confirm(`${active ? 'Activate' : 'Deactivate'} ${product.name}?`)) return
    setUpdatingProductId(product.id)
    try {
      await updateAdminProductStatus(product.id, active)
      await Promise.all([loadProducts(), loadDashboard()])
      showToast(active ? 'Product activated.' : 'Product deactivated.')
    } catch (e) { setProductError(errorMessage(e, 'We could not update this product.')) }
    finally { setUpdatingProductId(null) }
  }

  const overview = dashboard?.overview
  const revenueData = useMemo(() => dashboard?.revenueTrend.map((point) => ({
    date: new Date(point.date).toLocaleDateString(undefined, { month: 'short', day: 'numeric' }),
    revenue: Number(point.revenue),
    orders: point.orders,
  })) ?? [], [dashboard])

  return (
    <div className="space-y-8">
      <section className="rounded-3xl bg-ink px-6 py-10 text-white shadow-xl shadow-slate-300/40 sm:px-10 sm:py-12">
        <div className="flex flex-wrap items-end justify-between gap-6">
          <div><p className="text-sm font-semibold uppercase tracking-[0.2em] text-sky-200">Administration</p><h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Marketplace dashboard</h1><p className="mt-3 max-w-2xl text-slate-300">Business intelligence from marketplace records.</p></div>
          <label className="text-sm text-slate-300">Date range
            <select value={range} onChange={(event) => setRange(event.target.value)} className="ml-3 rounded-lg border border-slate-600 bg-slate-800 px-3 py-2 text-white">
              <option value="7d">Last 7 days</option><option value="30d">Last 30 days</option><option value="90d">Last 90 days</option><option value="all">All time</option>
              <option value="today">Today</option><option value="year">This year</option><option value="custom">Custom range</option>
            </select>
          </label>
          {range === 'custom' && <div className="flex gap-2"><label className="text-sm text-slate-300">From<input type="datetime-local" value={customFrom} onChange={(event) => setCustomFrom(event.target.value)} className="ml-2 rounded-lg bg-slate-800 px-2 py-2 text-white"/></label><label className="text-sm text-slate-300">To<input type="datetime-local" value={customTo} onChange={(event) => setCustomTo(event.target.value)} className="ml-2 rounded-lg bg-slate-800 px-2 py-2 text-white"/></label></div>}
        </div>
      </section>

      {dashboardLoading && <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{Array.from({ length: 8 }).map((_, index) => <div key={index} className="h-28 animate-pulse rounded-2xl bg-slate-200" />)}</div>}
      {!dashboardLoading && dashboardError && <ErrorPanel message={dashboardError} retry={loadDashboard} />}
      {!dashboardLoading && dashboard && overview && (
        <>
          <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <Kpi label="Gross sales" value={money(overview.grossSales)} icon={<CircleDollarSign />} />
            <Kpi label="Paid revenue" value={money(overview.paidRevenue)} />
            <Kpi label="Total orders" value={overview.totalOrders} icon={<ShoppingCart />} />
            <Kpi label="Delivered orders" value={overview.deliveredOrders} icon={<PackageCheck />} />
            <Kpi label="Pending orders" value={overview.pendingOrders} icon={<Clock3 />} />
            <Kpi label="Cancelled orders" value={overview.cancelledOrders} />
            <Kpi label="Total customers" value={overview.totalCustomers} icon={<Users />} />
            <Kpi label="Total vendors" value={overview.totalVendors} icon={<Store />} />
            <Kpi label="Approved vendors" value={overview.approvedVendors} />
            <Kpi label="Pending approvals" value={overview.pendingVendorApprovals} />
            <Kpi label="Active products" value={overview.activeProducts} icon={<Boxes />} />
            <Kpi label="Total users" value={overview.totalUsers} icon={<UserCheck />} />
            <Kpi label="Average order value" value={money(overview.averageOrderValue)} />
          </section>

          <div className="grid gap-6 xl:grid-cols-2">
            <ChartCard title="Gross sales over time" subtitle="Non-cancelled order totals">
              {revenueData.length ? <ResponsiveContainer width="100%" height={280}><AreaChart data={revenueData}><defs><linearGradient id="revenueFill" x1="0" y1="0" x2="0" y2="1"><stop offset="5%" stopColor="#2563eb" stopOpacity={0.35}/><stop offset="95%" stopColor="#2563eb" stopOpacity={0}/></linearGradient></defs><CartesianGrid strokeDasharray="3 3" vertical={false}/><XAxis dataKey="date" tick={{ fontSize: 12 }}/><YAxis tick={{ fontSize: 12 }}/><Tooltip formatter={(value) => money(Number(value))}/><Area type="monotone" dataKey="revenue" stroke="#2563eb" fill="url(#revenueFill)" /></AreaChart></ResponsiveContainer> : <EmptyState text="No sales have been recorded in this period." />}
            </ChartCard>
            <ChartCard title="Orders over time">
              {revenueData.length ? <ResponsiveContainer width="100%" height={280}><BarChart data={revenueData}><CartesianGrid strokeDasharray="3 3" vertical={false}/><XAxis dataKey="date" tick={{ fontSize: 12 }}/><YAxis allowDecimals={false}/><Tooltip/><Bar dataKey="orders" fill="#10b981" radius={[4, 4, 0, 0]} /></BarChart></ResponsiveContainer> : <EmptyState text="No orders have been recorded in this period." />}
            </ChartCard>
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <ChartCard title="Order status"><DistributionChart data={dashboard.orderStatusDistribution}/></ChartCard>
            <ChartCard title="Fulfillment status"><DistributionChart data={dashboard.fulfillmentStatusDistribution}/></ChartCard>
            <ChartCard title="Product categories"><DistributionChart data={dashboard.categoryDistribution}/></ChartCard>
          </div>

          <div className="grid gap-6 xl:grid-cols-2">
            <ChartCard title="Top-selling products">
              {dashboard.topProducts.length ? <div className="divide-y">{dashboard.topProducts.map((item) => <Ranking key={item.productId ?? item.name} name={item.name} detail={`${item.quantity} units · ${money(item.revenue)}`} />)}</div> : <EmptyState text="No product sales yet." />}
            </ChartCard>
            <ChartCard title="Top-performing vendors">
              {dashboard.topVendors.length ? <div className="divide-y">{dashboard.topVendors.map((item) => <Ranking key={item.vendorId ?? item.email} name={item.name ?? item.email ?? 'Vendor'} detail={`${item.orderCount} orders · ${money(item.revenue)}`} />)}</div> : <EmptyState text="No vendor sales yet." />}
            </ChartCard>
          </div>

          <div className="grid gap-6 xl:grid-cols-[1.5fr_1fr]">
            <DashboardSection title="Recent orders" page={orders} loading={loadingOrders} error={orderError} empty="No marketplace orders yet." onRetry={loadOrders} onPrevious={() => setOrderPage((v) => v - 1)} onNext={() => setOrderPage((v) => v + 1)}>
              {orders?.items.map((order) => <article key={order.orderId} className="p-5"><div className="flex flex-wrap items-start justify-between gap-3"><div><p className="font-semibold">Order #{order.orderId}</p>{order.customerEmail && <p className="text-sm text-slate-600">{order.customerEmail}</p>}<p className="text-sm text-slate-500">{new Date(order.createdAt).toLocaleString()}</p></div><span className="rounded-full bg-sky-50 px-3 py-1 text-xs font-semibold text-sky-700">{order.status}</span></div><p className="mt-3 text-right font-semibold">{money(order.totalAmount)}</p></article>)}
            </DashboardSection>
          </div>

          <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Kpi label="Inactive products" value={overview.inactiveProducts} />
            <Kpi label="Active customers" value={overview.activeCustomers} />
            <Kpi label="Low-stock products" value={overview.lowStockProducts} />
            <Kpi label="Out-of-stock products" value={overview.outOfStockProducts} />
          </section>
        </>
      )}

      <DashboardSection title="Users" page={users} loading={loadingUsers} error={userError} empty="No users found." onRetry={loadUsers} onPrevious={() => setUserPage((v) => v - 1)} onNext={() => setUserPage((v) => v + 1)}>
        {users?.items.map((user) => <article key={user.id} className="flex flex-wrap items-center justify-between gap-4 p-5"><div><p className="font-semibold">{user.email}</p><p className="mt-1 text-sm text-slate-500">{user.role}{user.role === 'VENDOR' ? ` · Vendor: ${user.vendorStatus ?? 'APPROVED'}` : ''}</p></div><div className="flex flex-wrap gap-2"><Status active={user.active}/>{user.role === 'VENDOR' && user.vendorStatus === 'PENDING' && <><button className="admin-button bg-emerald-700 text-white" onClick={() => void updateVendor(user, true)}>Approve</button><button className="admin-button border border-rose-300 text-rose-700" onClick={() => void updateVendor(user, false)}>Reject</button></>}<button disabled={updatingUserId === user.id} className="admin-button border border-slate-300 text-brand" onClick={() => void updateUser(user)}>{user.active ? 'Deactivate' : 'Activate'}</button></div></article>)}
      </DashboardSection>
      <DashboardSection title="Products" page={products} loading={loadingProducts} error={productError} empty="No products found." onRetry={loadProducts} onPrevious={() => setProductPage((v) => v - 1)} onNext={() => setProductPage((v) => v + 1)}>
        {products?.items.map((product) => <article key={product.id} className="flex flex-wrap items-center justify-between gap-4 p-5"><div><p className="font-semibold">{product.name}</p><p className="mt-1 text-sm text-slate-500">{product.category} · Vendor: {product.vendorEmail ?? 'Marketplace'}</p></div><div className="flex items-center gap-4"><Status active={product.active}/><button disabled={updatingProductId === product.id} className="admin-button border border-slate-300 text-brand" onClick={() => void updateProduct(product)}>{product.active ? 'Deactivate' : 'Activate'}</button></div></article>)}
      </DashboardSection>
    </div>
  )
}

function Kpi({ label, value, icon }: { label: string; value: number | string; icon?: ReactNode }) {
  return <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"><div className="flex items-center justify-between"><p className="text-sm font-medium text-slate-500">{label}</p>{icon && <span className="text-brand">{icon}</span>}</div><p className="mt-3 text-2xl font-semibold text-ink">{value}</p></div>
}

function ChartCard({ title, subtitle, children }: { title: string; subtitle?: string; children: ReactNode }) {
  return <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"><h2 className="text-lg font-semibold text-ink">{title}</h2>{subtitle && <p className="mt-1 text-sm text-slate-500">{subtitle}</p>}<div className="mt-4">{children}</div></section>
}

function DistributionChart({ data }: { data: { name: string; value: number }[] }) {
  if (!data.length) return <EmptyState text="No records for this distribution." />
  return <ResponsiveContainer width="100%" height={260}><PieChart><Pie data={data} dataKey="value" nameKey="name" innerRadius={55} outerRadius={90} paddingAngle={2}>{data.map((item, index) => <Cell key={item.name} fill={COLORS[index % COLORS.length]} />)}</Pie><Tooltip/></PieChart></ResponsiveContainer>
}

function Ranking({ name, detail }: { name: string; detail: string }) {
  return <div className="flex items-center justify-between gap-4 py-3"><p className="truncate font-medium">{name}</p><p className="shrink-0 text-sm text-slate-500">{detail}</p></div>
}

function EmptyState({ text }: { text: string }) {
  return <div className="flex min-h-36 items-center justify-center rounded-xl bg-slate-50 text-center text-sm text-slate-500">{text}</div>
}

function ErrorPanel({ message, retry }: { message: string; retry: () => Promise<void> }) {
  return <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-5 text-rose-800"><p>{message}</p><button className="mt-3 font-semibold underline" onClick={() => void retry()}>Try again</button></div>
}

function DashboardSection<T extends { items: unknown[]; page: number; totalElements: number; totalPages: number }>({ title, page, loading, error, empty, onRetry, onPrevious, onNext, children }: { title: string; page: T | null; loading: boolean; error: string | null; empty: string; onRetry: () => Promise<void>; onPrevious: () => void; onNext: () => void; children: ReactNode }) {
  return <section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"><div className="flex items-center justify-between border-b border-slate-100 px-6 py-5"><h2 className="text-xl font-semibold">{title}</h2>{!loading && page && <span className="text-sm text-slate-500">{page.totalElements} total</span>}</div>{loading && <div className="h-36 animate-pulse bg-slate-50"/>}{!loading && error && <ErrorPanel message={error} retry={onRetry}/>} {!loading && !error && page?.items.length === 0 && <p className="p-6 text-sm text-slate-600">{empty}</p>} {!loading && !error && page && page.items.length > 0 && <><div className="divide-y divide-slate-100">{children}</div>{page.totalPages > 1 && <nav className="flex items-center justify-between border-t px-6 py-4"><button disabled={page.page === 0} onClick={onPrevious} className="text-sm font-semibold text-brand disabled:opacity-50">Previous</button><span className="text-sm">Page {page.page + 1} of {page.totalPages}</span><button disabled={page.page >= page.totalPages - 1} onClick={onNext} className="text-sm font-semibold text-brand disabled:opacity-50">Next</button></nav>}</>}</section>
}

function Status({ active }: { active: boolean }) {
  return <span className={`rounded-full px-3 py-1 text-xs font-semibold ${active ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}`}>{active ? 'Active' : 'Inactive'}</span>
}
