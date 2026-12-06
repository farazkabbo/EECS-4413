import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { confirmShipping, placeOrder, startCheckout } from '../api/cart.js'
import { formatPrice } from '../utils/format.js'
import PriceBreakdown from '../components/ui/PriceBreakdown.jsx'

const addressFields = [
  ['street', 'Street address', true],
  ['city', 'City', true],
  ['province', 'Province / state', true],
  ['country', 'Country', false],
  ['postalCode', 'Postal code', true],
  ['phone', 'Phone (optional)', false],
]

const cardFields = {
  holderName: '',
  cardNumber: '',
  expiry: '',
  cvv: '',
}

function describeShippingError(error) {
  const fieldMessages = Object.entries(error.fieldErrors ?? {})
    .map(([field, message]) => `${field}: ${message}`)
  return fieldMessages.length
    ? `${error.message}. ${fieldMessages.join('. ')}`
    : error.message
}

export default function CheckoutPage() {
  const [state, setState] = useState(null)
  const [shipping, setShipping] = useState(null)
  const [shippingConfirmed, setShippingConfirmed] = useState(false)
  const [priceAccepted, setPriceAccepted] = useState(false)
  const [card, setCard] = useState(cardFields)
  const [message, setMessage] = useState('')
  const [completedOrder, setCompletedOrder] = useState(null)
  const [shippingError, setShippingError] = useState('')
  const [paymentError, setPaymentError] = useState('')
  const [busy, setBusy] = useState(false)
  useEffect(() => {
    startCheckout()
      .then((checkout) => {
        setState(checkout)
        setShipping(checkout.defaultShipping ?? {
          street: '',
          city: '',
          province: 'ON',
          country: 'Canada',
          postalCode: '',
          phone: '',
        })
      })
      .catch((error) => setShippingError(error.message))
  }, [])

  function updateShipping(field, value) {
    setShipping((current) => ({ ...current, [field]: value }))
    setShippingConfirmed(false)
    setMessage('')
    setPaymentError('')
    setShippingError('')
  }

  async function submitShipping(event) {
    event.preventDefault()
    if (!state || busy) return
    if (state.priceChanged && !priceAccepted) {
      setShippingError('Review and accept the updated total before confirming shipping.')
      return
    }

    setBusy(true)
    setShippingError('')
    setPaymentError('')
    setMessage('')
    try {
      await confirmShipping(state.checkoutId, shipping, priceAccepted)
      setShippingConfirmed(true)
    } catch (error) {
      setShippingConfirmed(false)
      setShippingError(describeShippingError(error))
    } finally {
      setBusy(false)
    }
  }

  async function submitPayment(event) {
    event.preventDefault()
    if (!shippingConfirmed) {
      setShippingError('Confirm a valid shipping address before continuing to payment.')
      return
    }
    if (!state || busy) return

    setBusy(true)
    setPaymentError('')
    setMessage('')
    try {
      const result = await placeOrder(state.checkoutId, card)
      setMessage(result.message)
      if (result.success) setCompletedOrder(result)
    } catch (error) {
      setPaymentError(error.message)
    } finally {
      setBusy(false)
      setCard(cardFields)
    }
  }

  if (shippingError && !state) {
    return <p role="alert" className="rounded bg-red-50 p-4 text-red-700">{shippingError}</p>
  }
  if (!state || !shipping) return <p>Loading checkout…</p>

  return (
    <div className="mx-auto max-w-3xl">
      <h1 className="text-3xl font-bold">Checkout</h1>
      {completedOrder && (
        <section role="status" className="mt-4 rounded-xl border border-green-200 bg-green-50 p-5 text-green-900">
          <h2 className="text-xl font-semibold">Order Successfully Completed.</h2>
          <p className="mt-1">Order #{completedOrder.orderId} is saved in your purchases.</p>
          <ul className="mt-3 list-inside list-disc">
            {state.cart.items.map((item) => (
              <li key={item.itemId}>
                <Link className="font-medium underline" to={`/vehicles/${item.vehicleId}`}>
                  {item.title} × {item.quantity}
                </Link>
              </li>
            ))}
          </ul>
          <Link className="mt-4 inline-block rounded bg-brand px-4 py-2 font-semibold text-white" to="/orders">
            View my purchases
          </Link>
        </section>
      )}
      {message && !completedOrder && (
        <p role="status" className={`mt-4 rounded p-4 ${
          message.startsWith('Order') ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'
        }`}>{message}</p>
      )}

      <section className="mt-6 rounded-xl border bg-white p-5">
        <h2 className="text-xl font-semibold">Order summary</h2>
        {state.cart.items.map((item) => (
          <div key={item.itemId} className="flex justify-between border-b py-3">
            <span>{item.title} × {item.quantity}</span>
            <span>{formatPrice(item.lineTotal)}</span>
          </div>
        ))}
        <PriceBreakdown subtotal={state.cart.subtotal} tax={state.cart.tax} total={state.cart.total}
          taxLabel={state.cart.taxLabel} taxRate={state.cart.taxRate} className="ml-auto mt-4 max-w-sm text-lg" />
        {state.priceChanged && (
          <p role="alert" className="mt-3 rounded bg-amber-50 p-3 text-sm text-amber-900">
            A vehicle or option price changed since it was added. Review the updated total and accept it below.
          </p>
        )}
      </section>

      {!completedOrder && <form onSubmit={submitShipping} className="mt-6 space-y-4 rounded-xl border bg-white p-5">
        <fieldset disabled={busy || shippingConfirmed}>
          <legend className="text-xl font-semibold">Shipping address</legend>
          <div className="mt-3 grid gap-3 sm:grid-cols-2">
            {addressFields.map(([field, label, required]) => (
              <label key={field} className="grid gap-1 text-sm font-medium">
                {label}
                <input
                  name={field}
                  required={required}
                  maxLength={field === 'street' ? 120 : field === 'city' ? 60 : field === 'province' ? 40 : field === 'country' ? 40 : undefined}
                  value={shipping[field] ?? ''}
                  onChange={(event) => updateShipping(field, event.target.value)}
                  className="rounded border p-2"
                />
              </label>
            ))}
          </div>
        </fieldset>
        {shippingError && (
          <p role="alert" className="rounded bg-red-50 p-3 text-sm text-red-700">{shippingError}</p>
        )}
        {state.priceChanged && (
          <label className="flex items-start gap-2 text-sm">
            <input type="checkbox" checked={priceAccepted} onChange={(event) => setPriceAccepted(event.target.checked)} />
            I accept the updated order total shown above.
          </label>
        )}
        {shippingConfirmed ? (
          <div className="flex flex-wrap items-center gap-3">
            <p role="status" className="text-sm text-green-700">Shipping address confirmed.</p>
            <button type="button" onClick={() => setShippingConfirmed(false)}
                    className="text-sm text-brand underline">Edit address</button>
          </div>
        ) : (
          <button disabled={busy} className="rounded bg-brand px-4 py-3 font-semibold text-white disabled:opacity-50">
            {busy ? 'Validating address…' : state.priceChanged ? 'Accept total and confirm shipping' : 'Confirm shipping address'}
          </button>
        )}
      </form>}

      {shippingConfirmed && !completedOrder && (
        <form onSubmit={submitPayment} className="mt-6 space-y-5 rounded-xl border bg-white p-5">
          <fieldset>
            <legend className="text-xl font-semibold">Payment</legend>
            <div className="mt-3 grid gap-3 sm:grid-cols-2">
              <label className="grid gap-1 text-sm font-medium sm:col-span-2">
                Cardholder name
                <input required autoComplete="cc-name" value={card.holderName}
                       onChange={(event) => setCard({ ...card, holderName: event.target.value })}
                       className="rounded border p-2" />
              </label>
              <label className="grid gap-1 text-sm font-medium">
                Card number
                <input required inputMode="numeric" autoComplete="cc-number" pattern="[0-9]{13,19}"
                       value={card.cardNumber}
                       onChange={(event) => setCard({ ...card, cardNumber: event.target.value })}
                       className="rounded border p-2" />
              </label>
              <label className="grid gap-1 text-sm font-medium">
                Expiry (MM/YY)
                <input required autoComplete="cc-exp" placeholder="MM/YY" value={card.expiry}
                       onChange={(event) => setCard({ ...card, expiry: event.target.value })}
                       className="rounded border p-2" />
              </label>
              <label className="grid gap-1 text-sm font-medium">
                CVV
                <input required inputMode="numeric" autoComplete="cc-csc" pattern="[0-9]{3,4}"
                       value={card.cvv}
                       onChange={(event) => setCard({ ...card, cvv: event.target.value })}
                       className="rounded border p-2" />
              </label>
            </div>
            <p className="mt-2 text-xs text-slate-500">
              Card details are used for this authorization only and are not stored.
            </p>
          </fieldset>
          {paymentError && <p role="alert" className="rounded bg-red-50 p-3 text-sm text-red-700">{paymentError}</p>}
          <button disabled={busy || !shippingConfirmed}
                  className="w-full rounded bg-brand py-3 font-semibold text-white disabled:opacity-50">
            {busy ? 'Processing payment…' : 'Place order'}
          </button>
        </form>
      )}
      <Link className="mt-4 inline-block text-brand underline" to="/cart">Back to cart</Link>
    </div>
  )
}
