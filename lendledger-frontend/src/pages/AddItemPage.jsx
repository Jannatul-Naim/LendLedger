// Form to record an item you lent or borrowed, with an optional photo (sent as multipart/form-data).
import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { createItemTransaction } from '../api/transactionApi';
import ContactSelect from '../components/ContactSelect';
import DirectionToggle from '../components/DirectionToggle';
import ErrorAlert from '../components/ErrorAlert';
import { ITEM_CONDITIONS } from '../utils/constants';
import { getErrorMessage, getFieldErrors, todayISO } from '../utils/format';

const MAX_PHOTO_MB = 5;

export default function AddItemPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [form, setForm] = useState({
    contactId: searchParams.get('contactId') || '',
    direction: 'LEND',
    itemName: '',
    description: '',
    conditionGiven: 'GOOD',
    transactionDate: todayISO(),
    expectedReturnDate: '',
    note: '',
  });
  const [photo, setPhoto] = useState(null);
  const [preview, setPreview] = useState(null);
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  // Free the preview URL when it is no longer needed
  useEffect(() => () => preview && URL.revokeObjectURL(preview), [preview]);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handlePhoto = (e) => {
    const file = e.target.files[0];
    setError('');
    if (!file) {
      setPhoto(null);
      setPreview(null);
      return;
    }
    if (file.size > MAX_PHOTO_MB * 1024 * 1024) {
      setError(`Photo is too large (maximum ${MAX_PHOTO_MB} MB)`);
      e.target.value = '';
      return;
    }
    setPhoto(file);
    setPreview(URL.createObjectURL(file));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const saved = await createItemTransaction(form, photo);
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
      <h1 className="h3 mb-3"><i className="bi bi-box-seam text-warning me-2" />Add item record</h1>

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

        <div className="row g-3 mb-3">
          <div className="col-sm-8">
            <label className="form-label" htmlFor="itemName">Item name *</label>
            <input id="itemName" name="itemName" maxLength={100} placeholder="e.g. Calculator"
                   className={`form-control ${invalid('itemName')}`} value={form.itemName} onChange={handleChange} />
            <div className="invalid-feedback">{fieldErrors.itemName}</div>
          </div>
          <div className="col-sm-4">
            <label className="form-label" htmlFor="conditionGiven">Condition *</label>
            <select id="conditionGiven" name="conditionGiven" className={`form-select ${invalid('conditionGiven')}`}
                    value={form.conditionGiven} onChange={handleChange}>
              {ITEM_CONDITIONS.map((c) => <option key={c} value={c}>{c.charAt(0) + c.slice(1).toLowerCase()}</option>)}
            </select>
            <div className="invalid-feedback">{fieldErrors.conditionGiven}</div>
          </div>
        </div>

        <div className="mb-3">
          <label className="form-label" htmlFor="description">Description</label>
          <textarea id="description" name="description" rows="2" maxLength={500}
                    className={`form-control ${invalid('description')}`} value={form.description} onChange={handleChange} />
          <div className="invalid-feedback">{fieldErrors.description}</div>
        </div>

        <div className="row g-3 mb-3">
          <div className="col-sm-6">
            <label className="form-label" htmlFor="transactionDate">Date given *</label>
            <input id="transactionDate" name="transactionDate" type="date" max={todayISO()}
                   className={`form-control ${invalid('transactionDate')}`} value={form.transactionDate} onChange={handleChange} />
            <div className="invalid-feedback">{fieldErrors.transactionDate}</div>
          </div>
          <div className="col-sm-6">
            <label className="form-label" htmlFor="expectedReturnDate">Expected return date</label>
            <input id="expectedReturnDate" name="expectedReturnDate" type="date" min={todayISO()}
                   className={`form-control ${invalid('expectedReturnDate')}`} value={form.expectedReturnDate} onChange={handleChange} />
            <div className="invalid-feedback">{fieldErrors.expectedReturnDate}</div>
          </div>
        </div>

        <div className="mb-3">
          <label className="form-label" htmlFor="photo">Photo (optional, max {MAX_PHOTO_MB} MB)</label>
          <input id="photo" type="file" accept="image/jpeg,image/png,image/gif,image/webp"
                 className="form-control" onChange={handlePhoto} />
          {preview && <img src={preview} alt="Preview" className="img-thumbnail mt-2 item-photo" />}
        </div>

        <div className="mb-3">
          <label className="form-label" htmlFor="note">Note</label>
          <textarea id="note" name="note" rows="2" maxLength={500}
                    className={`form-control ${invalid('note')}`} value={form.note} onChange={handleChange} />
          <div className="invalid-feedback">{fieldErrors.note}</div>
        </div>

        <div className="d-flex gap-2 justify-content-end">
          <button type="button" className="btn btn-outline-secondary" onClick={() => navigate(-1)}>Cancel</button>
          <button type="submit" className="btn btn-warning" disabled={saving}>
            {saving && <span className="spinner-border spinner-border-sm me-2" />}
            Save record
          </button>
        </div>
      </form>
    </div>
  );
}
