import { useEffect, useState } from 'react'
import { getHealth, type Health } from './api'

/**
 * Phase 0 component. Its only job: call the backend on load and prove the
 * connection works. Notice it handles THREE states — loading, error, success.
 * Designing all three (not just the happy path) is a habit we'll keep for
 * every screen in RailEase.
 */
export default function App() {
  const [health, setHealth] = useState<Health | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  // useEffect with an empty [] dependency array runs ONCE after first render.
  // Perfect place to fire our initial data fetch.
  useEffect(() => {
    getHealth()
      .then((data) => setHealth(data))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  return (
    <main className="container">
      <h1>🚆 RailEase</h1>
      <p className="subtitle">Phase 0 — frontend ↔ backend connection check</p>

      {loading && <div className="card">Checking backend…</div>}

      {error && (
        <div className="card error">
          <strong>Backend unreachable</strong>
          <p>{error}</p>
          <p>Is the Spring Boot app running on port 8080?</p>
        </div>
      )}

      {health && (
        <div className="card ok">
          <strong>Backend is {health.status} ✅</strong>
          <p>{health.service}</p>
        </div>
      )}
    </main>
  )
}
