import { useState } from 'react'
import { sendChat } from '../../api/services.js'

export default function ChatWidget() {
  const [open, setOpen] = useState(false)
  const [message, setMessage] = useState('')
  const [messages, setMessages] = useState([])
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    const question = message.trim()
    if (!question || busy) return

    setMessages((current) => [...current, { role: 'user', text: question }])
    setMessage('')
    setError('')
    setBusy(true)
    try {
      const response = await sendChat(question)
      setMessages((current) => [...current, {
        role: 'assistant',
        text: response.reply,
        linkUrl: response.linkUrl,
      }])
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="fixed bottom-4 right-4 z-50">
      {open && (
        <section className="mb-3 flex h-[min(32rem,75vh)] w-[min(22rem,calc(100vw-2rem))] flex-col overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl"
                 aria-label="Fritz EV chat assistant">
          <header className="flex items-center justify-between bg-brand px-4 py-3 text-white">
            <div>
              <h2 className="font-semibold">Fritz EV assistant</h2>
              <p className="text-xs text-white/80">Ask about the catalogue</p>
            </div>
            <button type="button" className="rounded px-2 py-1 hover:bg-white/15" onClick={() => setOpen(false)}
                    aria-label="Close chat">×</button>
          </header>
          <div className="flex-1 space-y-3 overflow-y-auto p-3" aria-live="polite">
            {messages.length === 0 && (
              <p className="rounded-lg bg-slate-100 p-3 text-sm text-slate-700">
                Hi! I'm the Fritz EV assistant. Ask me about our vehicles, prices, range, test drives or charging. I answer from the current catalogue.
              </p>
            )}
            {messages.map((item, index) => (
              <div key={`${index}-${item.role}`} className={`max-w-[90%] rounded-lg p-3 text-sm ${item.role === 'user' ? 'ml-auto bg-blue-50 text-slate-800' : 'bg-slate-100 text-slate-800'}`}>
                <p className="whitespace-pre-line">{item.text}</p>
                {item.linkUrl && <a className="mt-2 block text-brand underline" href={item.linkUrl}>Learn more</a>}
              </div>
            ))}
            {busy && <p className="text-sm text-slate-500" role="status">Thinking…</p>}
            {error && <p className="rounded bg-red-50 p-2 text-sm text-red-700" role="alert">{error}</p>}
          </div>
          <form onSubmit={handleSubmit} className="flex gap-2 border-t border-slate-200 p-3">
            <label className="sr-only" htmlFor="chat-message">Message</label>
            <input id="chat-message" className="min-w-0 flex-1 rounded-md border border-slate-300 px-3 py-2 text-sm"
                   value={message} onChange={(event) => setMessage(event.target.value)} maxLength="1000"
                   placeholder="Type a question…" required />
            <button className="rounded-md bg-brand px-3 py-2 text-sm font-semibold text-white disabled:opacity-50"
                    disabled={busy || !message.trim()}>Send</button>
          </form>
        </section>
      )}
      <button type="button" onClick={() => setOpen((value) => !value)}
              className="ml-auto block rounded-full bg-brand px-5 py-3 font-semibold text-white shadow-lg"
              aria-expanded={open} aria-label={open ? 'Close chat assistant' : 'Open chat assistant'}>
        {open ? 'Close chat' : 'Chat with us'}
      </button>
    </div>
  )
}
