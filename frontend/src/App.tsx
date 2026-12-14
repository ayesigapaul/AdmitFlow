import { useEffect, useState } from 'react'

type Health = 'checking' | 'UP' | 'DOWN' | 'unreachable'

function App() {
  const [health, setHealth] = useState<Health>('checking')

  useEffect(() => {
    fetch('/api/v1/health')
      .then((res) => res.json() as Promise<{ status: 'UP' | 'DOWN' }>)
      .then((body) => setHealth(body.status))
      .catch(() => setHealth('unreachable'))
  }, [])

  return (
    <main className="shell">
      <h1>AdmitFlow</h1>
      <p>Admissions and seat allotment · Vidyanidhi Institute of Engineering</p>
      <p className={`health health-${health}`}>
        Backend: <strong>{health}</strong>
      </p>
    </main>
  )
}

export default App
