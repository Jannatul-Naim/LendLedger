// Browser push notifications (Notification API + Service Worker + Push API).
//
// How it works:
// 1. the user allows notifications (Notification.requestPermission)
// 2. we register the service worker /sw.js (public/sw.js)
// 3. the browser creates a "subscription" at its push service (Google, Mozilla, Apple ...)
//    signed with our server's VAPID public key
// 4. we send that subscription to the backend, which uses it to push messages later
// 5. sw.js shows the message even when no LendLedger tab is open
import { deletePushSubscription, getPushConfig, savePushSubscription } from '../api/pushApi';

export function isPushSupported() {
  return 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window;
}

/** The VAPID key arrives as base64url text, but the browser wants raw bytes. */
function urlBase64ToUint8Array(base64String) {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
  const raw = window.atob(base64);
  return Uint8Array.from([...raw].map((char) => char.charCodeAt(0)));
}

async function getRegistration() {
  await navigator.serviceWorker.register('/sw.js');
  return navigator.serviceWorker.ready;
}

/** 'unsupported' | 'denied' | 'enabled' | 'disabled' */
export async function getPushStatus() {
  if (!isPushSupported()) return 'unsupported';
  if (Notification.permission === 'denied') return 'denied';
  const registration = await navigator.serviceWorker.getRegistration('/');
  const subscription = await registration?.pushManager.getSubscription();
  return subscription && Notification.permission === 'granted' ? 'enabled' : 'disabled';
}

/** Ask for permission, subscribe this browser and tell the backend. */
export async function enablePush() {
  if (!isPushSupported()) throw new Error('This browser does not support push notifications.');

  const permission = await Notification.requestPermission();
  if (permission !== 'granted') {
    throw new Error('Notifications are blocked. Allow them in the browser settings (lock icon in the address bar).');
  }

  const { enabled, publicKey } = await getPushConfig();
  if (!enabled) throw new Error('Push notifications are turned off on the server.');

  const registration = await getRegistration();
  let subscription = await registration.pushManager.getSubscription();
  if (!subscription) {
    subscription = await registration.pushManager.subscribe({
      userVisibleOnly: true, // every push must show a notification
      applicationServerKey: urlBase64ToUint8Array(publicKey),
    });
  }
  await savePushSubscription(subscription.toJSON());
}

/** Stop push for this browser (on the server AND in the browser). */
export async function disablePush() {
  if (!isPushSupported()) return;
  const registration = await navigator.serviceWorker.getRegistration('/');
  const subscription = await registration?.pushManager.getSubscription();
  if (subscription) {
    await deletePushSubscription(subscription.endpoint).catch(() => {});
    await subscription.unsubscribe();
  }
}

/**
 * After login: if this browser is already subscribed, send the subscription again,
 * so the backend links it to the user who is logged in now.
 */
export async function syncPushSubscription() {
  if (!isPushSupported() || Notification.permission !== 'granted') return;
  const registration = await navigator.serviceWorker.getRegistration('/');
  const subscription = await registration?.pushManager.getSubscription();
  if (subscription) {
    await savePushSubscription(subscription.toJSON());
  }
}

/** Before logout: stop pushing this user's notifications to this browser (keeps the permission). */
export async function detachPushSubscription() {
  if (!isPushSupported()) return;
  const registration = await navigator.serviceWorker.getRegistration('/');
  const subscription = await registration?.pushManager.getSubscription();
  if (subscription) {
    await deletePushSubscription(subscription.endpoint);
  }
}
