import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import Issuer from './Issuer.jsx'
import Upload from './Upload.jsx'

const pages = { '/issue': <Issuer />, '/upload': <Upload /> }

createRoot(document.getElementById('root')).render(
  pages[window.location.pathname] || <App />
)