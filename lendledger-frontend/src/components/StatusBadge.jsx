// Colored badge for a transaction status, e.g. "Overdue" in red.
import { STATUSES } from '../utils/constants';

export default function StatusBadge({ status }) {
  const info = STATUSES[status] || { label: status, color: 'secondary' };
  return <span className={`badge text-bg-${info.color}`}>{info.label}</span>;
}
