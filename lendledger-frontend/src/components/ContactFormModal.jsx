// Add / edit contact dialog. It is a Bootstrap modal whose visibility is controlled
// by React state (so we do not need Bootstrap's JavaScript).
import { useEffect, useState } from 'react';
import { createContact, updateContact } from '../api/contactApi';
import { getErrorMessage, getFieldErrors } from '../utils/format';
import ErrorAlert from './ErrorAlert';

const EMPTY = { name: '', phone: '', email: '', note: '' };

export default function ContactFormModal({ show, contact, onClose, onSaved }) {
  const [form, setForm] = useState(EMPTY);
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const isEdit = Boolean(contact);

  // Fill the form whenever the modal opens
  useEffect(() => {
    if (show) {
      setForm(
        contact
          ? { name: contact.name, phone: contact.phone || '', email: contact.email || '', note: contact.note || '' }
          : EMPTY
      );
      setFieldErrors({});
      setError('');
    }
  }, [show, contact]);

  if (!show) return null;

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const saved = isEdit ? await updateContact(contact.id, form) : await createContact(form);
      onSaved(saved);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const field = (name, label, type = 'text', props = {}) => (
    <div className="mb-3">
      <label htmlFor={`contact-${name}`} className="form-label">
        {label}
      </label>
      <input
        id={`contact-${name}`}
        name={name}
        type={type}
        className={`form-control ${fieldErrors[name] ? 'is-invalid' : ''}`}
        value={form[name]}
        onChange={handleChange}
        {...props}
      />
      <div className="invalid-feedback">{fieldErrors[name]}</div>
    </div>
  );

  return (
    <>
      <div className="modal-backdrop-custom" onClick={onClose} />
      <div className="modal d-block" tabIndex="-1" role="dialog" aria-modal="true">
        <div className="modal-dialog modal-dialog-centered">
          <form className="modal-content" onSubmit={handleSubmit} noValidate>
            <div className="modal-header">
              <h5 className="modal-title">{isEdit ? 'Edit contact' : 'Add contact'}</h5>
              <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />
            </div>
            <div className="modal-body">
              <ErrorAlert message={error} />
              {field('name', 'Name *', 'text', { required: true, maxLength: 100, autoFocus: true })}
              {field('phone', 'Phone', 'tel', { placeholder: '01XXXXXXXXX' })}
              {field('email', 'Email', 'email', { placeholder: 'name@example.com' })}
              <div className="mb-1">
                <label htmlFor="contact-note" className="form-label">
                  Note
                </label>
                <textarea
                  id="contact-note"
                  name="note"
                  rows="2"
                  className={`form-control ${fieldErrors.note ? 'is-invalid' : ''}`}
                  value={form.note}
                  onChange={handleChange}
                  maxLength={500}
                />
                <div className="invalid-feedback">{fieldErrors.note}</div>
              </div>
              <div className="form-text">
                <i className="bi bi-link-45deg" /> If the phone or email belongs to a LendLedger user, the contact is
                linked to their account automatically.
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn btn-outline-secondary" onClick={onClose}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving && <span className="spinner-border spinner-border-sm me-2" />}
                {isEdit ? 'Save changes' : 'Add contact'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </>
  );
}
