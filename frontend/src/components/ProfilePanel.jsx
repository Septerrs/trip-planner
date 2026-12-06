import { useEffect, useState } from 'react'
import { Modal } from './Dashboard.jsx'
import { getProfile, saveProfile } from '../services/v2.js'

export default function ProfilePanel({ onClose }) {
  const [values, setValues] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phoneNumbers: [],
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
          phoneNumbers: profile.phoneNumbers || [],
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

  function updatePhone(index, value) {
    setSaved(false)
    setError('')
    setValues((current) => ({
      ...current,
      phoneNumbers: current.phoneNumbers.map((phone, phoneIndex) =>
        phoneIndex === index ? value : phone,
      ),
    }))
  }

  function addPhone() {
    setSaved(false)
    setValues((current) => ({
      ...current,
      phoneNumbers: [...current.phoneNumbers, ''],
    }))
  }

  function removePhone(index) {
    setSaved(false)
    setValues((current) => ({
      ...current,
      phoneNumbers: current.phoneNumbers.filter((_, phoneIndex) => phoneIndex !== index),
    }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setSaved(false)

    const firstName = values.firstName.trim()
    const lastName = values.lastName.trim()
    const phoneNumbers = values.phoneNumbers.map((phone) => phone.trim()).filter(Boolean)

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
        phoneNumbers: updated.phoneNumbers || [],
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
          <p className="muted modal-intro">Keep your contact information up to date.</p>
          {error && <div className="notice notice-error" role="alert">{error}</div>}
          {saved && <div className="notice notice-success" role="status">Profile updated.</div>}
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
            <div className="field">
              <span>Phone numbers</span>
              {values.phoneNumbers.map((phone, index) => (
                <div className="phone-number-row" key={index}>
                  <label className="sr-only" htmlFor={`profile-phone-${index}`}>
                    Phone number {index + 1}
                  </label>
                  <input
                    id={`profile-phone-${index}`}
                    type="tel"
                    autoComplete="tel"
                    inputMode="tel"
                    maxLength={20}
                    value={phone}
                    onChange={(event) => updatePhone(index, event.target.value)}
                    placeholder="e.g. +1 555 123 4567"
                  />
                  <button
                    className="text-button phone-number-remove"
                    type="button"
                    onClick={() => removePhone(index)}
                    aria-label={`Remove phone number ${index + 1}`}
                  >
                    Remove
                  </button>
                </div>
              ))}
              <button className="button button-quiet button-small" type="button" onClick={addPhone}>
                + Add phone number
              </button>
              <small className="muted">Include the country code when needed. Each number can be up to 20 characters.</small>
            </div>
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
