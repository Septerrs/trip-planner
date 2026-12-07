// Trip overview and v1 member, expense, and settle-up screens for one trip.
import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { dateRange, Modal, money, TextField, TripFields } from './Dashboard.jsx'
import ActivityPanel from './ActivityPanel.jsx'
import { searchPlaces } from '../services/v2.js'

const TABS = [
  { id: 'overview', label: 'Overview' },
  { id: 'members', label: 'Travelers' },
  { id: 'expenses', label: 'Expenses' },
  { id: 'itinerary', label: 'Itinerary' }, //added new for itinerary 
  { id: 'settle-up', label: 'Settle up' },
]

export default function TripWorkspace({ tripId, user, onBack, onDeleted }) {
  const [trip, setTrip] = useState(null)
  const [members, setMembers] = useState([])
  const [expenses, setExpenses] = useState([])
  const [itineraries, setItineraries] = useState([]) // itineraries 
  const [settlement, setSettlement] = useState({ balances: [], transfers: [] })
  const [tab, setTab] = useState('overview')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showTripForm, setShowTripForm] = useState(false)
  const [showExpenseForm, setShowExpenseForm] = useState(false)
  const [expensePayerFilter, setExpensePayerFilter] = useState('') // added new for filtering expenses by payer
  const isOwner = trip?.myRole === 'owner'

  const filteredExpenses = expensePayerFilter // filter expenses by payer if a filter is set, otherwise return all expenses
  ? expenses.filter(
      (expense) => String(expense.payer?.userId) === expensePayerFilter,
    )
  : expenses

  const loadWorkspace = useCallback(async () => {
    setError('')
    try {
      const [tripResult, memberResult, expenseResult, settleResult, itinerariesResult] = await Promise.all([
        api(`/trips/${tripId}`),
        api(`/trips/${tripId}/members`),
        api(`/trips/${tripId}/expenses`),
        api(`/trips/${tripId}/settle-up`),
        api(`/trips/${tripId}/itineraries`)
      ])
      setTrip(tripResult)
      setMembers(memberResult)
      setExpenses(expenseResult)
      setSettlement(settleResult)
      setItineraries(itinerariesResult) 
    } catch (requestError) {
      setError(requestError.message)
      if (requestError.status === 404) setTrip(null)
    } finally {
      setLoading(false)
    }
  }, [tripId])

  useEffect(() => {
    setLoading(true)
    loadWorkspace()
  }, [loadWorkspace])

  async function refreshMoney() {
    const [expenseResult, settleResult, tripResult] = await Promise.all([
      api(`/trips/${tripId}/expenses`),
      api(`/trips/${tripId}/settle-up`),
      api(`/trips/${tripId}`),
    ])
    setExpenses(expenseResult)
    setSettlement(settleResult)
    setTrip(tripResult)
  }

  async function deleteTrip() {
    if (!window.confirm(`Delete "${trip.tripName}" and all its trip data? This cannot be undone.`)) return
    try {
      await api(`/trips/${tripId}`, { method: 'DELETE' })
      onDeleted()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  if (loading) {
    return <main className="page-container"><div className="loading-inline"><span className="spinner" />Opening your trip…</div></main>
  }

  if (!trip) {
    return (
      <main className="page-container">
        <button className="back-link" onClick={onBack}>← All trips</button>
        <div className="notice notice-error" role="alert">{error || 'Trip not found.'}</div>
      </main>
    )
  }

  return (
    <main className="page-container trip-workspace">
      <button className="back-link" onClick={onBack}>← All trips</button>
      {error && <div className="notice notice-error" role="alert">{error}</div>}
      <section className="trip-hero">
        <div className="trip-hero-decoration" aria-hidden="true">✳</div>
        <div className="trip-hero-copy">
          <div className="trip-hero-meta">
            <span className={`role-pill ${isOwner ? 'role-owner' : ''}`}>{trip.myRole}</span>
            <span>{dateRange(trip.startDate, trip.endDate)}</span>
          </div>
          <h1>{trip.tripName}</h1>
          <p>{trip.description || 'A good trip is better when it is shared.'}</p>
        </div>
        <div className="trip-hero-actions">
          {isOwner && (
            <>
              <button className="button button-quiet" onClick={() => setShowTripForm(true)}>Edit trip</button>
              <button className="button button-danger-quiet" onClick={deleteTrip}>Delete</button>
            </>
          )}
        </div>
      </section>

      <section className="trip-summary">
        <SummaryItem label="Travelers" value={trip.memberCount} icon="◉" />
        <SummaryItem label="Cities" value={trip.cityCount} icon="⌖" />
        <SummaryItem label="Total trip spend" value={money(trip.totalCost)} icon="$" />
      </section>

      <nav className="tab-bar" aria-label="Trip sections">
        {TABS.map((item) => (
          <button key={item.id} className={`tab-button ${tab === item.id ? 'tab-active' : ''}`} onClick={() => setTab(item.id)}>
            {item.label}
            {item.id === 'expenses' && <span className="tab-count">{expenses.length}</span>}
          </button>
        ))}
      </nav>

      {tab === 'overview' && (
        <section className="overview-grid">
          <article className="panel overview-intro">
            <span className="eyebrow">The trip at a glance</span>
            <h2>Good plans make<br />great memories.</h2>
            <p>{trip.description || 'Use your trip space to keep your travelers, shared costs, and plans together.'}</p>
          </article>
          <article className="panel overview-next">
            <div className="panel-heading"><div><span className="eyebrow">The crew</span><h2>Traveling together</h2></div>
              <button className="text-button" onClick={() => setTab('members')}>See all →</button>
            </div>
            <MemberFaces members={members.slice(0, 5)} />
            <p className="muted">{members.length} {members.length === 1 ? 'person is' : 'people are'} on this trip.</p>
          </article>
          <article className="panel overview-next">
            <div className="panel-heading"><div><span className="eyebrow">Shared spending</span><h2>Money, made clear</h2></div>
              <button className="text-button" onClick={() => setTab('settle-up')}>Settle up →</button>
            </div>
            <div className="overview-total">{money(trip.totalCost)}</div>
            <p className="muted">{expenses.length ? `${expenses.length} shared ${expenses.length === 1 ? 'expense' : 'expenses'} so far.` : 'No expenses recorded yet.'}</p>
          </article>
        </section>
      )}

      {tab === 'itinerary' && (  //added new for itinerary, this renders the ItineraryPanel component when the itinerary tab is selected
        <ItineraryPanel
          tripId={tripId}
          trip={trip}
          isOwner={isOwner}
          itineraries={itineraries}
          onChanged={async () => {
            const [stops, updatedTrip] = await Promise.all([
              api(`/trips/${tripId}/itineraries`),
              api(`/trips/${tripId}`),
            ])
            setItineraries(stops)
            setTrip(updatedTrip) // update trip data in case itinerary changes affect trip summary (like city count)
          }}
        />
      )}

      {tab === 'members' && (
        <MembersPanel
          tripId={tripId}
          members={members}
          isOwner={isOwner}
          onChanged={async () => {
            const [memberResult, tripResult] = await Promise.all([
              api(`/trips/${tripId}/members`),
              api(`/trips/${tripId}`),
            ])
            setMembers(memberResult)
            setTrip(tripResult)
          }}
        />
      )}

      {tab === 'expenses' && (
        <section className="section-content">
          <div className="section-toolbar">
            <div><span className="eyebrow">Keep every dollar in view</span><h2>Trip expenses</h2></div>
            <button className="button button-primary" onClick={() => setShowExpenseForm(true)}><span className="plus">+</span> Add expense</button>
          </div>
          {expenses.length > 0 && ( // added new for filtering expenses by payer, this renders a dropdown to select a traveler to filter the expense list
            <label className="field expense-filter">
              <span>Show expenses paid by</span>
              <select
                value={expensePayerFilter}
                onChange={(event) => setExpensePayerFilter(event.target.value)}
              >
                <option value="">All travelers</option>
                {members.map((member) => (
                  <option key={member.userId} value={member.userId}>
                    {member.firstName} {member.lastName}
                  </option>
                ))}
              </select>
            </label>
          )}

          {expenses.length === 0 ? (
            <EmptyPanel
              title="No expenses yet"
              text="Add the first shared expense to get started."
            />
          ) : filteredExpenses.length === 0 ? (
            <EmptyPanel
              title="No expenses for this traveler"
              text="Choose another traveler or show all expenses."
            />
          ) : (
            <div className="expense-list">
              {filteredExpenses.map((expense) => (
                <ExpenseCard
                  key={expense.expenseId}
                  expense={expense}
                  onEdit={() => setShowExpenseForm(expense)}
                  onDelete={async () => {
                    if (!window.confirm('Delete this expense? This action cannot be undone.')) return
                    try {
                      await api(`/trips/${tripId}/expenses/${expense.expenseId}`, {
                        method: 'DELETE',
                      })
                      await refreshMoney()
                    } catch (requestError) {
                      setError(requestError.message)
                    }
                  }}
                />
              ))}
            </div>
          )}
        </section>
      )}

      {tab === 'settle-up' && (
        <SettleUpPanel settlement={settlement} onRefresh={() => refreshMoney().catch((requestError) => setError(requestError.message))} />
      )}

      {showTripForm && (
        <TripEditForm
          trip={trip}
          onClose={() => setShowTripForm(false)}
          onSaved={(updatedTrip) => {
            setTrip(updatedTrip)
            setShowTripForm(false)
          }}
        />
      )}
      {showExpenseForm && (
        <ExpenseForm
          tripId={tripId}
          trip={trip}
          members={members}
          user={user}
          isOwner={isOwner}
          expense={showExpenseForm === true ? null : showExpenseForm}
          onClose={() => setShowExpenseForm(false)}
          onSaved={async () => {
            setShowExpenseForm(false)
            await refreshMoney()
          }}
        />
      )}
    </main>
  )
}

function SummaryItem({ label, value, icon }) {
  return <div className="summary-item"><span className="summary-icon">{icon}</span><div><span>{label}</span><strong>{value}</strong></div></div>
}

function ItineraryPanel({ tripId, trip, isOwner, itineraries, onChanged }) { // added new for itinerary, this component handles the itinerary tab, allowing users to view, add, edit, and delete city stops for the trip
  const [cities, setCities] = useState([])
  const [form, setForm] = useState(null)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let active = true

    api('/cities') // fetch the list of cities from the API to populate the city selection dropdown in the itinerary form
      .then((result) => {
        if (active) setCities(result)
      })
      .catch((requestError) => {
        if (active) setError(requestError.message)
      })

    return () => {
      active = false
    }
  }, [])

  function startCreate() { // initialize the form state for creating a new city stop, resetting the form fields to default values and clearing any previous errors
    setError('')
    setForm({
      cityName: '',
      region: '',
      country: '',
      arrivalDate: trip.startDate,
      departureDate: trip.endDate,
      notes: '',
    })
  }

  function startEdit(stop) { //  initialize the form state for editing an existing city stop, populating the form with the stop's current data
    setError('')
    setForm({
      itineraryId: stop.itineraryId,
      cityId: String(stop.cityId),
      arrivalDate: stop.arrivalDate,
      departureDate: stop.departureDate,
      notes: stop.notes || '',
    })
  }

  function updateForm(event) {
    setForm((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }))
  }

  async function saveStop(event) {
    event.preventDefault()
    setError('')
    setSaving(true)
  
    try {
      let cityId = Number(form.cityId)
  
      // For a new stop, create or find the city first.
      if (!form.itineraryId) {
        const city = await api('/cities', {
          method: 'POST',
          body: {
            cityName: form.cityName,
            region: form.region,
            country: form.country,
          },
        })
  
        cityId = city.cityId
      }
  
      const body = {
        cityId,
        arrivalDate: form.arrivalDate,
        departureDate: form.departureDate,
        notes: form.notes || null,
      }
  
      if (form.itineraryId) {
        await api(`/trips/${tripId}/itineraries/${form.itineraryId}`, {
          method: 'PUT',
          body,
        })
      } else {
        await api(`/trips/${tripId}/itineraries`, {
          method: 'POST',
          body,
        })
      }
  
      setForm(null)
      await onChanged()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  async function deleteStop(stop) { // handle the deletion of a city stop, prompting the user for confirmation before sending a DELETE request to the API and refreshing the itinerary list upon success
    if (!window.confirm(`Delete the stop in ${stop.cityName}?`)) return

    setError('')
    try {
      await api(`/trips/${tripId}/itineraries/${stop.itineraryId}`, {
        method: 'DELETE',
      })
      await onChanged()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return ( // render the itinerary panel, displaying the list of city stops and providing buttons for adding, editing, and deleting stops based on the user's ownership status
    <section className="section-content">
      <div className="section-toolbar">
        <div>
          <span className="eyebrow">Plan the route</span>
          <h2>City stops</h2>
        </div>
        {isOwner && (
          <button className="button button-primary" onClick={startCreate}>
            Add stop
          </button>
        )}
      </div>

      {error && <div className="notice notice-error" role="alert">{error}</div>}

      {itineraries.length === 0 ? (
        <EmptyPanel title="No city stops yet" text="Add the first stop to this trip." />
      ) : (
        <div className="itinerary-list">
          {itineraries.map((stop) => (
            <article className="panel" key={stop.itineraryId}>
              <div className="panel-heading">
                <h3>{stop.cityName}</h3>
                {isOwner && (
                  <div>
                    <button className="button button-quiet" onClick={() => startEdit(stop)}>
                      Edit
                    </button>
                    <button className="button button-danger-quiet" onClick={() => deleteStop(stop)}>
                      Delete
                    </button>
                  </div>
                )}
              </div>
              <p>{dateRange(stop.arrivalDate, stop.departureDate)}</p>
              <p className="muted">{stop.nights} nights · {stop.activityCount} activities</p>
              {stop.notes && <p>{stop.notes}</p>}
              <ActivityPanel // render the ActivityPanel component for each city stop, passing in the relevant itinerary ID, city ID, arrival and departure dates, and ownership status to allow users to view and manage activities for that stop
                tripId={tripId}
                itineraryId={stop.itineraryId}
                cityId={stop.cityId}
                arrivalDate={stop.arrivalDate}
                departureDate={stop.departureDate}
                canEdit={isOwner}
                onChanged={onChanged}
              />
            </article>
          ))}
        </div>
      )}

      {form && ( // render the modal form for adding or editing a city stop, including fields for selecting a city, specifying arrival and departure dates, and adding optional notes. The form handles validation and submission to the API.
        <Modal
          title={form.itineraryId ? 'Edit city stop' : 'Add a city stop'}
          onClose={() => setForm(null)}
        >
          <form className="form-stack" onSubmit={saveStop}>
            {form.itineraryId ? (
  <label className="field">
    <span>City</span>
    <select
      name="cityId"
      value={form.cityId}
      onChange={updateForm}
      required
    >
      {cities.map((city) => (
        <option key={city.cityId} value={city.cityId}>
          {[city.cityName, city.region, city.country]
            .filter(Boolean)
            .join(', ')}
        </option>
      ))}
    </select>
  </label>
            ) : (
              <>
                <label className="field">
                  <span>City</span>
                  <input
                    name="cityName"
                    value={form.cityName || ''}
                    onChange={updateForm}
                    placeholder="City name"
                    required
                  />
                </label>

                <label className="field">
                  <span>Region or state (optional)</span>
                  <input
                    name="region"
                    value={form.region || ''}
                    onChange={updateForm}
                    placeholder="e.g. Virginia"
                  />
                </label>

                <label className="field">
                  <span>Country</span>
                  <input
                    name="country"
                    value={form.country || ''}
                    onChange={updateForm}
                    placeholder="e.g. United States"
                    required
                  />
                </label>
              </>
            )}

            <div className="form-row">
              <label className="field">
                <span>Arrival date</span>
                <input
                  name="arrivalDate"
                  type="date"
                  value={form.arrivalDate}
                  min={trip.startDate}
                  max={trip.endDate}
                  onChange={updateForm}
                  required
                />
              </label>
              <label className="field">
                <span>Departure date</span>
                <input
                  name="departureDate"
                  type="date"
                  value={form.departureDate}
                  min={form.arrivalDate || trip.startDate}
                  max={trip.endDate}
                  onChange={updateForm}
                  required
                />
              </label>
            </div>

            <label className="field">
              <span>Notes (optional)</span>
              <textarea
                name="notes"
                value={form.notes}
                onChange={updateForm}
                maxLength={2000}
              />
            </label>

            <div className="modal-actions">
              <button className="button button-quiet" type="button" onClick={() => setForm(null)}>
                Cancel
              </button>
              <button className="button button-primary" disabled={saving}>
                {saving ? 'Saving…' : form.itineraryId ? 'Save changes' : 'Add stop'}
              </button>
            </div>
          </form>
        </Modal>
        
      )}
    </section>
  )
}

function MembersPanel({ tripId, members, isOwner, onChanged }) {
  const [email, setEmail] = useState('')
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const [removingId, setRemovingId] = useState(null)

  async function invite(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setBusy(true)
    try {
      await api(`/trips/${tripId}/members`, { method: 'POST', body: { email } })
      setEmail('')
      await onChanged()
    } catch (requestError) {
      setError(requestError.message)
      setFieldErrors(requestError.fieldErrors)
    } finally {
      setBusy(false)
    }
  }

  async function remove(member) {
    if (!window.confirm(`Remove ${member.firstName} ${member.lastName} from this trip?`)) return
    setError('')
    setRemovingId(member.userId)
    try {
      await api(`/trips/${tripId}/members/${member.userId}`, { method: 'DELETE' })
      await onChanged()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setRemovingId(null)
    }
  }

  return (
    <section className="section-content">
      <div className="section-toolbar"><div><span className="eyebrow">The people who make it a trip</span><h2>Your travelers <span className="heading-count">{members.length}</span></h2></div></div>
      {error && <div className="notice notice-error" role="alert">{error}</div>}
      {isOwner && (
        <form className="invite-panel" onSubmit={invite}>
          <div className="invite-copy"><strong>Bring someone along</strong><span>They'll need an existing Trip Planner account.</span></div>
          <div className="invite-controls">
            <label className="sr-only" htmlFor="invite-email">Traveler email</label>
            <input id="invite-email" type="email" placeholder="name@example.com" value={email} onChange={(event) => { setEmail(event.target.value); setFieldErrors({}) }} required aria-invalid={Boolean(fieldErrors.email)} />
            <button className="button button-primary" disabled={busy}>{busy ? 'Inviting…' : 'Invite traveler'}</button>
          </div>
          {fieldErrors.email && <small className="field-error">{fieldErrors.email}</small>}
        </form>
      )}
      <div className="member-list">
        {members.map((member, index) => (
          <article className="member-row" key={member.userId}>
            <div className={`avatar member-avatar avatar-color-${index % 5}`}>{member.firstName?.[0]}{member.lastName?.[0]}</div>
            <div className="member-main"><strong>{member.firstName} {member.lastName}</strong><span>{member.email}</span></div>
            <span className={`role-pill ${member.role === 'owner' ? 'role-owner' : ''}`}>{member.role}</span>
            {isOwner && member.role !== 'owner' && (
              <button className="button button-quiet button-small member-remove" disabled={removingId === member.userId} onClick={() => remove(member)}>
                {removingId === member.userId ? 'Removing…' : 'Remove'}
              </button>
            )}
          </article>
        ))}
      </div>
    </section>
  )
}

function ExpenseCard({ expense, onEdit, onDelete }) {
  const date = new Date(`${expense.expenseDate}T00:00:00`).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })
  return (
    <article className="expense-card">
      <div className="expense-category-icon">{categoryMark(expense.category)}</div>
      <div className="expense-main">
        <div className="expense-title-line"><h3>{expense.description || categoryLabel(expense.category)}</h3><span className="expense-date">{date}</span></div>
        <p>Paid by <strong>{expense.payer.firstName} {expense.payer.lastName}</strong>{expense.location ? ` · ${expense.location}` : ''}</p>
        {expense.place?.name && <p className="muted">Place: {expense.place.name}</p>}
        <div className="expense-shares">
          {expense.shares.map((share) => (
            <span key={share.userId}>{share.firstName} {share.lastName} <strong>{money(share.shareAmount)}</strong></span>
          ))}
        </div>
      </div>
      <div className="expense-side">
        <strong className="expense-amount">{money(expense.amount)}</strong>
        <span className={`category-tag category-${expense.category || 'other'}`}>{categoryLabel(expense.category)}</span>
        {expense.canEdit && <div className="expense-actions">
          <button className="text-button" onClick={onEdit}>Edit</button>
          <button className="text-button danger-text" onClick={onDelete}>Delete</button>
        </div>}
      </div>
    </article>
  )
}

function ExpenseForm({ tripId, trip, members, user, isOwner, expense, onClose, onSaved }) {
  const [values, setValues] = useState({
    description: expense?.description || '',
    amount: expense ? String(expense.amount) : '',
    expenseDate: expense?.expenseDate || trip.startDate,
    category: expense?.category || 'food',
    location: expense?.location || '',
    payerUserId: expense?.payer?.userId ?? user.userId,
    
  })
  const [splitUserIds, setSplitUserIds] = useState(
    expense ? expense.shares.map((share) => share.userId) : members.map((member) => member.userId),
  )
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [saving, setSaving] = useState(false)
  const [placeQuery, setPlaceQuery] = useState(expense?.place?.name || '')
  const [places, setPlaces] = useState([])
  const [placeId, setPlaceId] = useState(
    expense?.place?.placeId ? String(expense.place.placeId) : '',
  )

  useEffect(() => {
    let active = true

    const query = placeQuery.trim()
    if (query.length < 2) {
      setPlaces([])
      return () => {
        active = false
      }
    }

    const timer = setTimeout(() => {
      searchPlaces({ query })
        .then((results) => {
          if (active) setPlaces(results)
        })
        .catch((requestError) => {
          if (active) setError(requestError.message)
        })
    }, 250)

    return () => {
      active = false
      clearTimeout(timer)
    }
  }, [placeQuery])

  function update(event) {
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }))
    setFieldErrors((current) => ({ ...current, [event.target.name]: '' }))
  }

  function toggleSplit(userId) {
    setSplitUserIds((current) => current.includes(userId)
      ? current.filter((id) => id !== userId)
      : [...current, userId])
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    if (splitUserIds.length === 0) {
      setError('Choose at least one traveler to split this expense with.')
      return
    }
    setSaving(true)
    const body = {
      description: values.description || null,
      amount: Number(values.amount),
      expenseDate: values.expenseDate,
      category: values.category || null,
      location: values.location || null,
      placeId: placeId ? Number(placeId) : null,
      splitUserIds,
    }
    if (expense && isOwner) body.payerUserId = Number(values.payerUserId)

    try {
      await api(
        expense
          ? `/trips/${tripId}/expenses/${expense.expenseId}`
          : `/trips/${tripId}/expenses`,
        { method: expense ? 'PUT' : 'POST', body },
      )
      await onSaved()
    } catch (requestError) {
      setError(requestError.message)
      setFieldErrors(requestError.fieldErrors)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal title={expense ? 'Edit expense' : 'Add an expense'} onClose={onClose} className="expense-modal">
      <p className="muted modal-intro">The backend will split the amount evenly and handle the cents.</p>
      <form className="form-stack" onSubmit={submit}>
        <TextField label="What was it for?" name="description" value={values.description} onChange={update} error={fieldErrors.description} maxLength={255} placeholder="e.g. Dinner at the market" />
        <div className="form-row">
          <TextField label="Amount" name="amount" type="number" value={values.amount} onChange={update} error={fieldErrors.amount} min="0.01" step="0.01" required placeholder="0.00" />
          <TextField label="Date" name="expenseDate" type="date" value={values.expenseDate} onChange={update} error={fieldErrors.expenseDate} min={trip.startDate} max={trip.endDate} required />
        </div>
        <div className="form-row">
          <label className="field"><span>Category</span>
            <select name="category" value={values.category} onChange={update}>
              {['food', 'lodging', 'transport', 'activities', 'shopping', 'other'].map((category) => <option value={category} key={category}>{categoryLabel(category)}</option>)}
            </select>
            {fieldErrors.category && <small className="field-error">{fieldErrors.category}</small>}
          </label>
          <TextField label="Location (optional)" name="location" value={values.location} onChange={update} error={fieldErrors.location} maxLength={150} placeholder="Where was it?" />
        </div>

        <label className="field"> {/*added new for place search, this field allows users to search for a place related to the expense, providing an optional selection from the search results*/}
          <span>Find a place (optional)</span>
          <input
            value={placeQuery}
            onChange={(event) => {
              setPlaceQuery(event.target.value)
              setPlaceId('')
            }}
            placeholder="Search places"
          />
          <small className="muted">Type at least two characters to search.</small>
          <select value={placeId} onChange={(event) => setPlaceId(event.target.value)}>
            <option value="">No place selected</option>
            {places.map((place) => (
              <option key={place.placeId} value={place.placeId}>
                {place.name} — {place.cityName}
              </option>
            ))}
          </select>
        </label>

        {isOwner && expense && (
          <label className="field"><span>Paid by</span>
            <select name="payerUserId" value={values.payerUserId} onChange={update}>
              {members.map((member) => <option key={member.userId} value={member.userId}>{member.firstName} {member.lastName}</option>)}
            </select>
          </label>
        )}
        <fieldset className="split-picker">
          <legend>Split equally with <span>Choose at least one traveler</span></legend>
          {members.map((member) => (
            <label className="split-option" key={member.userId}>
              <input type="checkbox" checked={splitUserIds.includes(member.userId)} onChange={() => toggleSplit(member.userId)} />
              <span className={`avatar avatar-small avatar-color-${member.userId % 5}`}>{member.firstName?.[0]}{member.lastName?.[0]}</span>
              <span>{member.firstName} {member.lastName}{member.userId === user.userId ? ' (you)' : ''}</span>
            </label>
          ))}
        </fieldset>
        {error && <div className="notice notice-error" role="alert">{error}</div>}
        <div className="modal-actions">
          <button className="button button-quiet" type="button" onClick={onClose}>Cancel</button>
          <button className="button button-primary" disabled={saving}>{saving ? 'Saving…' : expense ? 'Save changes' : 'Add expense'}</button>
        </div>
      </form>
    </Modal>
  )
}

function TripEditForm({ trip, onClose, onSaved }) {
  const [values, setValues] = useState({
    tripName: trip.tripName,
    description: trip.description || '',
    startDate: trip.startDate,
    endDate: trip.endDate,
  })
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
      const updated = await api(`/trips/${trip.tripId}`, {
        method: 'PUT',
        body: { ...values, description: values.description || null },
      })
      onSaved(updated)
    } catch (requestError) {
      setError(requestError.message)
      setFieldErrors(requestError.fieldErrors)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal title="Edit trip details" onClose={onClose}>
      <form className="form-stack" onSubmit={submit}>
        <TripFields values={values} update={update} fieldErrors={fieldErrors} />
        {error && <div className="notice notice-error" role="alert">{error}</div>}
        <div className="modal-actions">
          <button className="button button-quiet" type="button" onClick={onClose}>Cancel</button>
          <button className="button button-primary" disabled={saving}>{saving ? 'Saving…' : 'Save trip'}</button>
        </div>
      </form>
    </Modal>
  )
}

function SettleUpPanel({ settlement, onRefresh }) {
  return (
    <section className="section-content">
      <div className="section-toolbar">
        <div><span className="eyebrow">No spreadsheets, no awkward math</span><h2>Settle up</h2></div>
        <button className="button button-quiet" onClick={onRefresh}>Refresh balances</button>
      </div>
      <div className="settle-grid">
        <article className="panel balance-panel">
          <div className="panel-heading"><div><span className="eyebrow">Trip totals</span><h3>Who paid what</h3></div></div>
          {settlement.balances.length === 0 ? <p className="muted">No balances to show yet.</p> : (
            <div className="balance-list">
              {settlement.balances.map((balance) => (
                <div className="balance-row" key={balance.userId}>
                  <div className={`avatar avatar-color-${balance.userId % 5}`}>{balance.firstName?.[0]}{balance.lastName?.[0]}</div>
                  <div className="balance-person"><strong>{balance.firstName} {balance.lastName}</strong><span>Paid {money(balance.paid)} · share {money(balance.owed)}</span></div>
                  <strong className={balance.net >= 0 ? 'net-positive' : 'net-negative'}>{balance.net >= 0 ? '+' : '−'}{money(Math.abs(balance.net))}</strong>
                </div>
              ))}
            </div>
          )}
          <p className="balance-legend"><span className="legend-dot positive-dot" /> Gets back <span className="legend-dot negative-dot" /> Owes</p>
        </article>
        <article className="panel transfer-panel">
          <div className="panel-heading"><div><span className="eyebrow">The easy part</span><h3>Suggested payments</h3></div><span className="transfer-icon">↗</span></div>
          {settlement.transfers.length === 0 ? (
            <div className="settled-state"><span>✓</span><strong>All settled up</strong><p>Everyone is square. Nice work, team.</p></div>
          ) : (
            <div className="transfer-list">
              {settlement.transfers.map((transfer, index) => (
                <div className="transfer-row" key={`${transfer.fromUserId}-${transfer.toUserId}-${index}`}>
                  <div><strong>{transfer.fromName}</strong><span> pays </span><strong>{transfer.toName}</strong></div>
                  <b>{money(transfer.amount)}</b>
                </div>
              ))}
            </div>
          )}
        </article>
      </div>
    </section>
  )
}

function MemberFaces({ members }) {
  if (!members.length) return <p className="muted">Invite someone to join the adventure.</p>
  return <div className="member-faces">{members.map((member, index) => (
    <span className={`avatar avatar-overlap avatar-color-${index % 5}`} title={`${member.firstName} ${member.lastName}`} key={member.userId}>
      {member.firstName?.[0]}{member.lastName?.[0]}
    </span>
  ))}</div>
}

function EmptyPanel({ title, text }) {
  return <div className="empty-panel"><span className="empty-panel-star">✳</span><h3>{title}</h3><p>{text}</p></div>
}

function categoryMark(category) {
  return ({ food: '✳', lodging: '⌂', transport: '↗', activities: '✦', shopping: '◇', other: '·' })[category] || '·'
}

function categoryLabel(category) {
  return category ? category.charAt(0).toUpperCase() + category.slice(1) : 'Other'
}
