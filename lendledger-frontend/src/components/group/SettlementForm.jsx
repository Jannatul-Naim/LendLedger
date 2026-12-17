// "Record a payment" form: someone paid back money inside the group.
// You can only record payments you made or received (the backend checks this too).
import { useState } from 'react';
import { addSettlement } from '../../api/groupApi';
import { getErrorMessage, getFieldErrors, todayISO } from '../../utils/format';
import ErrorAlert from '../ErrorAlert';

export default function SettlementForm({ groupId, members, myId, onAdded, onCancel }) {
  const others = members.filter((m) => m.userId !== myId);
  const [form, setForm] = useState({
    iPaid: 'true', otherId: String(others[0]?.userId ?? ''), amount: '', settledDate: todayISO(), note: '',
  });
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    const other = Number(form.otherId);
    const iPaid = form.iPaid === 'true';
    try {
      const saved = await addSettlement(groupId, {
        fromUserId: iPaid ? myId : other,
        toUserId: iPaid ? other : myId,
        amount: form.amount,
        settledDate: form.settledDate,
        note: form.note,
      });
      onAdded(saved);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  if (others.length === 0) {
    return <div className="alert alert-info">Add another member first.</div>;
  }

  return (
    <form className="card card-body shadow-sm border-0 mb-3" onSubmit={handleSubmit} noValidate>
      <h2 className="h6">Record a payment</h2>
      <ErrorAlert message={error} />
      <div className="row g-2">
        <div className="col-sm-4">
          <label className="form-label small" htmlFor="set-direction">Who paid?</label>
          <select id="set-direction" name="iPaid" className="form-select" value={form.iPaid} onChange={change}>
            <option value="true">I paid</option>
            <option value="false">I received</option>
          </select>
        </div>
        <div className="col-sm-8">
          <label className="form-label small" htmlFor="set-other">{form.iPaid === 'true' ? 'To' : 'From'}</label>
          <select id="set-other" name="otherId" className="form-select" value={form.otherId} onChange={change}>
            {others.map((m) => <option key={m.userId} value={m.userId}>{m.fullName}</option>)}
          </select>
        </div>
        <div className="col-6">
          <label className="form-label small" htmlFor="set-amount">Amount (৳) *</label>
          <input id="set-amount" name="amount" type="number" min="0.01" step="0.01" inputMode="decimal"
            className={`form-control ${fieldErrors.amount ? 'is-invalid' : ''}`} value={form.amount} onChange={change} />
          <div className="invalid-feedback">{fieldErrors.amount}</div>
        </div>
        <div className="col-6">
          <label className="form-label small" htmlFor="set-date">Date *</label>
          <input id="set-date" name="settledDate" type="date" max={todayISO()}
            className={`form-control ${fieldErrors.settledDate ? 'is-invalid' : ''}`} value={form.settledDate} onChange={change} />
          <div className="invalid-feedback">{fieldErrors.settledDate}</div>
        </div>
        <div className="col-12">
          <label className="form-label small" htmlFor="set-note">Note</label>
          <input id="set-note" name="note" className="form-control" value={form.note} onChange={change} maxLength={500} />
        </div>
      </div>
      <div className="d-flex gap-2 justify-content-end mt-2">
        <button type="button" className="btn btn-outline-secondary" onClick={onCancel}>Cancel</button>
        <button type="submit" className="btn btn-success" disabled={saving}>
          {saving && <span className="spinner-border spinner-border-sm me-2" />}Save payment
        </button>
      </div>
    </form>
  );
}
