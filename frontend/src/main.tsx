import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import './index.css'

// This is where React takes over the empty <div id="root"> from index.html
// and renders our component tree into it.
ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
