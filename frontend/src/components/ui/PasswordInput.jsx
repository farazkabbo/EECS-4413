import { useState } from 'react'

// Password field with an eye button that shows or hides what was typed.
export default function PasswordInput({ className = '', ...inputProps }) {
  const [visible, setVisible] = useState(false)
  return (
    <div className={`relative ${className}`}>
      <input {...inputProps} type={visible ? 'text' : 'password'} className="w-full rounded border p-2 pr-11" />
      <button type="button" onClick={() => setVisible((v) => !v)}
              aria-label={visible ? 'Hide password' : 'Show password'} aria-pressed={visible}
              title={visible ? 'Hide password' : 'Show password'}
              className="absolute inset-y-0 right-0 flex w-10 items-center justify-center rounded-r text-slate-500 hover:text-slate-800 focus-visible:outline-2 focus-visible:outline-brand">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
             strokeLinecap="round" strokeLinejoin="round" className="h-5 w-5" aria-hidden="true">
          <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z" />
          <circle cx="12" cy="12" r="3" />
          {visible && <path d="M3 3l18 18" />}
        </svg>
      </button>
    </div>
  )
}
