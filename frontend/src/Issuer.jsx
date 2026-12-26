import { useState } from 'react'

const box = { display: 'block', margin: '8px auto', padding: 10, width: 280 }

export default function Issuer() {
  const [token, setToken] = useState('')
  const [data, setData] = useState({})
  const [certNo, setCertNo] = useState('')
  const [message, setMessage] = useState('')

  const input = (key, label, type = 'text') => (
    <input style={box} type={type} placeholder={label} value={data[key] || ''}
           onChange={e => setData({ ...data, [key]: e.target.value })} />
  )

  const post = (url, body) => fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token && { Authorization: 'Bearer ' + token })
    },
    body: JSON.stringify(body)
  })

  async function login() {
    const res = await post('/api/auth/login', data)
    if (!res.ok) return setMessage('Wrong email or password')
    setToken(await res.text())
    setData({})
    setMessage('')
  }

  async function issue() {
    setCertNo('')
    const res = await post('/api/certificates', data)
    if (res.status === 401) return setToken('')
    if (!res.ok) return setMessage('Issue failed. Check the details.')
    setCertNo((await res.json()).certificateNo)
    setMessage('')
  }

  return (
    <div style={{ padding: 40, textAlign: 'center' }}>
      <h1>{token ? 'Issue Certificate' : 'Issuer Login'}</h1>
      {!token ? (
        <>
          {input('email', 'Email')}
          {input('password', 'Password', 'password')}
          <button style={box} onClick={login}>Login</button>
        </>
      ) : (
        <>
          {input('studentName', 'Student name')}
          {input('studentEmail', 'Student email')}
          {input('course', 'Course')}
          {input('grade', 'Grade')}
          <button style={box} onClick={issue}>Issue</button>
        </>
      )}
      <p>{message}</p>
      {certNo && (
        <>
          <h3>{certNo}</h3>
          <img src={'/api/verify/' + certNo + '/qr'} alt="QR code" />
          <a style={box} href={'/api/verify/' + certNo + '/pdf'}>
            Download PDF
          </a>
        </>
      )}
    </div>
  )
}