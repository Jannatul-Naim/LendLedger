// LendLedger service worker - shows browser (push) notifications.
// The backend (Java web-push library) sends an encrypted JSON message:
//   { "title": "...", "body": "...", "url": "/transactions/5", "tag": "notification-12" }

self.addEventListener('install', () => self.skipWaiting());

// Take control of open tabs right away (needed for the click handler below).
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()));

self.addEventListener('push', (event) => {
  let data = {};
  try {
    data = event.data ? event.data.json() : {};
  } catch {
    data = { body: event.data ? event.data.text() : '' };
  }

  event.waitUntil(
    (async () => {
      // If LendLedger is open and in front, the page already shows a toast - no double alert.
      const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
      if (windows.some((w) => w.focused && w.visibilityState === 'visible')) return;

      await self.registration.showNotification(data.title || 'LendLedger', {
        body: data.body || '',
        tag: data.tag, // same tag = replace the older notification
        data: { url: data.url || '/' },
      });
    })()
  );
});

// Clicking the notification opens (or focuses) LendLedger on the right page.
self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const url = event.notification.data?.url || '/';

  event.waitUntil(
    (async () => {
      const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
      const existing = windows[0];
      if (existing) {
        await existing.focus();
        // the React app listens for this message and navigates without a reload
        existing.postMessage({ type: 'navigate', url });
      } else {
        await self.clients.openWindow(url);
      }
    })()
  );
});
