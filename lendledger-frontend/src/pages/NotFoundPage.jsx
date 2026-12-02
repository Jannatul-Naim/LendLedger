import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <div className="text-center py-5">
      <i className="bi bi-signpost-split display-1 text-muted" />
      <h1 className="h3 mt-3">Page not found</h1>
      <Link to="/" className="btn btn-primary mt-2">Back to Home</Link>
    </div>
  );
}
