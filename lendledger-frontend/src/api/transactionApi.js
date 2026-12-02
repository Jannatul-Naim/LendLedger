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
