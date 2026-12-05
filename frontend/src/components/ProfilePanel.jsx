import { useEffect, useState } from 'react'
import { Modal } from './Dashboard.jsx'
import { getProfile, saveProfile } from '../services/v2.js'

export default function ProfilePanel({ onClose }) {
  const [values, setValues] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phoneText: '',
  })
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [saved, setSaved] = useState(false)

  useEffect(() => {
    let active = true

    getProfile()
      .then((profile) => {
        if (!active) return
        setValues({
          firstName: profile.firstName || '',
          lastName: profile.lastName || '',
          email: profile.email || '',
          phoneText: (profile.phoneNumbers || []).join('\n'),
        })
      })
      .catch((requestError) => {
        if (active) setError(requestError.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => { active = false }
  }, [])

  function update(event) {
    setSaved(false)
    setError('')
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setSaved(false)

    const firstName = values.firstName.trim()
    const lastName = values.lastName.trim()
    const phoneNumbers = values.phoneText.split('\n').map((phone) => phone.trim()).filter(Boolean)

    if (!firstName || !lastName) {
      setError('Enter both your first and last name.')
      return
    }
    if (phoneNumbers.some((phone) => phone.length > 20)) {
      setError('Each phone number must be 20 characters or fewer.')
      return
    }

    setSaving(true)
    try {
      const updated = await saveProfile({ firstName, lastName, phoneNumbers })
      setValues({
        firstName: updated.firstName || '',
        lastName: updated.lastName || '',
        email: updated.email || '',
        phoneText: (updated.phoneNumbers || []).join('\n'),
      })
      setSaved(true)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal title="Your profile" onClose={onClose}>
      {loading ? (
        <div className="loading-inline"><span className="spinner" />Loading profile…</div>
      ) : (
        <>
          <p className="muted modal-intro">Demo profile changes are temporary and reset when the page reloads.</p>
          {error && <div className="notice notice-error" role="alert">{error}</div>}
          {saved && <div className="notice notice-success" role="status">Demo profile updated.</div>}
          <form className="form-stack" onSubmit={submit}>
            <div className="form-row">
              <label className="field">
                <span>First name</span>
                <input name="firstName" value={values.firstName} onChange={update} maxLength={50} autoComplete="given-name" required />
              </label>
              <label className="field">
                <span>Last name</span>
                <input name="lastName" value={values.lastName} onChange={update} maxLength={50} autoComplete="family-name" required />
              </label>
            </div>
            <label className="field">
              <span>Email</span>
              <input name="email" type="email" value={values.email} readOnly />
              <small className="muted">Email editing is not included in this demo.</small>
            </label>
            <label className="field">
              <span>Phone numbers</span>
              <textarea name="phoneText" value={values.phoneText} onChange={update} rows={3} placeholder="Enter one phone number per line" />
              <small className="muted">Demo only. Enter one phone number per line.</small>
            </label>
            <div className="modal-actions">
              <button className="button button-quiet" type="button" onClick={onClose}>Close</button>
              <button className="button button-primary" disabled={saving}>{saving ? 'Saving…' : 'Save profile'}</button>
            </div>
          </form>
        </>
      )}
    </Modal>
  )
}
