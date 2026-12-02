import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { getReviews, submitReview } from '../../api/vehicles.js'
import { useApi } from '../../hooks/useApi.js'
import ErrorMessage from '../ui/ErrorMessage.jsx'
import Spinner from '../ui/Spinner.jsx'

const fieldClass = 'mt-1 w-full rounded-md border border-slate-300 px-3 py-2'

export default function VehicleReviews({ vehicleId }) {
  const { user } = useAuth()
  const [revision, setRevision] = useState(0)
  const [submitError, setSubmitError] = useState('')
  const [submitMessage, setSubmitMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const { data: reviews, loading, error } = useApi(() => getReviews(vehicleId), [vehicleId, revision])

  async function handleSubmit(event) {
    event.preventDefault()
    const formElement = event.currentTarget
    setBusy(true)
    setSubmitError('')
    setSubmitMessage('')
    const form = new FormData(event.currentTarget)
    const winterRange = form.get('winterRangeKm')
    try {
      await submitReview(vehicleId, {
        rating: Number(form.get('rating')),
        winterRangeKm: winterRange === '' ? null : Number(winterRange),
        winterRangeNotes: form.get('winterRangeNotes'),
        homeChargingNotes: form.get('homeChargingNotes'),
        softwareUpdateNotes: form.get('softwareUpdateNotes'),
        overallSatisfaction: Number(form.get('overallSatisfaction')),
        comment: form.get('comment') || '',
      })
      formElement.reset()
      setSubmitMessage('Your review was submitted.')
      setRevision((value) => value + 1)
    } catch (requestError) {
      setSubmitError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="space-y-5 rounded-xl border border-slate-200 bg-white p-5" aria-labelledby="vehicle-reviews-title">
      <div>
        <h2 id="vehicle-reviews-title" className="text-xl font-semibold">Owner reviews</h2>
        <p className="text-sm text-slate-600">Only verified owners can submit a review.</p>
      </div>

      {loading && <Spinner />}
      <ErrorMessage error={error} />
      {!loading && !error && reviews?.length === 0 && (
        <p className="text-sm text-slate-600">No reviews have been posted for this vehicle yet.</p>
      )}
      {reviews?.length > 0 && (
        <ul className="space-y-4">
          {reviews.map((review) => (
            <li key={review.id} className="border-t border-slate-100 pt-4">
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h3 className="font-semibold">{review.author}</h3>
                <p className="text-sm text-amber-700" aria-label={`${review.rating} out of 5 stars`}>
                  {'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)} {review.rating}/5
                </p>
              </div>
              <p className="mt-1 text-sm text-slate-700">{review.comment || 'No additional comment.'}</p>
              <dl className="mt-2 grid gap-1 text-sm text-slate-600 sm:grid-cols-2">
                {review.winterRangeKm != null && <div>Winter range: {review.winterRangeKm} km</div>}
                <div>Winter range notes: {review.winterRangeNotes}</div>
                <div>Home charging: {review.homeChargingNotes}</div>
                <div>Software updates: {review.softwareUpdateNotes}</div>
                <div>Overall satisfaction: {review.overallSatisfaction}/5</div>
              </dl>
              {review.createdAt && <p className="mt-2 text-xs text-slate-500">
                {new Date(review.createdAt).toLocaleDateString('en-CA')}
              </p>}
            </li>
          ))}
        </ul>
      )}

      {user ? (
        <form className="space-y-3 border-t border-slate-200 pt-4" onSubmit={handleSubmit}>
          <h3 className="font-semibold">Write a review</h3>
          {submitError && <p role="alert" className="rounded bg-red-50 p-3 text-sm text-red-700">{submitError}</p>}
          {submitMessage && <p role="status" className="rounded bg-green-50 p-3 text-sm text-green-800">{submitMessage}</p>}
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="text-sm">Vehicle rating
              <select className={fieldClass} name="rating" defaultValue="5" required>
                {[5, 4, 3, 2, 1].map((rating) => <option key={rating} value={rating}>{rating} / 5</option>)}
              </select>
            </label>
            <label className="text-sm">Overall satisfaction
              <select className={fieldClass} name="overallSatisfaction" defaultValue="5" required>
                {[5, 4, 3, 2, 1].map((rating) => <option key={rating} value={rating}>{rating} / 5</option>)}
              </select>
            </label>
            <label className="text-sm">Winter range (km, optional)
              <input className={fieldClass} name="winterRangeKm" type="number" min="0" max="2000" />
            </label>
            <label className="text-sm">Winter range notes
              <input className={fieldClass} name="winterRangeNotes" maxLength="500" required />
            </label>
            <label className="text-sm">Home charging notes
              <input className={fieldClass} name="homeChargingNotes" maxLength="500" required />
            </label>
            <label className="text-sm">Software update notes
              <input className={fieldClass} name="softwareUpdateNotes" maxLength="500" required />
            </label>
          </div>
          <label className="block text-sm">Comment (optional)
            <textarea className={fieldClass} name="comment" rows="3" maxLength="1000" />
          </label>
          <button disabled={busy} className="rounded-lg bg-brand px-4 py-2 font-semibold text-white disabled:opacity-50">
            {busy ? 'Submitting…' : 'Submit review'}
          </button>
        </form>
      ) : (
        <p className="border-t border-slate-200 pt-4 text-sm text-slate-600">
          <Link className="text-brand underline" to="/login">Sign in</Link> to submit a review. Reviews are limited to verified owners.
        </p>
      )}
    </section>
  )
}
