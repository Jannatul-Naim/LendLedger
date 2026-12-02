// Red Bootstrap alert, shown only when there is a message.
export default function ErrorAlert({ message, onClose }) {
  if (!message) return null;
  return (
    <div className="alert alert-danger d-flex align-items-start" role="alert">
      <i className="bi bi-exclamation-triangle-fill me-2" />
      <div className="flex-grow-1">{message}</div>
      {onClose && <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />}
    </div>
  );
}
