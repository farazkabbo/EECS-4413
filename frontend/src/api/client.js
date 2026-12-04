// Single place that talks to the Spring Boot API. 
const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '' 
let csrfToken = '' 
export const setCsrfToken = (token) => { csrfToken = token ?? '' } 

export class ApiError extends Error { 
  constructor(status, body) { 
    super(body?.message || `Request failed (${status})`) 
    this.status = status 
    this.fieldErrors = body?.fieldErrors ?? {} 
  } 
} 

// 502/503/504 come from the Vercel proxy (not the API) while the Render server is asleep or starting up.
const WAKING_STATUSES = new Set([502, 503, 504])
const WAKE_RETRIES = 2
const WAKE_RETRY_DELAY_MS = 2000
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

// The proxy's error pages are plain text, so a body that is not JSON is treated as having no API message.
function parseJson(text) {
  if (!text) return null
  try { return JSON.parse(text) } catch { return null }
}

export async function api(path, options = {}, attempt = 0) {
  const { method = 'GET', body, params } = options
  const url = new URL(BASE_URL + path, window.location.origin) 
  if (params) { 
    Object.entries(params).forEach(([k, v]) => { 
      if (v !== undefined && v !== null && v !== '') url.searchParams.set(k, v) 
    }) 
  } 
  const csrf = document.cookie.split('; ').find((v) => v.startsWith('XSRF-TOKEN='))?.split('=').slice(1).join('=') 
  const headers = body ? { 'Content-Type': 'application/json' } : {} 
  if ((csrfToken || csrf) && method !== 'GET' && method !== 'HEAD') headers['X-XSRF-TOKEN'] = csrfToken || decodeURIComponent(csrf) 
  let res
  try {
    res = await fetch(url, {
      method,
      credentials: 'include',
      headers,
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(0, { message: 'Cannot reach the server. Check your connection and try again.' })
  }
  const text = await res.text()
  const data = parseJson(text)
  if (!res.ok) {
    const waking = WAKING_STATUSES.has(res.status) && !data
    // Only reads are retried: repeating a POST could place an order or book a slot twice.
    if (waking && method === 'GET' && attempt < WAKE_RETRIES) {
      await sleep(WAKE_RETRY_DELAY_MS)
      return api(path, options, attempt + 1)
    }
    throw new ApiError(res.status, data ?? {
      message: waking
        ? 'The server is starting up. Please wait a minute and try again.'
        : `Request failed (${res.status})`,
    })
  }
  if (text && data === null) throw new ApiError(res.status, { message: 'The server sent an unexpected response. Please try again.' })
  return data
} 
