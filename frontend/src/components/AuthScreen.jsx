// Login and registration forms that establish the backend's session cookie.
import { useState } from 'react'
import { api } from '../api.js'

export default function AuthScreen({ onAuthenticated, initialError = '' }) {
  const [registering, setRegistering] = useState(false)
  const [values, setValues] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
  })
  const [error, setError] = useState(initialError)
  const [fieldErrors, setFieldErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  function update(event) {
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }))
    setFieldErrors((current) => ({ ...current, [event.target.name]: '' }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setSubmitting(true)
    try {
      const user = await api(registering ? '/auth/register' : '/auth/login', {
        method: 'POST',
        body: registering
          ? values
          : { email: values.email, password: values.password },
      })
      onAuthenticated(user)
    } catch (requestError) {
      setError(requestError.message)
      setFieldErrors(requestError.fieldErrors)
    } finally {
      setSubmitting(false)
    }
  }

  function switchMode() {
    setRegistering((current) => !current)
    setError('')
    setFieldErrors({})
  }

  return (
    <main className="auth-page">
      <section className="auth-aside">
        <div className="auth-aside-content">
          <span className="eyebrow eyebrow-light">Make room for the good stuff</span>
          <h1>Better trips<br />start together.</h1>
          <p>One place for your plans, your people, and every shared expense along the way.</p>
          <div className="aside-stamp" aria-hidden="true">GO<br />SOMEWHERE</div>
        </div>
        <div className="auth-aside-footer">A little more adventure, a lot less admin.</div>
      </section>
      <section className="auth-content">
        <div className="auth-form-wrap">
          <div className="mobile-brand"><span className="brand-mark">T</span> wayfarer<span className="brand-period">.</span></div>
          <span className="eyebrow">{registering ? 'Your next chapter' : 'Welcome back'}</span>
          <h2>{registering ? 'Create your account' : 'Sign in to your trips'}</h2>
          <p className="muted">{registering ? 'Get everyone on the same page.' : 'Pick up right where the adventure left off.'}</p>
          {error && <div className="notice notice-error" role="alert">{error}</div>}
          <form onSubmit={submit} className="form-stack">
            {registering && (
              <div className="form-row">
                <Field label="First name" name="firstName" value={values.firstName} onChange={update} error={fieldErrors.firstName} autoComplete="given-name" />
                <Field label="Last name" name="lastName" value={values.lastName} onChange={update} error={fieldErrors.lastName} autoComplete="family-name" />
              </div>
            )}
            <Field label="Email address" name="email" type="email" value={values.email} onChange={update} error={fieldErrors.email} autoComplete="email" />
            <Field label="Password" name="password" type="password" value={values.password} onChange={update} error={fieldErrors.password} autoComplete={registering ? 'new-password' : 'current-password'} />
            <button className="button button-primary button-wide" disabled={submitting}>
              {submitting ? 'One moment…' : registering ? 'Create account' : 'Sign in'}
              {!submitting && <span aria-hidden="true">→</span>}
            </button>
          </form>
          <p className="auth-switch">
            {registering ? 'Already have an account?' : 'New around here?'}{' '}
            <button type="button" className="text-button" onClick={switchMode}>
              {registering ? 'Sign in' : 'Create an account'}
            </button>
          </p>
          {!registering && (
            <div className="demo-hint">
              <span className="demo-hint-icon">i</span>
              <span>Demo tip: seeded accounts use <strong>Password123!</strong></span>
            </div>
          )}
        </div>
      </section>
    </main>
  )
}

function Field({ label, name, value, onChange, error, type = 'text', ...props }) {
  return (
    <label className="field">
      <span>{label}</span>
      <input
        name={name}
        type={type}
        value={value}
        onChange={onChange}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${name}-error` : undefined}
        required
        {...props}
      />
      {error && <small className="field-error" id={`${name}-error`}>{error}</small>}
    </label>
  )
}
