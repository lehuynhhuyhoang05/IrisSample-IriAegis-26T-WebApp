import React from 'react'
import { createRoot } from 'react-dom/client'
import AppRouter from './app/AppRouter.jsx'
import './styles/android-tokens.css'
import './styles/base.css'
import './styles/android-theme.css'
import './camera/camera-layout.css'

createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <AppRouter />
  </React.StrictMode>
)
