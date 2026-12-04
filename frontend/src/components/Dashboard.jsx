// Dashboard with the signed-in user's trips and create-trip workflow.
import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

export default function Dashboard({ user, onOpenTrip }) {
  const [trips, setTrips] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showForm, setShowForm] = useState(false)

  const loadTrips = useCallback(async () => {
    setError('')
    try {
      setTrips(await api('/trips'))
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { loadTrips() }, [loadTrips])

  return (
    <main className="page-container dashboard">
      <section className="page-heading dashboard-heading">
        <div>
          <span className="eyebrow">Your travel journal</span>
          <h1>Where to next, {user.firstName}?</h1>
          <p className="muted">All your upcoming adventures, gathered in one place.</p>
        </div>
        <button className="button button-primary" onClick={() => setShowForm(true)}>
          <span className="plus">+</span> Plan a trip
        </button>
      </section>

      <div className="section-rule">
        <span>{trips.length ? 'YOUR TRIPS' : 'GET STARTED'}</span>
        <span className="rule-line" />
        {trips.length > 0 && <span className="trip-total">{trips.length} {trips.length === 1 ? 'trip' : 'trips'}</span>}
      </div>

      {error && <div className="notice notice-error" role="alert">{error}</div>}
      {loading ? (
        <div className="loading-inline"><span className="spinner" />Loading your trips…</div>
      ) : trips.length === 0 ? (
        <section className="empty-state">
          <div className="empty-illustration" aria-hidden="true"><span>✳</span><span>↗</span><span>✳</span></div>
          <h2>Your next great story starts here.</h2>
          <p>Create a trip, invite your people, and get the details sorted together.</p>
          <button className="button button-primary" onClick={() => setShowForm(true)}>Plan your first trip <span aria-hidden="true">→</span></button>
        </section>
      ) : (
        <section className="trip-grid">
          {trips.map((trip, index) => (
            <button
              className={`trip-card trip-card-${index % 4}`}
              key={trip.tripId}
              onClick={() => onOpenTrip(trip.tripId)}
            >
              <div className="trip-card-top">
                <span className={`role-pill ${trip.myRole === 'owner' ? 'role-owner' : ''}`}>{trip.myRole}</span>
                <span className="card-arrow" aria-hidden="true">↗</span>
              </div>
              <div className="trip-card-content">
                <span className="trip-date">{dateRange(trip.startDate, trip.endDate)}</span>
                <h2>{trip.tripName}</h2>
                <p>{trip.description || 'A new adventure is taking shape.'}</p>
              </div>
              <div className="trip-card-footer">
                <div className="card-stat"><strong>{trip.memberCount}</strong><span>{trip.memberCount === 1 ? 'traveler' : 'travelers'}</span></div>
                <div className="card-stat"><strong>{trip.cityCount}</strong><span>{trip.cityCount === 1 ? 'city' : 'cities'}</span></div>
                <div className="card-cost"><span>Trip spend</span><strong>{money(trip.totalCost)}</strong></div>
              </div>
            </button>
          ))}
          <button className="trip-card trip-card-add" onClick={() => setShowForm(true)}>
            <span className="add-trip-icon">+</span>
            <strong>Make a new memory</strong>
            <span>Start planning another trip</span>
          </button>
        </section>
      )}

      {showForm && (
        <TripForm
          onClose={() => setShowForm(false)}
          onSaved={async (trip) => {
            setShowForm(false)
            await loadTrips()
            onOpenTrip(trip.tripId)
          }}
        />
      )}
    </main>
  )
}

function TripForm({ onClose, onSaved }) {
  const [values, setValues] = useState({ tripName: '', description: '', startDate: '', endDate: '' })
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [saving, setSaving] = useState(false)

  function update(event) {
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }))
    setFieldErrors((current) => ({ ...current, [event.target.name]: '' }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setSaving(true)
    try {
      const trip = await api('/trips', {
        method: 'POST',
        body: { ...values, description: values.description || null },
      })
      await onSaved(trip)
    } catch (requestError) {
      setError(requestError.message)
      setFieldErrors(requestError.fieldErrors)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal title="Plan a new trip" onClose={onClose}>
      <p className="muted modal-intro">Every great trip begins with a name and a date.</p>
      <form className="form-stack" onSubmit={submit}>
        <TripFields values={values} update={update} fieldErrors={fieldErrors} />
        {error && <div className="notice notice-error" role="alert">{error}</div>}
        <div className="modal-actions">
          <button className="button button-quiet" onClick={onClose} type="button">Cancel</button>
          <button className="button button-primary" disabled={saving}>{saving ? 'Saving…' : 'Create trip'}</button>
        </div>
      </form>
    </Modal>
  )
}

export function TripFields({ values, update, fieldErrors }) {
  return (
    <div className="form-stack">
      <TextField label="Trip name" name="tripName" value={values.tripName} onChange={update} error={fieldErrors.tripName} maxLength={100} required placeholder="e.g. Long weekend in Lisbon" />
      <TextField label="A few details (optional)" name="description" value={values.description} onChange={update} error={fieldErrors.description} maxLength={2000} placeholder="What are you looking forward to?" />
      <div className="form-row">
        <TextField label="Start date" name="startDate" type="date" value={values.startDate} onChange={update} error={fieldErrors.startDate} required />
        <TextField label="End date" name="endDate" type="date" value={values.endDate} onChange={update} error={fieldErrors.endDate} required min={values.startDate || undefined} />
      </div>
    </div>
  )
}

export function TextField({ label, name, value, onChange, error, type = 'text', ...props }) {
  return (
    <label className="field">
      <span>{label}</span>
      <input name={name} type={type} value={value} onChange={onChange} aria-invalid={Boolean(error)} {...props} />
      {error && <small className="field-error">{error}</small>}
    </label>
  )
}

export function Modal({ title, onClose, children, className = '' }) {
  return (
    <div className="modal-backdrop" onMouseDown={(event) => event.target === event.currentTarget && onClose()}>
      <section className={`modal ${className}`} role="dialog" aria-modal="true" aria-label={title}>
        <div className="modal-header">
          <h2>{title}</h2>
          <button className="icon-button" onClick={onClose} aria-label="Close dialog">×</button>
        </div>
        {children}
      </section>
    </div>
  )
}

export function money(value) {
  return `$${Number(value ?? 0).toFixed(2)}`
}

export function dateRange(start, end) {
  const options = { month: 'short', day: 'numeric', year: 'numeric' }
  const first = new Date(`${start}T00:00:00`)
  const last = new Date(`${end}T00:00:00`)
  const sameYear = first.getFullYear() === last.getFullYear()
  const startOptions = sameYear ? { month: 'short', day: 'numeric' } : options
  return `${first.toLocaleDateString(undefined, startOptions)} – ${last.toLocaleDateString(undefined, options)}`
}

