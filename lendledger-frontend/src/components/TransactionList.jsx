// ONE list for money AND item records (polymorphism on the frontend side):
// every record brings its own "displayValue" from the backend
// ("৳ 1,500.00" for money, "Camera (GOOD)" for items), so the list does not care about the type.
import { useNavigate } from 'react-router-dom';
import StatusBadge from './StatusBadge';
import { DIRECTIONS } from '../utils/constants';
import { formatDate } from '../utils/format';

export default function TransactionList({ transactions, showContact = true, emptyText = 'No records found.' }) {
  const navigate = useNavigate();

  if (!transactions || transactions.length === 0) {
    return (
      <div className="text-center text-muted py-5">
        <i className="bi bi-inbox fs-1 d-block mb-2" />
        {emptyText}
      </div>
    );
  }

  return (
    <div className="list-group list-group-flush">
      {transactions.map((tx) => {
        const direction = DIRECTIONS[tx.direction];
        const isMoney = tx.type === 'MONEY';
        return (
          <button
            type="button"
            key={tx.id}
            className="list-group-item list-group-item-action d-flex align-items-center gap-3 py-3"
            onClick={() => navigate(`/transactions/${tx.id}`)}
          >
            <div className={`tx-icon bg-${isMoney ? 'success' : 'warning'}-subtle`}>
              <i className={`bi ${isMoney ? 'bi-cash-coin text-success' : 'bi-box-seam text-warning'}`} />
            </div>

            <div className="flex-grow-1 text-start" style={{ minWidth: 0 }}>
              <div className="fw-semibold text-truncate">{tx.displayValue}</div>
              <div className="small text-muted text-truncate">
                <i className={`bi ${direction.icon} text-${direction.color} me-1`} />
                {direction.label}
                {showContact && (
                  <>
                    {' '}
                    {tx.direction === 'LEND' ? 'to' : 'from'} <strong>{tx.contactName}</strong>
                  </>
                )}
                {' · '}
                {formatDate(tx.transactionDate)}
              </div>
            </div>

            <div className="text-end flex-shrink-0">
              <StatusBadge status={tx.status} />
              {tx.dueDate && (
                <div className={`small mt-1 ${tx.pastDue ? 'text-danger fw-semibold' : 'text-muted'}`}>
                  {tx.pastDue && <i className="bi bi-alarm me-1" />}
                  Due {formatDate(tx.dueDate)}
                </div>
              )}
            </div>
          </button>
        );
      })}
    </div>
  );
}
