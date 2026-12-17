// Calls to /api/transactions (money + item records)
import api from './axios';

/**
 * params can contain: type, direction, status, contactId, from, to, q, page, size, sort
 * Empty values are removed so the backend only receives real filters.
 */
export const getTransactions = (params) => {
  const clean = Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined)
  );
  return api.get('/transactions', { params: clean }).then((res) => res.data);
};

export const getTransaction = (id) => api.get(`/transactions/${id}`).then((res) => res.data);

export const createMoneyTransaction = (data) =>
  api.post('/transactions/money', data).then((res) => res.data);

/** fields = plain object of text fields, photo = File or null */
export const createItemTransaction = (fields, photo) => {
  const formData = new FormData();
  Object.entries(fields).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) {
      formData.append(key, value);
    }
  });
  if (photo) {
    formData.append('photo', photo);
  }
  return api.post('/transactions/item', formData).then((res) => res.data);
};

export const updateTransaction = (id, data) => api.put(`/transactions/${id}`, data).then((res) => res.data);

export const deleteTransaction = (id) => api.delete(`/transactions/${id}`);

// ---------------- Update 2 ----------------

/** Records other people created with ME as their linked contact. direction is from MY side. */
export const getSharedTransactions = (params) => {
  const clean = Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== '' && value !== null && value !== undefined)
  );
  return api.get('/transactions/shared', { params: clean }).then((res) => res.data);
};

/** data = { amount, paidDate, note } */
export const addRepayment = (id, data) => api.post(`/transactions/${id}/repayments`, data).then((res) => res.data);

export const getRepayments = (id) => api.get(`/transactions/${id}/repayments`).then((res) => res.data);

/** data = { conditionReturned, returnedDate } */
export const markReturned = (id, data) => api.post(`/transactions/${id}/return`, data).then((res) => res.data);

export const cancelTransaction = (id) => api.post(`/transactions/${id}/cancel`).then((res) => res.data);

export const confirmTransaction = (id) => api.post(`/transactions/${id}/confirm`).then((res) => res.data);

export const rejectTransaction = (id) => api.post(`/transactions/${id}/reject`).then((res) => res.data);

export const sendReminder = (id) => api.post(`/transactions/${id}/remind`).then((res) => res.data);
