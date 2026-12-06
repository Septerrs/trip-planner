// Top-level auth gate and page switcher for the v1 trip-planning workflows.
import { useEffect, useState } from 'react'
import { api } from './api.js'
import AuthScreen from './components/AuthScreen.jsx'
import Dashboard from './components/Dashboard.jsx'
import TripWorkspace from './components/TripWorkspace.jsx'
import ProfilePanel from './components/ProfilePanel.jsx' 

export default function App() {
  const [user, setUser] = useState(null)
  const [tripId, setTripId] = useState(null)
  const [checkingSession, setCheckingSession] = useState(true)
  const [startupError, setStartupError] = useState('')
  const [showProfile, setShowProfile] = useState(false)

  useEffect(() => {
    let active = true
    api('/auth/me')
      .then((currentUser) => {
        if (active) setUser(currentUser)
      })
      .catch((error) => {
        if (active && error.status !== 401) setStartupError(error.message)
      })
      .finally(() => {
        if (active) setCheckingSession(false)
      })

    const handleExpiredSession = () => {
      setUser(null)
      setTripId(null)
      setShowProfile(false)
    }
    window.addEventListener('session-expired', handleExpiredSession)
    return () => {
      active = false
      window.removeEventListener('session-expired', handleExpiredSession)
    }
  }, [])

  async function logout() {
    try {
      await api('/auth/logout', { method: 'POST' })
      setUser(null)
      setTripId(null)
      setShowProfile(false)
    } catch (error) {
      setStartupError(error.message)
    }
  }

  if (checkingSession) {
    return <main className="loading-screen"><span className="spinner" />Checking your session…</main>
  }

  if (!user) {
    return (
      <AuthScreen
        initialError={startupError}
        onAuthenticated={(authenticatedUser) => {
          setStartupError('')
          setUser(authenticatedUser)
        }}
      />
    )
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <button className="brand" onClick={() => setTripId(null)} aria-label="Go to dashboard">
          <span className="brand-mark">T</span>
          <span>wayfarer<span className="brand-period">.</span></span>
        </button>
        <div className="account-menu">
          <div className="avatar">{user.firstName?.[0]}{user.lastName?.[0]}</div>
          <span className="account-name">{user.firstName} {user.lastName}</span>
          <button className="button button-quiet button-small" onClick={() => setShowProfile(true)}>Profile</button>
          <button className="button button-quiet button-small" onClick={logout}>Log out</button>
        </div>
      </header>
      {tripId === null ? (
        <Dashboard user={user} onOpenTrip={setTripId} />
      ) : (
        <TripWorkspace
          tripId={tripId}
          user={user}
          onBack={() => setTripId(null)}
          onDeleted={() => setTripId(null)}
        />
      )}
      {showProfile && <ProfilePanel onClose={() => setShowProfile(false)} />}
    </div>
  )
}
