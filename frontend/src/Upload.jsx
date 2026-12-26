import { useState } from 'react'

const colors = { MATCHED: 'green', SUSPICIOUS: 'red', FAKE: 'red', TAMPERED: 'red', REVOKED: 'orange' }

export default function Upload() {
  const [file, setFile] = useState(null)
  const [result, setResult] = useState(null)
  const [message, setMessage] = useState('')

  async function check() {
    setResult(null)
    setMessage('Checking...')
    const body = new FormData()
    body.append('file', file)
    try {
      const res = await fetch('/api/verify/upload', { method: 'POST', body })
      if (!res.ok) return setMessage('Upload failed. Use a PDF or image under 5 MB.')
      setResult(await res.json())
      setMessage('')
    } catch {
      setMessage('Server not reachable')
    }
  }

  return (
    <div style={{ padding: 40, textAlign: 'center' }}>
      <h1>Upload Certificate</h1>
      <input type="file" accept=".pdf,.png,.jpg,.jpeg"
             onChange={e => { setFile(e.target.files[0]); setResult(null) }} />
      <button onClick={check} disabled={!file} style={{ padding: 10 }}>Check</button>
      <p>{message}</p>
      {result && (
        <>
          <h2 style={{ color: colors[result.status] }}>{result.status}</h2>
          {result.certificateNo && <p>{result.certificateNo}</p>}
                   {result.aiChecked !== undefined && (
            <p>AI check: {!result.aiChecked ? 'not done'
              : result.aiTampered.length ? 'edited: ' + result.aiTampered.join(', ')
              : 'no edits found'}</p>
          )}
          {result.mismatched?.length > 0 && (
            <p>Mismatched: {result.mismatched.join(', ')}</p>
          )}
        </>
      )}
    </div>
  )
}