// Contacts list with search, plus the add/edit modal and delete.
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { deleteContact, getContacts } from '../api/contactApi';
import ContactFormModal from '../components/ContactFormModal';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import { getErrorMessage } from '../utils/format';

export default function ContactsPage() {
  const [contacts, setContacts] = useState(null);
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [modal, setModal] = useState({ show: false, contact: null });

  // Reload when the search text changes (small delay so we don't call the API on every key press)
  useEffect(() => {
    const timer = setTimeout(() => {
      getContacts(search)
        .then(setContacts)
        .catch((err) => setError(getErrorMessage(err)));
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const reload = () => getContacts(search).then(setContacts);

  const handleSaved = () => {
    setModal({ show: false, contact: null });
    reload();
  };

  const handleDelete = async (contact) => {
    if (!window.confirm(`Delete contact "${contact.name}"?`)) return;
    try {
      await deleteContact(contact.id);
      reload();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h1 className="h3 mb-0">Contacts</h1>
        <button type="button" className="btn btn-primary" onClick={() => setModal({ show: true, contact: null })}>
          <i className="bi bi-person-plus me-1" /> Add contact
        </button>
      </div>

      <div className="input-group mb-3">
        <span className="input-group-text"><i className="bi bi-search" /></span>
        <input
          type="search"
          className="form-control"
          placeholder="Search by name, phone or email"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      <ErrorAlert message={error} onClose={() => setError('')} />

      <div className="card shadow-sm border-0">
        {contacts === null ? (
          <Loading />
        ) : contacts.length === 0 ? (
          <div className="text-center text-muted py-5">
            <i className="bi bi-people fs-1 d-block mb-2" />
            {search ? 'No contacts match your search.' : 'No contacts yet. Add the people you lend to or borrow from.'}
          </div>
        ) : (
          <ul className="list-group list-group-flush">
            {contacts.map((c) => (
              <li key={c.id} className="list-group-item d-flex align-items-center gap-3 py-3">
                <div className="tx-icon bg-primary-subtle text-primary fw-bold">{c.name.charAt(0).toUpperCase()}</div>
                <div className="flex-grow-1" style={{ minWidth: 0 }}>
                  <Link to={`/contacts/${c.id}`} className="fw-semibold text-decoration-none">
                    {c.name}
                  </Link>
                  {c.linked && (
                    <span className="badge text-bg-success ms-2" title={`Linked to ${c.linkedUserName}`}>
                      <i className="bi bi-link-45deg" /> LendLedger user
                    </span>
                  )}
                  <div className="small text-muted text-truncate">
                    {[c.phone, c.email].filter(Boolean).join(' · ') || 'No phone or email'}
                  </div>
                </div>
                <div className="btn-group btn-group-sm flex-shrink-0">
                  <button type="button" className="btn btn-outline-secondary" title="Edit"
                          onClick={() => setModal({ show: true, contact: c })}>
                    <i className="bi bi-pencil" />
                  </button>
                  <button type="button" className="btn btn-outline-danger" title="Delete" onClick={() => handleDelete(c)}>
                    <i className="bi bi-trash" />
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>

      <ContactFormModal
        show={modal.show}
        contact={modal.contact}
        onClose={() => setModal({ show: false, contact: null })}
        onSaved={handleSaved}
      />
    </>
  );
}
