// One contact: details, edit/delete, shortcuts to add records, and all records with this contact.
import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { deleteContact, getContact } from '../api/contactApi';
import { getTransactions } from '../api/transactionApi';
import ContactFormModal from '../components/ContactFormModal';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import Pagination from '../components/Pagination';
import TransactionList from '../components/TransactionList';
import { getErrorMessage } from '../utils/format';

export default function ContactDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [contact, setContact] = useState(null);
  const [records, setRecords] = useState(null);
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');
  const [showEdit, setShowEdit] = useState(false);

  useEffect(() => {
    getContact(id)
      .then(setContact)
      .catch((err) => setError(getErrorMessage(err)));
  }, [id]);

  const loadRecords = useCallback(() => {
    getTransactions({ contactId: id, page, size: 10, sort: 'transactionDate,desc' })
      .then(setRecords)
      .catch((err) => setError(getErrorMessage(err)));
  }, [id, page]);

  useEffect(loadRecords, [loadRecords]);

  const handleDelete = async () => {
    if (!window.confirm(`Delete contact "${contact.name}"?`)) return;
    try {
      await deleteContact(id);
      navigate('/contacts');
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  if (!contact) return error ? <ErrorAlert message={error} /> : <Loading />;

  return (
    <>
      <Link to="/contacts" className="small text-decoration-none">
        <i className="bi bi-arrow-left" /> Contacts
      </Link>

      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 my-3">
        <h1 className="h3 mb-0">{contact.name}</h1>
        <div className="d-flex gap-2">
          <button type="button" className="btn btn-outline-secondary" onClick={() => setShowEdit(true)}>
            <i className="bi bi-pencil me-1" /> Edit
          </button>
          <button type="button" className="btn btn-outline-danger" onClick={handleDelete}>
            <i className="bi bi-trash me-1" /> Delete
          </button>
        </div>
      </div>

      <ErrorAlert message={error} onClose={() => setError('')} />

      <div className="row g-3">
        <div className="col-lg-4">
          <div className="card shadow-sm border-0">
            <div className="card-body">
              <dl className="mb-0">
                <dt className="small text-muted">Phone</dt>
                <dd>{contact.phone || '-'}</dd>
                <dt className="small text-muted">Email</dt>
                <dd className="text-break">{contact.email || '-'}</dd>
                <dt className="small text-muted">Note</dt>
                <dd>{contact.note || '-'}</dd>
                <dt className="small text-muted">LendLedger account</dt>
                <dd className="mb-0">
                  {contact.linked ? (
                    <span className="text-success"><i className="bi bi-link-45deg" /> Linked to {contact.linkedUserName}</span>
                  ) : (
                    <span className="text-muted">Not registered</span>
                  )}
                </dd>
              </dl>
            </div>
            <div className="card-footer bg-white d-grid gap-2">
              <Link to={`/transactions/new/money?contactId=${contact.id}`} className="btn btn-success btn-sm">
                <i className="bi bi-cash-coin me-1" /> Add money record
              </Link>
              <Link to={`/transactions/new/item?contactId=${contact.id}`} className="btn btn-warning btn-sm">
                <i className="bi bi-box-seam me-1" /> Add item record
              </Link>
            </div>
          </div>
        </div>

        <div className="col-lg-8">
          <div className="card shadow-sm border-0">
            <div className="card-header bg-white fw-semibold">
              Records with {contact.name}
              {records && <span className="text-muted fw-normal"> ({records.totalElements})</span>}
            </div>
            {records === null ? (
              <Loading />
            ) : (
              <>
                <TransactionList transactions={records.content} showContact={false}
                                 emptyText="No records with this contact yet." />
                <div className="p-2">
                  <Pagination pageData={records} onPageChange={setPage} />
                </div>
              </>
            )}
          </div>
        </div>
      </div>

      <ContactFormModal
        show={showEdit}
        contact={contact}
        onClose={() => setShowEdit(false)}
        onSaved={(saved) => {
          setContact(saved);
          setShowEdit(false);
        }}
      />
    </>
  );
}
