// A centered Bootstrap spinner.
export default function Loading({ text = 'Loading...' }) {
  return (
    <div className="d-flex flex-column align-items-center justify-content-center py-5 text-muted">
      <div className="spinner-border text-primary mb-2" role="status" />
      <span>{text}</span>
    </div>
  );
}
