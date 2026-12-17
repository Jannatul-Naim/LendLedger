// Calls to /api/groups (Update 3): expense groups, members, expenses, payments, settle-up
import api from './axios';

export const getGroups = () => api.get('/groups').then((res) => res.data);

/** data = { name, description, memberIds: [userId, ...] } */
export const createGroup = (data) => api.post('/groups', data).then((res) => res.data);

export const getGroup = (id) => api.get(`/groups/${id}`).then((res) => res.data);

export const updateGroup = (id, data) => api.put(`/groups/${id}`, data).then((res) => res.data);

export const deleteGroup = (id) => api.delete(`/groups/${id}`);

/** Linked contacts who are not members yet (for "Add member"). */
export const getCandidates = (id) => api.get(`/groups/${id}/candidates`).then((res) => res.data);

export const addMember = (id, userId) => api.post(`/groups/${id}/members`, { userId }).then((res) => res.data);

/** The owner removes someone, or a member removes himself (= leave). */
export const removeMember = (id, userId) => api.delete(`/groups/${id}/members/${userId}`);

export const getExpenses = (id) => api.get(`/groups/${id}/expenses`).then((res) => res.data);

/** data = { description, amount, paidByUserId, expenseDate, splitType, shares: [{ userId, value }], note } */
export const addExpense = (id, data) => api.post(`/groups/${id}/expenses`, data).then((res) => res.data);

export const deleteExpense = (id, expenseId) => api.delete(`/groups/${id}/expenses/${expenseId}`);

export const getSettlements = (id) => api.get(`/groups/${id}/settlements`).then((res) => res.data);

/** data = { fromUserId, toUserId, amount, settledDate, note } */
export const addSettlement = (id, data) => api.post(`/groups/${id}/settlements`, data).then((res) => res.data);

export const deleteSettlement = (id, settlementId) => api.delete(`/groups/${id}/settlements/${settlementId}`);

/** Suggested payments, calculated by the Python service (503 if it is not running). */
export const getSettleUp = (id) => api.get(`/groups/${id}/settle-up`).then((res) => res.data);
