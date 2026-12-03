import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { bookTestDrive, cancelTestDrive, getSlots, myTestDrives } from '../api/services.js'
import { getVehicle } from '../api/vehicles.js'
import { useAuth } from '../context/AuthContext.jsx'
import { useApi } from '../hooks/useApi.js'
import ErrorMessage from '../components/ui/ErrorMessage.jsx'
import Spinner from '../components/ui/Spinner.jsx'
import { vehicleTitle } from '../utils/format.js'

const pad = (n) => String(n).padStart(2, '0')
const isoDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
const inDays = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return d }
const when = (iso) => new Date(iso).toLocaleString('en-CA', { dateStyle: 'medium', timeStyle: 'short' })
const TYPES = { AT_HOME: 'At-home', VIRTUAL: 'Virtual' }
const fieldClass = 'mt-1 w-full rounded-md border border-slate-300 px-3 py-2'

// UC-11 Schedule an at-home or virtual test drive.
export default function TestDrivePage() {
  const { id } = useParams()
  const location = useLocation()
  const { user } = useAuth()
  const { data: vehicle, loading, error } = useApi(() => getVehicle(id), [id])
  const [type, setType] = useState('AT_HOME')
  const [date, setDate] = useState(isoDate(inDays(1)))
  const [address, setAddress] = useState('')
  const [slots, setSlots] = useState([])
  const [slotsBusy, setSlotsBusy] = useState(false)
  const [selected, setSelected] = useState(null)
  const [bookings, setBookings] = useState([])
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  const loadSlots = useCallback(async () => {
    if (!date) return
    setSlotsBusy(true)
    try {
      setSlots(await getSlots(id, type, date))
    } catch (err) {
      setSlots([])
      setNotice({ ok: false, text: err.message })
    } finally {
      setSlotsBusy(false)
    }
  }, [id, type, date])

  const loadBookings = useCallback(async () => {
    if (!user) { setBookings([]); return }
    try {
      setBookings(await myTestDrives())
    } catch (err) {
      setNotice({ ok: false, text: err.message })
    }
  }, [user])

  useEffect(() => { setSelected(null); loadSlots() }, [loadSlots])
  useEffect(() => { loadBookings() }, [loadBookings])

  async function book(event) {
    event.preventDefault()
    setNotice(null)
    if (!selected) { setNotice({ ok: false, text: 'Choose a time slot first.' }); return }
    if (type === 'AT_HOME' && !address.trim()) {
      setNotice({ ok: false, text: 'Enter the address where we should bring the vehicle.' })
      return
    }
    setBusy(true)
    try {
      await bookTestDrive(selected, type === 'AT_HOME' ? address.trim() : undefined)
      setNotice({ ok: true, text: 'Booked! Your test drive is confirmed.' })
      setSelected(null)
      await Promise.all([loadSlots(), loadBookings()])
    } catch (err) {
      setNotice({ ok: false, text: err.status === 401 ? 'Please sign in to book a test drive.' : err.message })
      loadSlots() // the slot may have just been taken by someone else
    } finally {
      setBusy(false)
    }
  }

  async function cancel(booking) {
    setNotice(null)
    try {
      await cancelTestDrive(booking.id)
      setNotice({ ok: true, text: 'Booking cancelled.' })
      await Promise.all([loadSlots(), loadBookings()])
    } catch (err) {
      setNotice({ ok: false, text: err.message })
    }
  }

  if (loading) return <Spinner />
  if (error) return <ErrorMessage error={error} />

  return (
    <div className="space-y-6">
      <p><Link className="text-sm text-brand underline" to={`/vehicles/${vehicle.id}`}>Back to vehicle details</Link></p>
      <div>
        <h1 className="text-3xl font-bold">Book a test drive</h1>
        <p className="mt-1 text-slate-600">{vehicleTitle(vehicle)} - choose an at-home or virtual interactive test drive.</p>
      </div>

      {!user && (
        <p className="rounded-lg bg-amber-50 p-4 text-amber-900">
          You can look at free slots now, but you need to{' '}
          <Link className="font-semibold underline" to="/login" state={{ from: location.pathname }}>sign in</Link> to book.
        </p>
      )}
      {notice && (
        <p role="status" className={`rounded-lg p-3 text-sm ${notice.ok ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'}`}>
          {notice.text}
        </p>
      )}

      <div className="grid gap-6 lg:grid-cols-3">
        <form onSubmit={book} className="space-y-5 rounded-xl border border-slate-200 bg-white p-5 lg:col-span-2">
          <fieldset>
            <legend className="text-sm font-medium">Test drive type</legend>
            <div className="mt-2 inline-flex rounded-lg border border-slate-300 p-1" role="group">
              {Object.entries(TYPES).map(([value, label]) => (
                <button type="button" key={value} aria-pressed={type === value} onClick={() => setType(value)}
                        className={`rounded-md px-4 py-2 text-sm font-semibold ${type === value ? 'bg-brand text-white' : 'text-slate-700'}`}>
                  {label}
                </button>
              ))}
            </div>
          </fieldset>

          <label className="block text-sm font-medium">Date
            <input className={fieldClass} type="date" min={isoDate(new Date())} value={date}
                   onChange={(e) => setDate(e.target.value)} required />
          </label>

          {type === 'AT_HOME' && (
            <label className="block text-sm font-medium">Address (we bring the vehicle to you)
              <input className={fieldClass} maxLength={200} value={address} onChange={(e) => setAddress(e.target.value)}
                     placeholder="4700 Keele St, Toronto, ON" />
            </label>
          )}

          <div>
            <h2 className="text-lg font-semibold">Available slots</h2>
            {slotsBusy && <Spinner />}
            {!slotsBusy && slots.length === 0 && (
              <p className="mt-2 text-sm text-slate-500">No free slots for that day. Try another date or type.</p>
            )}
            <div className="mt-2 flex flex-wrap gap-2">
              {slots.map((s) => (
                <button type="button" key={s.id} aria-pressed={selected === s.id} onClick={() => setSelected(s.id)}
                        className={`rounded-lg border px-4 py-2 text-sm font-medium ${selected === s.id ? 'border-brand bg-brand text-white' : 'border-slate-300 hover:bg-slate-50'}`}>
                  {new Date(s.start).toLocaleTimeString('en-CA', { timeStyle: 'short' })} - {s.minutes} min
                </button>
              ))}
            </div>
            <p className="mt-2 text-xs text-slate-500">Only free slots are listed. A slot can be booked once.</p>
          </div>

          <button disabled={busy || !user} className="rounded-lg bg-brand px-5 py-3 font-semibold text-white disabled:opacity-50">
            {busy ? 'Booking…' : 'Confirm booking'}
          </button>
        </form>

        <aside className="h-fit rounded-xl border border-slate-200 bg-white p-5">
          <h2 className="text-lg font-semibold">My bookings</h2>
          {!user && <p className="mt-2 text-sm text-slate-500">Sign in to see your bookings.</p>}
          {user && bookings.length === 0 && <p className="mt-2 text-sm text-slate-500">No bookings yet.</p>}
          <ul className="mt-3 space-y-3">
            {bookings.map((b) => (
              <li key={b.id} className="flex items-start justify-between gap-3 rounded-lg border border-slate-200 p-3 text-sm">
                <div>
                  <p className="font-medium">{TYPES[b.driveType] ?? b.driveType} - <Link className="text-brand underline" to={`/vehicles/${b.vehicleId}`}>vehicle #{b.vehicleId}</Link></p>
                  <p className="text-slate-500">{when(b.start)}</p>
                  {b.address && <p className="text-slate-500">{b.address}</p>}
                </div>
                <button type="button" onClick={() => cancel(b)} className="text-red-700 underline">Cancel</button>
              </li>
            ))}
          </ul>
        </aside>
      </div>
    </div>
  )
}