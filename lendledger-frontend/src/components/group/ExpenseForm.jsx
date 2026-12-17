// "Add expense" form. The user picks HOW to split (equal, exact, percent, shares) and,
// for everyone taking part, types the value that split type needs.
// The server does the real calculation with the matching SplitStrategy; the line under
// the table only helps the user see if the numbers add up before saving.
import { useState } from 'react';
import { addExpense } from '../../api/groupApi';
import { SPLIT_TYPES } from '../../utils/constants';
import { formatMoney, getErrorMessage, getFieldErrors, todayISO } from '../../utils/format';
import ErrorAlert from '../ErrorAlert';

export default function ExpenseForm({ groupId, members, myId, onAdded, onCancel }) {
  const [form, setForm] = useState({
    description: '', amount: '', paidByUserId: String(myId), expenseDate: todayISO(), splitType: 'EQUAL', note: '',
  });
  const [included, setIncluded] = useState(() => Object.fromEntries(members.map((m) => [m.userId, true])));
  const [values, setValues] = useState({});
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const split = SPLIT_TYPES[form.splitType];
  const people = members.filter((m) => included[m.userId]);
  const amount = Number(form.amount) || 0;
  const typedSum = people.reduce((sum, m) => sum + (Number(values[m.userId]) || 0), 0);

  /** A friendly "does it add up?" line for the chosen split type. */
  const hint = () => {
    if (people.length === 0) return { ok: false, text: 'Tick at least one person.' };
    switch (form.splitType) {
      case 'EQUAL':
        return { ok: true, text: `${formatMoney(amount / people.length)} each (${people.length} people)` };
      case 'EXACT': {
        const left = amount - typedSum;
        return Math.abs(left) < 0.005
          ? { ok: true, text: `Adds up to ${formatMoney(amount)}` }
          : { ok: false, text: `${formatMoney(typedSum)} of ${formatMoney(amount)} - ${formatMoney(Math.abs(left))} ${left > 0 ? 'left' : 'too much'}` };
      }
      case 'PERCENTAGE':
        return Math.abs(typedSum - 100) < 0.00005
          ? { ok: true, text: '100 % - adds up' }
          : { ok: false, text: `${Number(typedSum.toFixed(4))} % of 100 %` };
      default:
        return typedSum > 0
          ? { ok: true, text: `${typedSum} shares in total = ${formatMoney(amount / typedSum)} per share` }
          : { ok: false, text: 'Type the shares (e.g. 1 each).' };
    }
  };

  /** Rough preview of one person's share (the server's rounding is exact). */
  const preview = (userId) => {
    const v = Number(values[userId]) || 0;
    switch (form.splitType) {
      case 'EQUAL': return amount / people.length;
      case 'EXACT': return v;
      case 'PERCENTAGE': return (amount * v) / 100;
      default: return typedSum > 0 ? (amount * v) / typedSum : 0;
    }
  };

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const shares = people.map((m) => ({
        userId: m.userId,
        value: form.splitType === 'EQUAL' ? null : values[m.userId] || '0',
      }));
      const saved = await addExpense(groupId, { ...form, paidByUserId: Number(form.paidByUserId), shares });
      onAdded(saved);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const h = hint();
  return (
    <form className="card card-body shadow-sm border-0 mb-3" onSubmit={handleSubmit} noValidate>
      <h2 className="h6">Add an expense</h2>
      <ErrorAlert message={error} />
      <div className="row g-2">
        <div className="col-md-6">
          <label className="form-label small" htmlFor="exp-description">What was it for? *</label>
          <input id="exp-description" name="description" className={`form-control ${fieldErrors.description ? 'is-invalid' : ''}`}
            value={form.description} onChange={change} maxLength={150} placeholder="e.g. Hotel" autoFocus />
          <div className="invalid-feedback">{fieldErrors.description}</div>
        </div>
        <div className="col-6 col-md-3">
          <label className="form-label small" htmlFor="exp-amount">Amount (৳) *</label>
          <input id="exp-amount" name="amount" type="number" min="0.01" step="0.01" inputMode="decimal"
            className={`form-control ${fieldErrors.amount ? 'is-invalid' : ''}`} value={form.amount} onChange={change} />
          <div className="invalid-feedback">{fieldErrors.amount}</div>
        </div>
        <div className="col-6 col-md-3">
          <label className="form-label small" htmlFor="exp-date">Date *</label>
          <input id="exp-date" name="expenseDate" type="date" max={todayISO()}
            className={`form-control ${fieldErrors.expenseDate ? 'is-invalid' : ''}`} value={form.expenseDate} onChange={change} />
          <div className="invalid-feedback">{fieldErrors.expenseDate}</div>
        </div>
        <div className="col-6">
          <label className="form-label small" htmlFor="exp-paid-by">Paid by</label>
          <select id="exp-paid-by" name="paidByUserId" className="form-select" value={form.paidByUserId} onChange={change}>
            {members.map((m) => (
              <option key={m.userId} value={m.userId}>{m.userId === myId ? `Me (${m.fullName})` : m.fullName}</option>
            ))}
          </select>
        </div>
        <div className="col-6">
          <label className="form-label small" htmlFor="exp-split">Split</label>
          <select id="exp-split" name="splitType" className="form-select" value={form.splitType} onChange={change}>
            {Object.entries(SPLIT_TYPES).map(([key, s]) => <option key={key} value={key}>{s.label}</option>)}
          </select>
        </div>
      </div>

      <div className="small text-muted mt-2">{split.help}</div>
      <div className="table-responsive">
        <table className="table table-sm align-middle mb-1 mt-1">
          <thead>
            <tr>
              <th>Person</th>
              {split.valueLabel && <th style={{ width: 120 }}>{split.valueLabel}</th>}
              <th className="text-end">Share</th>
            </tr>
          </thead>
          <tbody>
            {members.map((m) => (
              <tr key={m.userId}>
                <td>
                  <label className="d-flex align-items-center gap-2 mb-0">
                    <input type="checkbox" className="form-check-input m-0" checked={Boolean(included[m.userId])}
                      onChange={() => setIncluded({ ...included, [m.userId]: !included[m.userId] })} />
                    {m.fullName}
                  </label>
                </td>
                {split.valueLabel && (
                  <td>
                    <input type="number" min="0" step="any" inputMode="decimal" className="form-control form-control-sm"
                      aria-label={`${split.valueLabel} for ${m.fullName}`} disabled={!included[m.userId]}
                      value={values[m.userId] ?? ''} onChange={(e) => setValues({ ...values, [m.userId]: e.target.value })} />
                  </td>
                )}
                <td className="text-end text-muted small">
                  {included[m.userId] && amount > 0 ? formatMoney(preview(m.userId)) : '-'}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className={`small mb-2 ${h.ok ? 'text-success' : 'text-danger'}`}>
        <i className={`bi ${h.ok ? 'bi-check-circle' : 'bi-exclamation-circle'} me-1`} />{h.text}
      </div>

      <div className="mb-2">
        <label className="form-label small" htmlFor="exp-note">Note</label>
        <input id="exp-note" name="note" className="form-control" value={form.note} onChange={change} maxLength={500} />
      </div>
      <div className="d-flex gap-2 justify-content-end">
        <button type="button" className="btn btn-outline-secondary" onClick={onCancel}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving && <span className="spinner-border spinner-border-sm me-2" />}Save expense
        </button>
      </div>
    </form>
  );
}
