// Calls to /api/push (browser push notifications)
import api from './axios';

/** { enabled, publicKey } - the VAPID public key the browser needs */
export const getPushConfig = () => api.get('/push/public-key').then((res) => res.data);

/** subscription = PushSubscription.toJSON() -> { endpoint, keys: { p256dh, auth } } */
export const savePushSubscription = (subscription) => api.post('/push/subscribe', subscription);

export const deletePushSubscription = (endpoint) => api.post('/push/unsubscribe', { endpoint });
