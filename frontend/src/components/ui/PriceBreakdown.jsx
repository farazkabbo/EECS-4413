import { formatExactPrice as formatPrice } from '../../utils/format.js'

// Subtotal, sales tax and total for a cart or an order.
// taxLabel/taxRate are optional (orders only carry the amounts).
export default function PriceBreakdown({ subtotal, tax, total, taxLabel = 'Tax', taxRate, className = '' }) {
  const rate = taxRate != null ? ` (${Number((Number(taxRate) * 100).toFixed(2))}%)` : ''
  return (
    <dl className={`grid grid-cols-[1fr_auto] gap-x-6 gap-y-1 ${className}`}>
      <dt>Subtotal</dt>
      <dd className="text-right">{formatPrice(subtotal)}</dd>
      <dt>{taxLabel}{rate}</dt>
      <dd className="text-right">{formatPrice(tax)}</dd>
      <dt className="border-t border-current/20 pt-1 font-bold">Total</dt>
      <dd className="border-t border-current/20 pt-1 text-right font-bold">{formatPrice(total)}</dd>
    </dl>
  )
}
