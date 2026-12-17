// Item records: the owner marks the item as returned (condition + date). This settles the record.
import { useState } from 'react';
import { markReturned } from '../../api/transactionApi';
import ErrorAlert from '../ErrorAlert';
import { ITEM_CONDITIONS } from '../../utils/constants';
import { getErrorMessage, getFieldErrors, todayISO } from '../../utils/format';

export default function ReturnItemForm({ tx, onChanged }) {
  const [form, setForm] = useState({ conditionReturned: tx.item.conditionGiven, returnedDate: todayISO() });
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      onChanged(await markReturned(tx.id, form));
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <form className="card shadow-sm border-0 mt-3" onSubmit={handleSubmit} noValidate>
      <div className="card-header bg-white fw-semibold">
        <i className="bi bi-box-arrow-in-left me-2" />Mark as returned
      </div>
      <div className="card-body">
        <ErrorAlert message={error} onClose={() => setError('')} />
        <div className="row g-2">
          <div className="col-sm-6">
            <label className="form-label small" htmlFor="rt-condition">Condition when returned</label>
            <select id="rt-condition" name="conditionReturned" className="form-select"
                    value={form.conditionReturned} onChange={handleChange}>
              {ITEM_CONDITIONS.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
          <div className="col-sm-6">
            <label className="form-label small" htmlFor="rt-date">Returned on</label>
            <input id="rt-date" name="returnedDate" type="date" max={todayISO()} min={tx.transactionDate}
                   className={`form-control ${fieldErrors.returnedDate ? 'is-invalid' : ''}`}
                   value={form.returnedDate} onChange={handleChange} />
            <div className="invalid-feedback">{fieldErrors.returnedDate}</div>
          </div>
        </div>
        <div className="text-end mt-2">
          <button type="submit" className="btn btn-success" disabled={saving}>
            {saving && <span className="spinner-border spinner-border-sm me-2" />}
            <i className="bi bi-check2-circle me-1" />Item is back
          </button>
        </div>
      </div>
    </form>
  );
}
