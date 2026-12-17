// Home = greeting, quick actions, records waiting for MY confirmation (Update 2)
// and the 5 latest records. Real statistics and charts come with the Python service in Update 3.
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { getSharedTransactions, getTransactions } from '../api/transactionApi';
import TransactionList from '../components/TransactionList';
import Loading from '../components/Loading';
import ErrorAlert from '../components/ErrorAlert';
import { getErrorMessage } from '../utils/format';

const QUICK_ACTIONS = [
  { to: '/transactions/new/money', icon: 'bi-cash-coin', color: 'success', title: 'Add money record', text: 'Money you lent or borrowed' },
  { to: '/transactions/new/item', icon: 'bi-box-seam', color: 'warning', title: 'Add item record', text: 'Books, gadgets, anything' },
  { to: '/transactions?direction=LEND', icon: 'bi-arrow-up-right-circle', color: 'primary', title: 'What I lent', text: 'People who owe you' },
  { to: '/transactions?direction=BORROW', icon: 'bi-arrow-down-left-circle', color: 'danger', title: 'What I borrowed', text: 'What you owe others' },
];

export default function HomePage() {
  const { user } = useAuth();
  const [recent, setRecent] = useState(null);
  const [error, setError] = useState('');
  const [waiting, setWaiting] = useState(null);

  useEffect(() => {
    getSharedTransactions({ status: 'PENDING_CONFIRMATION', page: 0, size: 5, sort: 'createdAt,desc' })
      .then(setWaiting)
      .catch(() => setWaiting(null));
  }, []);

  useEffect(() => {
    getTransactions({ page: 0, size: 5, sort: 'createdAt,desc' })
      .then((data) => setRecent(data.content))
      .catch((err) => setError(getErrorMessage(err)));
  }, []);

  return (
    <>
      <h1 className="h3 mb-1">Hello, {user?.fullName?.split(' ')[0]} 👋</h1>
      <p className="text-muted">Here is a quick overview of your lend &amp; borrow records.</p>

      <div className="row g-3 mb-4">
        {QUICK_ACTIONS.map((a) => (
          <div className="col-6 col-lg-3" key={a.to}>
            <Link to={a.to} className="card h-100 text-decoration-none shadow-sm border-0">
              <div className="card-body">
                <i className={`bi ${a.icon} fs-2 text-${a.color}`} />
                <div className="fw-semibold mt-2 text-body">{a.title}</div>
                <div className="small text-muted">{a.text}</div>
              </div>
            </Link>
          </div>
        ))}
      </div>

      {waiting?.totalElements > 0 && (
        <div className="card shadow-sm border-0 border-start border-primary border-4 mb-4">
          <div className="card-header bg-white d-flex justify-content-between align-items-center">
            <span className="fw-semibold">
              <i className="bi bi-patch-question text-primary me-2" />
              Waiting for your confirmation ({waiting.totalElements})
            </span>
            <Link to="/shared?status=PENDING_CONFIRMATION" className="small">View all</Link>
          </div>
          <TransactionList transactions={waiting.content} />
        </div>
      )}

      <div className="row g-3">
        <div className="col-lg-8">
          <div className="card shadow-sm border-0">
            <div className="card-header bg-white d-flex justify-content-between align-items-center">
              <span className="fw-semibold">Recently added</span>
              <Link to="/transactions" className="small">View all</Link>
            </div>
            <ErrorAlert message={error} />
            {recent === null && !error ? (
              <Loading />
            ) : (
              <TransactionList transactions={recent} emptyText="No records yet - add your first one!" />
            )}
          </div>
        </div>
        <div className="col-lg-4">
          <div className="card shadow-sm border-0 h-100">
            <div className="card-body text-center text-muted d-flex flex-column justify-content-center">
              <i className="bi bi-bar-chart-line fs-1 mb-2" />
              <div className="fw-semibold">Dashboard statistics</div>
              <div className="small">Totals and charts will appear here in a later update.</div>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}
