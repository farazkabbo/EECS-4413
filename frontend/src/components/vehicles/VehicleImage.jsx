import { useState } from 'react'

// Vehicle photo (files in public/images/vehicles, credits in CREDITS.md there).
// Falls back to a grey box with the name when a vehicle has no photo or the file is missing.
export default function VehicleImage({ vehicle: v, className = '' }) {
  const [failed, setFailed] = useState(false)
  const name = `${v.brand} ${v.model}`
  if (!v.imageUrl || failed) {
    return (
      <div className={`flex aspect-video items-center justify-center bg-slate-100 text-sm text-slate-400 ${className}`}>
        {name}
      </div>
    )
  }
  return (
    <img src={v.imageUrl} alt={`${v.modelYear ?? ''} ${name}`.trim()} loading="lazy" onError={() => setFailed(true)}
         className={`aspect-video w-full bg-slate-100 object-cover ${className}`} />
  )
}
