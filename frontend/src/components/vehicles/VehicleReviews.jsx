import { useState } from 'react'
import { getReviewEligibility, getReviews } from '../../api/vehicles.js'
import { useApi } from '../../hooks/useApi.js'
import ErrorMessage from '../ui/ErrorMessage.jsx'
import Spinner from '../ui/Spinner.jsx'
import ReviewForm from '../reviews/ReviewForm.jsx'
import { useAuth } from '../../context/AuthContext.jsx'

export default function VehicleReviews({ vehicleId }) {
  const { user } = useAuth()
  const [revision, setRevision] = useState(0)
  const { data: reviews, loading, error } = useApi(() => getReviews(vehicleId), [vehicleId, revision])
  const { data: eligibility, loading: eligibilityLoading, error: eligibilityError } = useApi(
    () => user ? getReviewEligibility(vehicleId) : Promise.resolve(null),
    [vehicleId, user?.id, revision],
  )

  return (
    <section className="space-y-5 rounded-xl border border-slate-200 bg-white p-5" aria-labelledby="vehicle-reviews-title">
      <div>
        <h2 id="vehicle-reviews-title" className="text-xl font-semibold">Owner reviews</h2>
        <p className="text-sm text-slate-600">Customers with a completed purchase of this vehicle can submit a review.</p>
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

      <div className="border-t border-slate-200 pt-4">
        {!user ? (
          <ReviewForm vehicleId={vehicleId} />
        ) : eligibilityLoading ? (
          <p role="status" className="text-sm text-slate-600">Checking purchase eligibility…</p>
        ) : eligibilityError ? (
          <ErrorMessage error={eligibilityError} />
        ) : eligibility?.eligible ? (
          <ReviewForm vehicleId={vehicleId} onSubmitted={() => setRevision((value) => value + 1)} />
        ) : eligibility?.reason === 'ALREADY_REVIEWED' ? (
          <p className="text-sm text-slate-600">You have already reviewed this vehicle.</p>
        ) : (
          <p className="text-sm text-slate-600">A completed purchase of this vehicle is required to submit a review.</p>
        )}
      </div>
    </section>
  )
}
