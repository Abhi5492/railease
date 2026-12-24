// All calls to the backend live here, so components never hardcode URLs.
// This single "API layer" is a habit worth keeping: when the backend URL or
// auth handling changes, you edit ONE file.

// import.meta.env.VITE_* is how Vite exposes env vars to the browser.
// Falls back to localhost:8080 if the .env file is missing.
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

export type Health = { status: string; service: string }

export async function getHealth(): Promise<Health> {
  const res = await fetch(`${API_BASE_URL}/api/health`)
  if (!res.ok) {
    throw new Error(`Backend returned HTTP ${res.status}`)
  }
  return res.json()
}
