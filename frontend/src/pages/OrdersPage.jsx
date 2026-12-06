import { Link } from 'react-router-dom'
import { getMyOrders } from '../api/orders.js'
import { useAuth } from '../context/AuthContext.jsx'
import { useApi } from '../hooks/useApi.js'
import { formatPrice } from '../utils/format.js'
import PriceBreakdown from '../components/ui/PriceBreakdown.jsx'
import ErrorMessage from '../components/ui/ErrorMessage.jsx'
import Spinner from '../components/ui/Spinner.jsx'

export default function OrdersPage() {
  const { user } = useAuth()
  const { data: orders, loading, error } = useApi(getMyOrders, [user?.id])

  if (!user) {
    return (
      <section className="mx-auto max-w-3xl rounded-xl border bg-white p-6">
        <h1 className="text-3xl font-bold">My purchases</h1>
        <p className="mt-3">Sign in to see your receipts and purchased vehicles.</p>
        <Link className="mt-3 inline-block text-brand underline" to="/login" state={{ from: '/orders' }}>Sign in</Link>
      </section>
    )
  }

  return (
    <main className="mx-auto max-w-4xl">
      <h1 className="text-3xl font-bold">My purchases</h1>
      <p className="mt-2 text-slate-600">Your completed orders and the vehicles included in each purchase.</p>
      {loading && <div className="mt-5"><Spinner /></div>}
      <ErrorMessage error={error} />
      {!loading && !error && orders?.length === 0 && (
        <p className="mt-6 rounded-xl border bg-white p-5">You have no completed purchases yet. <Link className="text-brand underline" to="/vehicles">Browse vehicles</Link></p>
      )}
      <div className="mt-6 space-y-4">
        {orders?.map((order) => (
          <article key={order.orderId} className="rounded-xl border bg-white p-5">
            <div className="flex flex-wrap items-start justify-between gap-3 border-b pb-3">
              <div>
                <h2 className="text-lg font-semibold">Order #{order.orderId}</h2>
                <p className="text-sm text-slate-600">Purchased {new Date(order.createdAt).toLocaleString()}</p>
              </div>
              <div className="text-right">
                <PriceBreakdown subtotal={order.subtotal} tax={order.tax} total={order.total} className="text-sm" />
                <p className="text-sm text-green-700">{order.status}</p>
              </div>
            </div>
            <ul className="divide-y">
              {order.items.map((item, index) => (
                <li key={`${item.vehicleId}-${index}`} className="flex flex-wrap items-center justify-between gap-3 py-4">
                  <div>
                    <Link className="font-semibold text-brand underline" to={`/vehicles/${item.vehicleId}`}>
                      {item.modelYear} {item.title}{item.trim ? ` ${item.trim}` : ''}
                    </Link>
                    <p className="text-sm text-slate-600">Quantity: {item.quantity}{item.optionsSummary ? ` · ${item.optionsSummary}` : ''}</p>
                  </div>
                  <p className="text-sm">{formatPrice(item.unitPrice)} each</p>
                </li>
              ))}
            </ul>
          </article>
        ))}
      </div>
    </main>
  )
}
