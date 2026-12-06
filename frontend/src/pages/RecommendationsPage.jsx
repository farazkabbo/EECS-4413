import { useState } from 'react'
import { Link } from 'react-router-dom'
import { recommend } from '../api/services.js'
import { getVehicleShapes } from '../api/vehicles.js'
import { useApi } from '../hooks/useApi.js'
import ErrorMessage from '../components/ui/ErrorMessage.jsx'
import Spinner from '../components/ui/Spinner.jsx'
import VehicleImage from '../components/vehicles/VehicleImage.jsx'
import { formatPrice, vehicleTitle } from '../utils/format.js'

const fieldClass = 'mt-1 w-full rounded-md border border-slate-300 px-3 py-2'

export default function RecommendationsPage() {
  const [results, setResults] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const { data: shapes, loading: shapesLoading, error: shapesError } = useApi(getVehicleShapes, [])

  async function handleSubmit(event) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError(null)
    setResults(null)
    try {
      const maxBudget = form.get('maxBudget')
      const seatsNeeded = form.get('seatsNeeded')
      const matches = await recommend({
        dailyCommuteKm: Number(form.get('dailyCommuteKm')),
        homeCharging: form.get('homeCharging') === 'on',
        seatsNeeded: seatsNeeded ? Number(seatsNeeded) : null,
        maxBudget: maxBudget ? Number(maxBudget) : null,
        preferredShape: form.get('preferredShape') || null,
        notes: form.get('notes')?.trim() || null,
      })
      setResults(matches)
    } catch (requestError) {
      setError(requestError)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-3xl font-bold">Find your EV match</h1>
        <p className="mt-1 text-slate-600">
          Tell us how you drive. We score every available vehicle on commute range, seating, budget and body shape,
          then Claude, our AI assistant, picks your best matches and explains why.
        </p>
      </header>

      <form className="grid gap-4 rounded-xl border border-slate-200 bg-white p-5 sm:grid-cols-2 lg:grid-cols-3"
            onSubmit={handleSubmit}>
        <label className="text-sm font-medium">Daily commute distance (km)
          <input className={fieldClass} type="number" name="dailyCommuteKm" min="0" max="1000"
                 defaultValue="40" required />
        </label>
        <label className="text-sm font-medium">Seats needed (optional)
          <select className={fieldClass} name="seatsNeeded" defaultValue="">
            <option value="">No preference</option>
            {[2, 3, 4, 5, 6, 7, 8, 9].map((seats) => <option key={seats} value={seats}>{seats} or more</option>)}
          </select>
        </label>
        <label className="text-sm font-medium">Maximum budget (CAD, optional)
          <input className={fieldClass} type="number" name="maxBudget" min="0" step="100"
                 placeholder="No limit" />
        </label>
        <label className="text-sm font-medium">Preferred body shape (optional)
          <select className={fieldClass} name="preferredShape" defaultValue="" disabled={shapesLoading}>
            <option value="">No preference</option>
            {(shapes ?? []).map((shape) => <option key={shape} value={shape}>{shape.toLowerCase()}</option>)}
          </select>
        </label>
        <label className="text-sm font-medium sm:col-span-2 lg:col-span-3">Anything else we should know? (optional)
          <textarea className={fieldClass} name="notes" rows="2" maxLength="300"
                    placeholder="For example: I tow a small trailer, I mostly drive in the city, I want the cheapest option" />
        </label>
        <label className="flex items-center gap-2 self-end pb-2 text-sm">
          <input type="checkbox" name="homeCharging" defaultChecked />
          I can charge at home
        </label>
        <div className="self-end">
          <button disabled={busy || shapesLoading}
                  className="rounded-lg bg-brand px-4 py-2 font-semibold text-white disabled:opacity-50">
            {busy ? 'Finding matches…' : 'Get recommendations'}
          </button>
        </div>
      </form>

      <ErrorMessage error={shapesError} />
      {error && <ErrorMessage error={error} />}
      {busy && (
        <div className="flex items-center gap-3 text-sm text-slate-600" role="status">
          <Spinner /> Finding your matches. This can take up to 20 seconds.
        </div>
      )}
      {results && results.length === 0 && (
        <p className="rounded-lg bg-slate-50 p-5 text-slate-600">
          No vehicles are currently available to match this profile.
        </p>
      )}
      {results?.length > 0 && (
        <section className="space-y-4" aria-live="polite">
          <h2 className="text-xl font-semibold">Your best matches</h2>
          <ol className="space-y-3">
            {results.map((match, index) => (
              <li key={match.vehicle.id} className="flex flex-col gap-4 rounded-xl border border-slate-200 bg-white p-5 sm:flex-row">
                <Link to={`/vehicles/${match.vehicle.id}`} className="shrink-0 sm:w-48">
                  <VehicleImage vehicle={match.vehicle} className="rounded-lg" />
                </Link>
                <div className="flex-1">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <p className="flex flex-wrap items-center gap-2 text-sm font-medium text-brand">
                      Match #{index + 1} · {match.score}/100
                      {match.source === 'claude'
                        ? <span className="rounded-full bg-brand/10 px-2 py-0.5 text-xs font-semibold text-brand">Picked by Claude</span>
                        : <span className="rounded-full bg-slate-100 px-2 py-0.5 text-xs font-semibold text-slate-600">Rule-based match</span>}
                    </p>
                    <h3 className="mt-1 text-lg font-semibold">{vehicleTitle(match.vehicle)}</h3>
                    <p className="mt-1 text-sm text-slate-600">{match.reason}</p>
                  </div>
                  <div className="text-right">
                    <p className="font-semibold">{formatPrice(match.vehicle.dealPrice ?? match.vehicle.price)}</p>
                    <Link className="mt-2 inline-block text-sm text-brand underline"
                          to={`/vehicles/${match.vehicle.id}`}>View details</Link>
                  </div>
                </div>
                <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-sm text-slate-600">
                  <span>{match.vehicle.rangeKm} km range</span>
                  <span>{match.vehicle.condition.toLowerCase()}</span>
                  <span>{match.vehicle.shape.toLowerCase()}</span>
                </div>
                </div>
              </li>
            ))}
          </ol>
        </section>
      )}
    </div>
  )
}
