// Small helper functions used by many pages.
import { API_URL } from '../api/axios';

/** 1500 -> "৳ 1,500.00" */
export function formatMoney(value) {
  if (value === null || value === undefined) return '-';
  return `৳\u00a0${Number(value).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

/** "2026-12-31" -> "31 Dec 2026" (parsed as a local date, so no time-zone shift) */
export function formatDate(isoDate) {
  if (!isoDate) return '-';
  const [year, month, day] = isoDate.slice(0, 10).split('-').map(Number);
  return new Date(year, month - 1, day).toLocaleDateString('en-GB', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

/** Today's date as "YYYY-MM-DD" in the user's own time zone (for <input type="date">). */
export function todayISO() {
  return new Date().toLocaleDateString('en-CA');
}

/** "/uploads/items/a.jpg" -> "http://localhost:8080/uploads/items/a.jpg" */
export function fileUrl(path) {
  if (!path) return null;
  return path.startsWith('http') ? path : `${API_URL}${path}`;
}

/** Best human-readable message from an Axios error (uses our backend's ErrorResponse JSON). */
export function getErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (!error?.response) {
    return 'Cannot reach the server. Is the backend running on ' + API_URL + '?';
  }
  return error.response.data?.message || fallback;
}

/** Field-level validation errors from the backend, e.g. { amount: "Amount must be greater than zero" } */
export function getFieldErrors(error) {
  return error?.response?.data?.fieldErrors || {};
}
