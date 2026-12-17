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

// ---------------- Update 3 ----------------

/** Group notification types (added to NOTIFICATION_TYPES below). */
Object.assign(NOTIFICATION_TYPES, {
  GROUP_ADDED: { icon: 'bi-people', color: 'primary' },
  GROUP_EXPENSE: { icon: 'bi-receipt', color: 'warning' },
  GROUP_SETTLEMENT: { icon: 'bi-arrow-left-right', color: 'success' },
});

/**
 * How a group expense is divided (Java enum SplitType -> one SplitStrategy class each).
 * valueLabel = what the user types per person (null = nothing to type).
 */
export const SPLIT_TYPES = {
  EQUAL: { label: 'Equally', valueLabel: null, help: 'Everybody ticked pays the same.' },
  EXACT: { label: 'Exact amounts', valueLabel: 'Amount (৳)', help: 'Type each amount - they must add up to the total.' },
  PERCENTAGE: { label: 'Percentages', valueLabel: '%', help: 'Type each percent - they must add up to 100 %.' },
  SHARES: { label: 'Shares', valueLabel: 'Shares', help: 'E.g. 2 for an adult and 1 for a child.' },
};

/**
 * Chart colors (categorical slots 1 and 2 of a validated colorblind-safe palette).
 * Text never uses these - only the bars.
 */
export const CHART_COLORS = {
  lent: '#257de0',
  borrowed: '#f47230',
  single: '#257de0',
  grid: '#e9ecef',
  text: '#6c757d',
};
