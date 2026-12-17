// Excel downloads (Update 3). The file comes as a "blob" (raw bytes) and is saved by the browser.
import api from './axios';
import { readBlobError, saveBlob } from '../utils/download';

/** filters = the same filters as the records list (type, direction, status, contactId, from, to, q) */
export const downloadTransactionsReport = async (filters, includeShared = true) => {
  const params = Object.fromEntries(
    Object.entries({ ...filters, includeShared }).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );
  try {
    const res = await api.get('/reports/transactions.xlsx', { params, responseType: 'blob' });
    saveBlob(res, 'lendledger-records.xlsx');
  } catch (err) {
    throw await readBlobError(err);
  }
};

export const downloadGroupReport = async (groupId) => {
  try {
    const res = await api.get(`/reports/groups/${groupId}.xlsx`, { responseType: 'blob' });
    saveBlob(res, `group-${groupId}.xlsx`);
  } catch (err) {
    throw await readBlobError(err);
  }
};
