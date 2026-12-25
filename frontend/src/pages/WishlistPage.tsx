import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getWishlist, removeWishlist } from '../api/marketplace'
import type { Product } from '../types/product'
import { ProductImage } from '../components/ProductImage'

export function WishlistPage() {
  const [products, setProducts] = useState<Product[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  async function load() {
    setLoading(true)
    try { setProducts(await getWishlist()) } catch { setError('We could not load your wishlist.') } finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  async function remove(productId: number) {
    try { setProducts(await removeWishlist(productId)) } catch { setError('We could not update your wishlist.') }
  }

  if (loading) return <div className="h-48 animate-pulse rounded-3xl bg-white" />
  return (
    <section className="space-y-6">
      <div><p className="text-sm font-semibold text-brand">Customer account</p><h1 className="mt-2 text-3xl font-semibold">My wishlist</h1></div>
      {error && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-900">{error}</div>}
      {products.length === 0 ? <div className="rounded-3xl border border-dashed border-slate-300 bg-white p-12 text-center"><p className="font-semibold">Your wishlist is empty.</p><Link className="mt-5 inline-flex rounded-xl bg-brand px-5 py-3 text-sm font-semibold text-white" to="/products">Browse products</Link></div> :
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">{products.map((product) => <article key={product.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
          <Link to={`/products/${product.id}`}><ProductImage imageUrl={product.imageUrl} category={product.category} name={product.name} className="h-44 w-full rounded-xl object-cover" /><h2 className="mt-4 font-semibold">{product.name}</h2></Link>
          <button type="button" onClick={() => void remove(product.id)} className="mt-4 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-brand">Remove</button>
        </article>)}</div>}
    </section>
  )
}
