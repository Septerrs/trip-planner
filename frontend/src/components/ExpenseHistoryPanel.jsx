import { useEffect, useState } from 'react'
import { Modal, money } from './Dashboard.jsx'
import { getExpenseHistory } from '../services/v2.js'

export default function ExpenseHistoryPanel({ tripId, expense, onClose }) {
  const [history, setHistory] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true

    if (!expense?.expenseId) {
      setError('No expense was selected.')
      setLoading(false)
      return () => { active = false }
    }

    setLoading(true)
    setError('')
    getExpenseHistory(tripId, expense.expenseId)
      .then((results) => { if (active) setHistory(results) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoading(false) })

    return () => { active = false }
  }, [tripId, expense?.expenseId])

  return (
    <Modal title="Expense history" onClose={onClose}>
      <div className="history-expense-summary">
        <strong>{expense?.description || 'Expense'}</strong>
        {expense?.amount != null && <span>{money(expense.amount)}</span>}
      </div>
      <p className="muted modal-intro">Demo history only. These entries are not loaded from the database.</p>
      {error && <div className="notice notice-error" role="alert">{error}</div>}
      {loading ? (
        <div className="loading-inline"><span className="spinner" />Loading history…</div>
      ) : history.length === 0 ? (
        <div className="empty-panel"><h3>No history to show</h3><p>This demo expense has no history entries.</p></div>
      ) : (
        <ol className="history-list">
          {history.map((entry) => (
            <li className="panel history-entry" key={entry.auditId}>
              <div className="panel-heading">
                <strong>{historyAction(entry.action)}</strong>
                <time dateTime={entry.changedAt}>{formatDateTime(entry.changedAt)}</time>
              </div>
              <p>Changed by {entry.actorName || 'Trip member'}</p>
              {(entry.oldDescription || entry.newDescription) && (
                <p className="muted">Description: {entry.oldDescription || 'None'} → {entry.newDescription || 'None'}</p>
              )}
              {(entry.oldAmount != null || entry.newAmount != null) && (
                <p className="muted">Amount: {formatAmount(entry.oldAmount)} → {formatAmount(entry.newAmount)}</p>
              )}
            </li>
          ))}
        </ol>
      )}
      <div className="modal-actions">
        <button className="button button-quiet" onClick={onClose}>Close</button>
      </div>
    </Modal>
  )
}

function historyAction(action) {
  if (action === 'DELETE') return 'Expense deleted'
  if (action === 'UPDATE') return 'Expense updated'
  return 'Expense changed'
}

function formatAmount(amount) {
  return amount == null ? '—' : money(amount)
}

function formatDateTime(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })
}
