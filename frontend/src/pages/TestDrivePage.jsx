import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { bookTestDrive, cancelTestDrive, getSlots, myTestDrives } from '../api/services.js'
import { getVehicle } from '../api/vehicles.js'
import { useAuth } from '../context/AuthContext.jsx'
import { useApi } from '../hooks/useApi.js'
import ErrorMessage from '../components/ui/ErrorMessage.jsx'
import Spinner from '../components/ui/Spinner.jsx'
import { vehicleTitle } from '../utils/format.js'

const MODES = [
  { value: 'AT_HOME', label: 'At home', hint: 'A specialist brings the car to your address.' },
  { value: 'VIRTUAL', label: 'Virtual', hint: 'A live, interactive video walk-around.' },
]
const TYPES = { AT_HOME: 'At-home', VIRTUAL: 'Virtual' }
const isoDate = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
const nextDays = (count) => Array.from({ length: count }, (_, index) => {
  const date = new Date()
  date.setDate(date.getDate() + index + 1)
  return date
})
const fmtTime = (value) => new Date(value).toLocaleTimeString('en-CA', { hour: 'numeric', minute: '2-digit' })
const fmtDateTime = (value) => new Date(value).toLocaleString('en-CA', {
  weekday: 'short',
  month: 'short',
  day: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
})

// UC-11 Schedule an at-home or virtual test drive.
export default function TestDrivePage() {
  const { id } = useParams()
  const location = useLocation()
  const { user } = useAuth()
  const { data: vehicle, loading: vehicleLoading, error: vehicleError } = useApi(() => getVehicle(id), [id])
  const days = nextDays(14)
  const [mode, setMode] = useState('AT_HOME')
  const [date, setDate] = useState(isoDate(days[0]))
  const [slots, setSlots] = useState([])
  const [slotsState, setSlotsState] = useState({ loading: true, error: null })
  const [selected, setSelected] = useState(null)
  const [address, setAddress] = useState('')
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState(null)
  const [confirmed, setConfirmed] = useState(null)
  const [bookings, setBookings] = useState([])
  const [bookingsError, setBookingsError] = useState(null)

  const loadSlots = useCallback(async () => {
    setSlotsState({ loading: true, error: null })
    setSelected(null)
    try {
      setSlots(await getSlots(id, mode, date))
      setSlotsState({ loading: false, error: null })
    } catch (error) {
      setSlots([])
      setSlotsState({ loading: false, error })
    }
  }, [id, mode, date])

  const loadBookings = useCallback(async () => {
    if (!user) {
      setBookings([])
      setBookingsError(null)
      return
    }
    try {
      setBookings(await myTestDrives())
      setBookingsError(null)
    } catch (error) {
      setBookingsError(error)
    }
  }, [user])

  useEffect(() => { loadSlots() }, [loadSlots])
  useEffect(() => { loadBookings() }, [loadBookings])

  async function book() {
    if (!selected || (mode === 'AT_HOME' && address.trim().length < 5)) return
    setBusy(true)
    setNotice(null)
    try {
      const booking = await bookTestDrive(selected.id, mode === 'AT_HOME' ? address.trim() : null)
      setConfirmed(booking)
      setNotice({ ok: true, text: 'Your test drive is confirmed.' })
      setAddress('')
      await Promise.all([loadSlots(), loadBookings()])
    } catch (error) {
      setNotice({
        ok: false,
        text: error.status === 401 ? 'Please sign in to book a test drive.' : error.message,
      })
      await loadSlots()
    } finally {
      setBusy(false)
    }
  }

  async function cancel(bookingId) {
    setNotice(null)
    try {
      await cancelTestDrive(bookingId)
      if (confirmed?.id === bookingId) setConfirmed(null)
      setNotice({ ok: true, text: 'Booking cancelled.' })
      await Promise.all([loadSlots(), loadBookings()])
    } catch (error) {
      setNotice({ ok: false, text: error.message })
    }
  }

  if (vehicleLoading) return <Spinner />
  if (vehicleError) return <ErrorMessage error={vehicleError} />

  const needsAddress = mode === 'AT_HOME'
  const canBook = selected && (!needsAddress || address.trim().length >= 5) && !busy
  const chip = (active) => `rounded-lg border px-4 py-2 text-sm font-medium transition ${
    active ? 'border-brand bg-brand text-white' : 'border-slate-300 bg-white text-slate-700 hover:border-brand'
  }`

  return (
    <div className="grid gap-8 lg:grid-cols-3">
      <div className="space-y-6 lg:col-span-2">
        <div>
          <Link to={`/vehicles/${id}`} className="text-sm text-brand hover:underline">&larr; Back to vehicle</Link>
          <h1 className="mt-2 text-3xl font-bold">Book a test drive</h1>
          <p className="text-slate-600">{vehicleTitle(vehicle)}</p>
        </div>

        {!user && (
          <p className="rounded-lg bg-amber-50 p-4 text-amber-900">
            You can browse available times, but you need to{' '}
            <Link to="/login" state={{ from: location.pathname }} className="font-semibold underline">sign in</Link> to book.
          </p>
        )}
        {notice && (
          <p role="status" className={`rounded-lg p-3 text-sm ${
            notice.ok ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'
          }`}>
            {notice.text}
          </p>
        )}

        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h2 className="mb-3 font-semibold">1. How would you like to drive it?</h2>
          <div className="grid gap-3 sm:grid-cols-2">
            {MODES.map((option) => (
              <button
                key={option.value}
                type="button"
                aria-pressed={mode === option.value}
                onClick={() => setMode(option.value)}
                className={`rounded-xl border p-4 text-left transition ${
                  mode === option.value ? 'border-brand ring-2 ring-brand/30' : 'border-slate-200 hover:border-brand'
                }`}
              >
                <span className="font-semibold">{option.label}</span>
                <span className="mt-1 block text-sm text-slate-500">{option.hint}</span>
              </button>
            ))}
          </div>
        </section>

        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h2 className="mb-3 font-semibold">2. Pick a day</h2>
          <div className="flex gap-2 overflow-x-auto pb-1">
            {days.map((day) => {
              const value = isoDate(day)
              return (
                <button key={value} type="button" onClick={() => setDate(value)} className={chip(date === value)}>
                  <span className="block text-xs uppercase opacity-80">{day.toLocaleDateString('en-CA', { weekday: 'short' })}</span>
                  <span className="block whitespace-nowrap">{day.toLocaleDateString('en-CA', { month: 'short', day: 'numeric' })}</span>
                </button>
              )
            })}
          </div>
        </section>

        <section className="rounded-xl border border-slate-200 bg-white p-5">
          <h2 className="mb-3 font-semibold">3. Choose a time</h2>
          {slotsState.loading ? <Spinner /> : <ErrorMessage error={slotsState.error} />}
          {!slotsState.loading && !slotsState.error && slots.length === 0 && (
            <p className="text-sm text-slate-500">
              No free {needsAddress ? 'at-home' : 'virtual'} slots on this day. Try another day or mode.
            </p>
          )}
          <div className="flex flex-wrap gap-2">
            {slots.map((slot) => (
              <button
                key={slot.id}
                type="button"
                aria-pressed={selected?.id === slot.id}
                onClick={() => setSelected(slot)}
                className={chip(selected?.id === slot.id)}
              >
                {fmtTime(slot.start)} <span className="opacity-70">· {slot.minutes} min</span>
              </button>
            ))}
          </div>
          {needsAddress && selected && (
            <label className="mt-4 block text-sm">
              <span className="font-medium">Address for the at-home drive</span>
              <input
                value={address}
                onChange={(event) => setAddress(event.target.value)}
                maxLength={200}
                minLength={5}
                placeholder="4700 Keele St, Toronto, ON"
                className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2"
              />
            </label>
          )}
        </section>
      </div>

      <aside className="space-y-4">
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <h2 className="mb-2 font-semibold">Summary</h2>
          <p className="text-sm text-slate-600">{MODES.find((option) => option.value === mode).label} test drive</p>
          <p className="text-sm text-slate-600">{selected ? fmtDateTime(selected.start) : 'No time selected yet'}</p>
          {user ? (
            <button
              type="button"
              onClick={book}
              disabled={!canBook}
              className="mt-4 w-full rounded-lg bg-brand py-3 font-semibold text-white disabled:opacity-50"
            >
              {busy ? 'Booking...' : 'Confirm booking'}
            </button>
          ) : (
            <Link
              to="/login"
              state={{ from: location.pathname }}
              className="mt-4 block w-full rounded-lg bg-brand py-3 text-center font-semibold text-white"
            >
              Sign in to book
            </Link>
          )}
        </div>

        {confirmed && (
          <div className="rounded-xl border border-green-200 bg-green-50 p-5 text-sm text-green-800" role="status">
            <p className="font-semibold">Test drive booked</p>
            <p>{fmtDateTime(confirmed.start)} · {TYPES[confirmed.driveType] ?? confirmed.driveType}</p>
            {confirmed.address && <p>{confirmed.address}</p>}
          </div>
        )}

        {user && (
          <div className="rounded-xl border border-slate-200 bg-white p-5">
            <h2 className="mb-2 font-semibold">My test drives</h2>
            <ErrorMessage error={bookingsError} />
            {bookings.length === 0 && !bookingsError && <p className="text-sm text-slate-500">No bookings yet.</p>}
            <ul className="mt-3 space-y-3">
              {bookings.map((booking) => (
                <li key={booking.id} className="flex items-start justify-between gap-2 text-sm">
                  <span>
                    <Link to={`/vehicles/${booking.vehicleId}`} className="font-medium text-brand hover:underline">
                      Vehicle #{booking.vehicleId}
                    </Link>
                    <span className="block text-slate-600">
                      {fmtDateTime(booking.start)} · {TYPES[booking.driveType] ?? booking.driveType}
                    </span>
                    {booking.address && <span className="block text-slate-600">{booking.address}</span>}
                  </span>
                  <button type="button" onClick={() => cancel(booking.id)} className="text-red-600 hover:underline">
                    Cancel
                  </button>
                </li>
              ))}
            </ul>
          </div>
        )}
      </aside>
    </div>
  )
}
