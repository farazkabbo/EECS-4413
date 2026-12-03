import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { submitReview } from '../../api/vehicles.js'
import { useAuth } from '../../context/AuthContext.jsx'

const emptyReview = {
  rating: 0,
  winterRangeKm: '',
  winterRangeNotes: '',
  homeChargingNotes: '',
  softwareUpdateNotes: '',
  overallSatisfaction: 0,
  comment: '',
}

function StarPicker({ label, value, onChange }) {
  return (
    <fieldset>
      <legend className="text-sm font-medium">{label}</legend>
      <div className="mt-1 flex gap-1" role="group" aria-label={label}>
        {[1, 2, 3, 4, 5].map((star) => (
          <button
            key={star}
            type="button"
            aria-label={`${star} out of 5 stars`}
            aria-pressed={value === star}
            onClick={() => onChange(star)}
            className={`text-2xl leading-none ${star <= value ? 'text-amber-500' : 'text-slate-300'} focus-visible:outline focus-visible:outline-2 focus-visible:outline-brand`}
          >
            ★
          </button>
        ))}
      </div>
    </fieldset>
  )
}

export default function ReviewForm({ vehicleId, onSubmitted }) {
  const { user } = useAuth()
  const location = useLocation()
  const [review, setReview] = useState(emptyReview)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [busy, setBusy] = useState(false)

  function update(field, value) {
    setReview((current) => ({ ...current, [field]: value }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    if (review.rating < 1 || review.overallSatisfaction < 1) {
      setError('Choose a star rating for both questions before submitting.')
      return
    }
    setBusy(true)

    try {
      const saved = await submitReview(vehicleId, {
        ...review,
        winterRangeKm: review.winterRangeKm === '' ? null : Number(review.winterRangeKm),
      })
      setReview(emptyReview)
      setSuccess('Your review was submitted.')
      onSubmitted?.(saved)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  if (!user) {
    return (
      <section className="rounded-xl border border-slate-200 bg-white p-5">
        <h2 className="text-xl font-semibold">Write an owner review</h2>
        <p className="mt-2 text-sm text-slate-600">
          <Link className="text-brand underline" to="/login" state={{ from: location }}>
            Sign in
          </Link> to check whether your account has purchased this vehicle and can submit a review.
        </p>
      </section>
    )
  }

  const inputClass = 'w-full rounded border border-slate-300 p-2'

  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5">
      <h2 className="text-xl font-semibold">Write an owner review</h2>
      {error && <p role="alert" className="mt-3 rounded bg-red-50 p-3 text-sm text-red-700">{error}</p>}
      {success && <p role="status" className="mt-3 rounded bg-green-50 p-3 text-sm text-green-700">{success}</p>}
      <form onSubmit={submit} className="mt-4 space-y-4">
        <StarPicker label="Vehicle rating" value={review.rating} onChange={(value) => update('rating', value)} />
        <label className="block text-sm font-medium">
          Winter range (km, optional)
          <input className={`mt-1 ${inputClass}`} type="number" min="0" max="2000" value={review.winterRangeKm} onChange={(event) => update('winterRangeKm', event.target.value)} />
        </label>
        <label className="block text-sm font-medium">
          Winter range notes
          <textarea required maxLength="500" className={`mt-1 ${inputClass}`} value={review.winterRangeNotes} onChange={(event) => update('winterRangeNotes', event.target.value)} />
        </label>
        <label className="block text-sm font-medium">
          Home charging experience
          <textarea required maxLength="500" className={`mt-1 ${inputClass}`} value={review.homeChargingNotes} onChange={(event) => update('homeChargingNotes', event.target.value)} />
        </label>
        <label className="block text-sm font-medium">
          Software update experience
          <textarea required maxLength="500" className={`mt-1 ${inputClass}`} value={review.softwareUpdateNotes} onChange={(event) => update('softwareUpdateNotes', event.target.value)} />
        </label>
        <StarPicker label="Overall satisfaction" value={review.overallSatisfaction} onChange={(value) => update('overallSatisfaction', value)} />
        <label className="block text-sm font-medium">
          Additional comments (optional)
          <textarea maxLength="1000" className={`mt-1 ${inputClass}`} value={review.comment} onChange={(event) => update('comment', event.target.value)} />
        </label>
        <button disabled={busy} className="rounded bg-brand px-5 py-2 font-semibold text-white disabled:opacity-50">
          {busy ? 'Submitting…' : 'Submit review'}
        </button>
      </form>
    </section>
  )
}
