import { useEffect, useState } from 'react'
import { dashboard, salesReport, usageReport } from '../../api/services.js'
import { useAuth } from '../../context/AuthContext.jsx'
import { useApi } from '../../hooks/useApi.js'
import ErrorMessage from '../../components/ui/ErrorMessage.jsx'
import Spinner from '../../components/ui/Spinner.jsx'
import { formatPrice } from '../../utils/format.js'

const card = 'rounded-xl border border-slate-200 bg-white p-5'
const field = 'mt-1 rounded-md border border-slate-300 px-3 py-2'
const today = new Date()
const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

function Stat({ label, value }) {
  return <div className={card}><p className="text-sm text-slate-500">{label}</p><p className="mt-1 text-3xl font-bold">{value}</p></div>
}

function Bars({ data, max, color = 'bg-brand', suffix = '' }) {
  const entries = Object.entries(data ?? {})
  if (!entries.length) return <p className="text-sm text-slate-500">No data yet.</p>
  const top = max ?? Math.max(1, ...entries.map(([, v]) => v))
  return (
    <ul className="space-y-2">
      {entries.map(([name, value]) => (
        <li key={name} className="grid grid-cols-[12rem_1fr_3.5rem] items-center gap-3 text-sm">
          <span className="truncate">{name}</span>
          <span className="h-2.5 rounded-full bg-slate-100">
            <span className={`block h-2.5 rounded-full ${color}`} style={{ width: `${Math.min(100, (value / top) * 100)}%` }} />
          </span>
          <span className="text-right font-semibold">{value}{suffix}</span>
        </li>
      ))}
    </ul>
  )
}

// UC-19 real-time dashboard: refreshes every 30 s.
function DashboardTab() {
  const [tick, setTick] = useState(0)
  useEffect(() => { const t = setInterval(() => setTick((n) => n + 1), 30000); return () => clearInterval(t) }, [])
  const { data, loading, error } = useApi(() => dashboard(), [tick])
  if (loading && !data) return <Spinner />
  if (error) return <ErrorMessage error={error} />
  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between text-sm text-slate-500">
        <span>Snapshot generated {new Date(data.generatedAt).toLocaleTimeString('en-CA')} (auto-refresh every 30 s)</span>
        <button onClick={() => setTick((n) => n + 1)} className="text-brand underline">Refresh now</button>
      </div>
      <div className="grid gap-4 sm:grid-cols-3">
        <Stat label="Views (30 days)" value={data.funnel?.VIEW ?? 0} />
        <Stat label="Added to cart (30 days)" value={data.funnel?.CART ?? 0} />
        <Stat label="Purchases (30 days)" value={data.funnel?.PURCHASE ?? 0} />
      </div>
      <div className="grid gap-6 lg:grid-cols-2">
        <section className={card}><h2 className="mb-3 text-lg font-semibold">Demand forecast by model</h2><Bars data={data.demandForecastByModel} /></section>
        <section className={card}><h2 className="mb-3 text-lg font-semibold">Battery health by vehicle</h2><Bars data={data.batteryHealthByVehicle} max={100} color="bg-green-600" suffix="%" /></section>
        <section className={`${card} lg:col-span-2`}><h2 className="mb-3 text-lg font-semibold">Browsing in the last 24 hours</h2><Bars data={data.browsingLast24h} color="bg-amber-500" /></section>
      </div>
    </div>
  )
}

// UC-17 monthly sales report.
function SalesTab() {
  const [form, setForm] = useState({ year: today.getFullYear(), month: today.getMonth() + 1 })
  const [query, setQuery] = useState(form)
  const { data, loading, error } = useApi(() => salesReport(query.year, query.month), [query.year, query.month])
  return (
    <div className="space-y-4">
      <form className="flex flex-wrap items-end gap-3" onSubmit={(e) => { e.preventDefault(); setQuery(form) }}>
        <label className="text-sm font-medium">Year<input className={`${field} block w-28`} type="number" min="2000" max="2100" value={form.year} onChange={(e) => setForm({ ...form, year: Number(e.target.value) })} /></label>
        <label className="text-sm font-medium">Month<input className={`${field} block w-24`} type="number" min="1" max="12" value={form.month} onChange={(e) => setForm({ ...form, month: Number(e.target.value) })} /></label>
        <button className="rounded-lg bg-brand px-4 py-2 font-semibold text-white">Show report</button>
      </form>
      {loading && <Spinner />}
      <ErrorMessage error={error} />
      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-2"><Stat label="Vehicles sold" value={data.vehiclesSold} /><Stat label="Revenue" value={formatPrice(data.revenue)} /></div>
          <div className={`${card} overflow-x-auto`}>
            <table className="w-full text-left text-sm">
              <thead><tr className="border-b"><th className="py-2">Vehicle</th><th className="py-2 text-right">Qty</th><th className="py-2 text-right">Revenue</th></tr></thead>
              <tbody>
                {data.lines.length === 0 && <tr><td colSpan="3" className="py-3 text-slate-500">No completed orders this month.</td></tr>}
                {data.lines.map((l) => <tr key={l.vehicleId} className="border-b last:border-0"><td className="py-2">{l.title}</td><td className="py-2 text-right">{l.quantity}</td><td className="py-2 text-right">{formatPrice(l.revenue)}</td></tr>)}
              </tbody>
            </table>
          </div>
        </>
      )}
    </div>
  )
}

// UC-18 website usage report.
function UsageTab() {
  const [form, setForm] = useState({ from: `${today.getFullYear()}-01-01`, to: iso(today) })
  const [query, setQuery] = useState(form)
  const { data, loading, error } = useApi(() => usageReport(query.from, query.to), [query.from, query.to])
  return (
    <div className="space-y-4">
      <form className="flex flex-wrap items-end gap-3" onSubmit={(e) => { e.preventDefault(); setQuery(form) }}>
        <label className="text-sm font-medium">From<input className={`${field} block`} type="date" value={form.from} onChange={(e) => setForm({ ...form, from: e.target.value })} required /></label>
        <label className="text-sm font-medium">To<input className={`${field} block`} type="date" value={form.to} onChange={(e) => setForm({ ...form, to: e.target.value })} required /></label>
        <button className="rounded-lg bg-brand px-4 py-2 font-semibold text-white">Show report</button>
      </form>
      {loading && <Spinner />}
      <ErrorMessage error={error} />
      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-3"><Stat label="Views" value={data.views} /><Stat label="Cart additions" value={data.cartAdditions} /><Stat label="Purchases" value={data.purchases} /></div>
          <section className={card}><h2 className="mb-3 text-lg font-semibold">Views by vehicle</h2><Bars data={data.viewsByVehicle} /></section>
        </>
      )}
    </div>
  )
}

const TABS = { dashboard: 'Live dashboard', sales: 'Sales report', usage: 'Usage report' }

export default function AdminDashboardPage() {
  const { isAdmin } = useAuth()
  const [tab, setTab] = useState('dashboard')
  if (!isAdmin) return <p className="text-slate-500">Administrators only. Please sign in with an admin account.</p>
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold">Admin dashboard</h1>
        <p className="mt-1 text-slate-600">Sales and usage reports plus a live analytics snapshot.</p>
      </div>
      <div className="flex gap-2" role="tablist">
        {Object.entries(TABS).map(([key, label]) => (
          <button key={key} role="tab" aria-selected={tab === key} onClick={() => setTab(key)}
                  className={`rounded-lg border px-4 py-2 text-sm font-semibold ${tab === key ? 'border-brand bg-brand text-white' : 'border-slate-300 text-slate-700'}`}>
            {label}
          </button>
        ))}
      </div>
      {tab === 'dashboard' && <DashboardTab />}
      {tab === 'sales' && <SalesTab />}
      {tab === 'usage' && <UsageTab />}
    </div>
  )
}