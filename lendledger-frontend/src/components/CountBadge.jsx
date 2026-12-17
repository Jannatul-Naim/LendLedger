// Small red counter (e.g. unread notifications). Shows nothing for 0; "99+" for big numbers.
export default function CountBadge({ count, className = '' }) {
  if (!count) return null;
  return (
    <span className={`badge rounded-pill text-bg-danger ${className}`}>
      {count > 99 ? '99+' : count}
      <span className="visually-hidden"> unread</span>
    </span>
  );
}
