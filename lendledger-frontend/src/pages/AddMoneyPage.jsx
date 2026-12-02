// Form to record money you lent or borrowed. Only an amount - no payment method.
import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { createMoneyTransaction } from '../api/transactionApi';
import ContactSelect from '../components/ContactSelect';
import DirectionToggle from '../components/DirectionToggle';
import ErrorAlert from '../components/ErrorAlert';
import { getErrorMessage, getFieldErrors, todayISO } from '../utils/format';

export default function AddMoneyPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [form, setForm] = useState({
    contactId: searchParams.get('contactId') || '',
    direction: 'LEND',
    amount: '',
    transactionDate: todayISO(),
    dueDate: '',
    note: '',
  });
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
      const saved = await createMoneyTransaction({
        ...form,
        contactId: form.contactId ? Number(form.contactId) : null,
        amount: form.amount === '' ? null : form.amount,
        dueDate: form.dueDate || null,
      });
      navigate(`/transactions/${saved.id}`);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const invalid = (name) => (fieldErrors[name] ? 'is-invalid' : '');

  return (
    <div className="mx-auto" style={{ maxWidth: 640 }}>
      <h1 className="h3 mb-3"><i className="bi bi-cash-coin text-success me-2" />Add money record</h1>

      <form className="card card-body shadow-sm border-0" onSubmit={handleSubmit} noValidate>
        <ErrorAlert message={error} />

        <DirectionToggle value={form.direction} onChange={(direction) => setForm({ ...form, direction })} />

        <div className="mb-3">
          <label className="form-label" htmlFor="contactId">Contact *</label>
          <ContactSelect id="contactId" name="contactId" value={form.contactId} onChange={handleChange}
                         isInvalid={Boolean(fieldErrors.contactId)} />
          <div className="invalid-feedback">{fieldErrors.contactId}</div>
          <div className="form-text">Not in the list? <Link to="/contacts">Add a contact first</Link>.</div>
        </div>

        <div className="mb-3">
          <label className="form-label" htmlFor="amount">Amount (৳) *</label>
          <input id="amount" name="amount" type="number" min="0.01" step="0.01" inputMode="decimal"
                 className={`form-control ${invalid('amount')}`} value={form.amount} onChange={handleChange} />
          <div className="invalid-feedback">{fieldErrors.amount}</div>
        </div>

        <div className="row g-3 mb-3">
          <div className="col-sm-6">
            <label className="form-label" htmlFor="transactionDate">Date *</label>
            <input id="transactionDate" name="transactionDate" type="date" max={todayISO()}
                   className={`form-control ${invalid('transactionDate')}`} value={form.transactionDate} onChange={handleChange} />
            <div className="invalid-feedback">{fieldErrors.transactionDate}</div>
          </div>
          <div className="col-sm-6">
            <label className="form-label" htmlFor="dueDate">Due date</label>
            <input id="dueDate" name="dueDate" type="date" min={todayISO()}
                   className={`form-control ${invalid('dueDate')}`} value={form.dueDate} onChange={handleChange} />
            <div className="invalid-feedback">{fieldErrors.dueDate}</div>
          </div>
        </div>

        <div className="mb-3">
          <label className="form-label" htmlFor="note">Note</label>
          <textarea id="note" name="note" rows="2" maxLength={500}
                    className={`form-control ${invalid('note')}`} value={form.note} onChange={handleChange} />
          <div className="invalid-feedback">{fieldErrors.note}</div>
        </div>

        <div className="d-flex gap-2 justify-content-end">
          <button type="button" className="btn btn-outline-secondary" onClick={() => navigate(-1)}>Cancel</button>
          <button type="submit" className="btn btn-success" disabled={saving}>
            {saving && <span className="spinner-border spinner-border-sm me-2" />}
            Save record
          </button>
        </div>
      </form>
    </div>
  );
}
