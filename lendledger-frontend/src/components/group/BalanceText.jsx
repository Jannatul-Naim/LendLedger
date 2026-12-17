// "gets back ৳ 2,800.00" / "owes ৳ 700.00" / "settled" - the meaning of a group balance in words,
// so the sign is never shown by color alone.
import { formatMoney } from '../../utils/format';

export default function BalanceText({ value, me = false }) {
  const n = Number(value);
  if (n === 0) {
    return <span className="text-muted"><i className="bi bi-check-circle me-1" />settled</span>;
  }
  const getsBack = n > 0;
  return (
    <span className={`text-nowrap ${getsBack ? 'text-success' : 'text-danger'}`}>
      <i className={`bi ${getsBack ? 'bi-arrow-down-left' : 'bi-arrow-up-right'} me-1`} />
      {getsBack ? (me ? 'you get back ' : 'gets back ') : (me ? 'you owe ' : 'owes ')}
      <span className="fw-semibold">{formatMoney(Math.abs(n))}</span>
    </span>
  );
}
