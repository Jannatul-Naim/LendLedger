// Values that must match the Java enums in the backend.

export const DIRECTIONS = {
  LEND: { label: 'Lent', verb: 'I lent', icon: 'bi-arrow-up-right', color: 'success' },
  BORROW: { label: 'Borrowed', verb: 'I borrowed', icon: 'bi-arrow-down-left', color: 'danger' },
};

export const STATUSES = {
  PENDING_CONFIRMATION: { label: 'Pending confirmation', color: 'secondary' },
  ACTIVE: { label: 'Active', color: 'primary' },
  PARTIALLY_PAID: { label: 'Partially paid', color: 'info' },
  OVERDUE: { label: 'Overdue', color: 'danger' },
  SETTLED: { label: 'Settled', color: 'success' },
  CANCELLED: { label: 'Cancelled', color: 'dark' },
};

export const ITEM_CONDITIONS = ['NEW', 'GOOD', 'FAIR', 'DAMAGED'];

export const SORT_OPTIONS = [
  { value: 'transactionDate,desc', label: 'Newest first' },
  { value: 'transactionDate,asc', label: 'Oldest first' },
  { value: 'dueDate,asc', label: 'Due date (soonest)' },
  { value: 'contact.name,asc', label: 'Contact (A-Z)' },
  { value: 'status,asc', label: 'Status' },
];

export const PAGE_SIZES = [5, 10, 20, 50];

/** Statuses in which a record is "open": it can be repaid/returned, reminded and become overdue. */
export const OPEN_STATUSES = ['ACTIVE', 'PARTIALLY_PAID', 'OVERDUE'];

/** Icon + color for each notification type (Java enum NotificationType). */
export const NOTIFICATION_TYPES = {
  CONFIRMATION_REQUEST: { icon: 'bi-patch-question', color: 'primary' },
  CONFIRMED: { icon: 'bi-patch-check', color: 'success' },
  REJECTED: { icon: 'bi-x-octagon', color: 'danger' },
  CANCELLED: { icon: 'bi-slash-circle', color: 'secondary' },
  REPAYMENT: { icon: 'bi-cash-stack', color: 'success' },
  ITEM_RETURNED: { icon: 'bi-box-arrow-in-left', color: 'success' },
  DUE_SOON: { icon: 'bi-hourglass-split', color: 'warning' },
  OVERDUE: { icon: 'bi-alarm', color: 'danger' },
  REMINDER: { icon: 'bi-bell', color: 'info' },
};
