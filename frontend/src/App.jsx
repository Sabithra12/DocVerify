import { useState, useEffect } from 'react'

const colors = { VALID: 'green', TAMPERED: 'red', REVOKED: 'orange' }

export default function App() {
  const [no, setNo] = useState(
    new URLSearchParams(window.location.search).get('id') || ''
  )
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')

  async function verify() {
    setResult(null)
    setError('')
    try {
      const res = await fetch('/api/verify/' + encodeURIComponent(no.trim()))
      if (res.ok) setResult(await res.json())
      else if (res.status === 404) setError('Certificate not found')
      else setError('Verification failed')
    } catch {
      setError('Server not reachable')
    }
  }
  useEffect(() => { if (no) verify() }, [])
  const c = result?.certificate

  return (
    <div style={{ padding: 40, textAlign: 'center' }}>
      <h1>Certificate Verification</h1>
      <input value={no} onChange={e => setNo(e.target.value)}
             placeholder="Certificate number" style={{ padding: 10, width: 280 }} />
      <button onClick={verify} disabled={!no.trim()} style={{ padding: 10 }}>
        Verify
      </button>
      {error && <h2 style={{ color: 'red' }}>{error}</h2>}
      {c && (
        <div>
          <h2 style={{ color: colors[result.status] }}>{result.status}</h2>
          <p>Name: {c.studentName}</p>
          <p>Course: {c.course}</p>
          <p>Grade: {c.grade}</p>
          <p>Issue date: {c.issueDate}</p>
          <p>Issued by: {c.issuedBy}</p>
        </div>
      )}
    </div>
  )
}