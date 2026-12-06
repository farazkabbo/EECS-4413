import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getCart, updateCartItem, removeCartItem } from '../api/cart.js'
import { formatPrice } from '../utils/format.js'
import PriceBreakdown from '../components/ui/PriceBreakdown.jsx'

export default function CartPage() {
  const [cart, setCart] = useState(null)
  const [quantities, setQuantities] = useState({})
  const [error, setError] = useState('')
  const [busyItem, setBusyItem] = useState(null)

  async function refresh() {
    const nextCart = await getCart()
    setCart(nextCart)
    setQuantities(Object.fromEntries(nextCart.items.map((item) => [item.itemId, String(item.quantity)])))
  }

  useEffect(() => {
    refresh().catch((requestError) => setError(requestError.message))
  }, [])

  async function update(itemId) {
    setBusyItem(itemId)
    setError('')
    try {
      const updated = await updateCartItem(itemId, Number(quantities[itemId]))
      setCart(updated)
      setQuantities(Object.fromEntries(updated.items.map((item) => [item.itemId, String(item.quantity)])))
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusyItem(null)
    }
  }

  async function remove(itemId) {
    setBusyItem(itemId)
    setError('')
    try {
      const updated = await removeCartItem(itemId)
      setCart(updated)
      setQuantities(Object.fromEntries(updated.items.map((item) => [item.itemId, String(item.quantity)])))
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusyItem(null)
    }
  }

  if (error && !cart) return <p role="alert" className="rounded bg-red-50 p-4 text-red-700">{error}</p>
  if (!cart) return <p>Loading cart…</p>

  // Older API instances may not send `available`; only an explicit false means out of stock.
  // Checkout still revalidates stock on the server before it can start.
  const hasUnavailableItems = cart.items.some((item) => item.available === false)
  const hasPriceChanges = cart.items.some((item) => item.priceChanged)

  return (
    <div>
      <h1 className="text-3xl font-bold">Your cart</h1>
      {error && <p role="alert" className="mt-3 rounded bg-red-50 p-3 text-red-700">{error}</p>}
      {hasPriceChanges && (
        <p role="status" className="mt-4 rounded bg-amber-50 p-3 text-sm text-amber-900">
          Prices have changed since these items were added. Review the updated prices before checkout; you’ll be asked to accept the new total.
        </p>
      )}
      {hasUnavailableItems && (
        <p role="alert" className="mt-4 rounded bg-red-50 p-3 text-sm text-red-700">
          One or more items exceed current stock or are no longer available. Update or remove them to continue.
        </p>
      )}
      {cart.items.length === 0 ? (
        <p className="mt-6">Your cart is empty. <Link className="text-brand underline" to="/vehicles">Browse vehicles</Link></p>
      ) : (
        <div className="mt-6 space-y-3">
          {cart.items.map((item) => (
            <div key={item.itemId} className="flex flex-wrap items-center justify-between gap-3 rounded-xl border bg-white p-4">
              <div className="min-w-48">
                <h2 className="font-semibold">{item.title}</h2>
                <p className="text-sm text-slate-500">{item.options.join(' / ') || 'Standard configuration'} · {formatPrice(item.unitPrice)}</p>
                {item.priceChanged && <p className="text-sm text-amber-800">Price updated</p>}
                {item.available === false && <p className="text-sm text-red-700">Unavailable in this quantity</p>}
              </div>
              <label className="text-sm">Quantity
                <input aria-label={`Quantity for ${item.title}`} type="number" min="0" value={quantities[item.itemId] ?? item.quantity}
                  onChange={(event) => setQuantities((current) => ({ ...current, [item.itemId]: event.target.value }))}
                  className="ml-2 w-20 rounded border p-2" />
              </label>
              <strong>{formatPrice(item.lineTotal)}</strong>
              <button disabled={busyItem === item.itemId} onClick={() => update(item.itemId)} className="text-sm text-brand underline disabled:opacity-50">
                {busyItem === item.itemId ? 'Updating…' : 'Update'}
              </button>
              <button disabled={busyItem === item.itemId} onClick={() => remove(item.itemId)} className="text-sm text-red-700 underline disabled:opacity-50">
                Remove
              </button>
            </div>
          ))}
          <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl bg-slate-900 p-5 text-white">
            <PriceBreakdown subtotal={cart.subtotal} tax={cart.tax} total={cart.total}
              taxLabel={cart.taxLabel} taxRate={cart.taxRate} className="min-w-64" />
            {hasUnavailableItems ? (
              <button disabled className="rounded bg-white/50 px-4 py-2 font-semibold text-slate-700">Checkout unavailable</button>
            ) : (
              <Link to="/checkout" className="rounded bg-white px-4 py-2 font-semibold text-slate-900">Checkout</Link>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
