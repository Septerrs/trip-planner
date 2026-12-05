import { useEffect, useState } from 'react'
import { Modal } from './Dashboard.jsx'
import {
  createActivity,
  deleteActivity,
  listActivities,
  searchPlaces,
  updateActivity,
} from '../services/v2.js'

const ACTIVITY_TYPES = [
  'meal',
  'activity',
  'sightseeing',
  'lodging',
  'transport',
  'shopping',
  'other',
]

export default function ActivityPanel({
  itineraryId,
  cityId,
  arrivalDate,
  departureDate,
  canEdit = true, // Demo assumption; confirm backend permissions for real use.
}) {
  const [activities, setActivities] = useState([])
  const [places, setPlaces] = useState([])
  const [form, setForm] = useState(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    async function loadDemoData() {
      setLoading(true)
      setError('')

      try {
        const [activityResults, placeResults] = await Promise.all([
          listActivities(itineraryId),
          searchPlaces({ cityId }),
        ])

        if (!active) return

        // Keep demo place links in the selected stop's city.
        const cityPlaceIds = new Set(placeResults.map((place) => place.placeId))
        const visibleActivities = activityResults.map((activity) => {
          const hasPlaceInThisCity =
            activity.placeId == null || cityPlaceIds.has(activity.placeId)

          const dateIsInStop =
            activity.scheduledDate >= arrivalDate &&
            activity.scheduledDate <= departureDate

          return {
            ...activity,
            scheduledDate: dateIsInStop
              ? activity.scheduledDate
              : arrivalDate,
            placeId: hasPlaceInThisCity ? activity.placeId : null,
            placeName: hasPlaceInThisCity ? activity.placeName : null,
          }
        })

        setActivities(visibleActivities)
        setPlaces(placeResults)
      } catch (requestError) {
        if (active) setError(requestError.message)
      } finally {
        if (active) setLoading(false)
      }
    }

    loadDemoData()

    return () => {
      active = false
    }
  }, [itineraryId, cityId, arrivalDate, departureDate])

  function startCreate() {
    setError('')
    setForm({
      itemType: 'activity',
      scheduledDate: arrivalDate,
      startTime: '',
      endTime: '',
      notes: '',
      placeId: '',
    })
  }

  function startEdit(activity) {
    setError('')
    setForm({
      itemNo: activity.itemNo,
      itemType: activity.itemType,
      scheduledDate: activity.scheduledDate,
      startTime: activity.startTime || '',
      endTime: activity.endTime || '',
      notes: activity.notes || '',
      placeId: activity.placeId ? String(activity.placeId) : '',
    })
  }

  function updateForm(event) {
    setForm((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }))
  }

  async function saveActivity(event) {
    event.preventDefault()
    setError('')

    if (
      form.startTime &&
      form.endTime &&
      form.endTime <= form.startTime
    ) {
      setError('End time must be later than start time.')
      return
    }

    setSaving(true)

    const selectedPlace = places.find(
      (place) => place.placeId === Number(form.placeId),
    )

    const activityData = {
      itemType: form.itemType,
      scheduledDate: form.scheduledDate,
      startTime: form.startTime || null,
      endTime: form.endTime || null,
      notes: form.notes.trim() || null,
      placeId: selectedPlace?.placeId ?? null,
      placeName: selectedPlace?.name ?? null,
      isDemo: true,
    }

    try {
      let savedActivity

      if (form.itemNo) {
        savedActivity = await updateActivity(
          itineraryId,
          form.itemNo,
          activityData,
        )
        setActivities((current) =>
          current.map((activity) =>
            activity.itemNo === savedActivity.itemNo
              ? savedActivity
              : activity,
          ),
        )
      } else {
        savedActivity = await createActivity(itineraryId, activityData)
        setActivities((current) => [...current, savedActivity])
      }

      setForm(null)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  async function removeActivity(activity) {
    if (!window.confirm(`Delete this ${activity.itemType}?`)) return

    setError('')

    try {
      await deleteActivity(itineraryId, activity.itemNo)
      setActivities((current) =>
        current.filter((item) => item.itemNo !== activity.itemNo),
      )
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return (
    <section className="activity-panel">
      <div className="section-toolbar">
        <div>
          <span className="eyebrow">Make the most of each stop</span>
          <h3>Activities</h3>
        </div>

        {canEdit && (
          <button
            className="button button-primary"
            type="button"
            onClick={startCreate}
          >
            Add activity
          </button>
        )}
      </div>

      {error && (
        <div className="notice notice-error" role="alert">
          {error}
        </div>
      )}

      {loading ? (
        <div className="loading-inline">
          <span className="spinner" />
          Loading activities…
        </div>
      ) : activities.length === 0 ? (
        <div className="empty-panel">
          <h4>No activities planned</h4>
          <p>Add a meal, visit, or other plan for this city stop.</p>
        </div>
      ) : (
        <div className="activity-list">
          {activities.map((activity) => (
            <article className="panel activity-card" key={activity.itemNo}>
              <div className="panel-heading">
                <div>
                  <span className="category-tag">
                    {activity.itemType}
                  </span>
                  <h4>{activity.placeName || activity.itemType}</h4>
                </div>

                {canEdit && (
                  <div className="expense-actions">
                    <button
                      className="text-button"
                      type="button"
                      onClick={() => startEdit(activity)}
                    >
                      Edit
                    </button>
                    <button
                      className="text-button danger-text"
                      type="button"
                      onClick={() => removeActivity(activity)}
                    >
                      Delete
                    </button>
                  </div>
                )}
              </div>

              <p>
                {formatDate(activity.scheduledDate)}
                {activity.startTime && ` · ${activity.startTime.slice(0, 5)}`}
                {activity.endTime && `–${activity.endTime.slice(0, 5)}`}
              </p>

              {activity.notes && (
                <p className="muted">{activity.notes}</p>
              )}
            </article>
          ))}
        </div>
      )}

      {form && (
        <Modal
          title={form.itemNo ? 'Edit activity' : 'Add an activity'}
          onClose={() => setForm(null)}
        >
          <form className="form-stack" onSubmit={saveActivity}>
            <label className="field">
              <span>Type</span>
              <select
                name="itemType"
                value={form.itemType}
                onChange={updateForm}
                required
              >
                {ACTIVITY_TYPES.map((type) => (
                  <option value={type} key={type}>
                    {capitalize(type)}
                  </option>
                ))}
              </select>
            </label>

            <label className="field">
              <span>Date</span>
              <input
                name="scheduledDate"
                type="date"
                value={form.scheduledDate}
                min={arrivalDate}
                max={departureDate}
                onChange={updateForm}
                required
              />
            </label>

            <div className="form-row">
              <label className="field">
                <span>Start time (optional)</span>
                <input
                  name="startTime"
                  type="time"
                  value={form.startTime}
                  onChange={updateForm}
                />
              </label>

              <label className="field">
                <span>End time (optional)</span>
                <input
                  name="endTime"
                  type="time"
                  value={form.endTime}
                  onChange={updateForm}
                />
              </label>
            </div>

            <label className="field">
              <span>Place (optional)</span>
              <select
                name="placeId"
                value={form.placeId}
                onChange={updateForm}
              >
                <option value="">No place selected</option>
                {places.map((place) => (
                  <option value={place.placeId} key={place.placeId}>
                    {place.name}
                  </option>
                ))}
              </select>
              <small className="muted">
                Demo places only. They are not saved to the backend.
              </small>
            </label>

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
              <button
                className="button button-quiet"
                type="button"
                onClick={() => setForm(null)}
              >
                Cancel
              </button>
              <button className="button button-primary" disabled={saving}>
                {saving
                  ? 'Saving…'
                  : form.itemNo
                    ? 'Save changes'
                    : 'Add activity'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </section>
  )
}

function formatDate(value) {
  if (!value) return ''

  return new Date(`${value}T00:00:00`).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  })
}

function capitalize(value) {
  return value.charAt(0).toUpperCase() + value.slice(1)
}