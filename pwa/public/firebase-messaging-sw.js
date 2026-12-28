/*
 * Cargo Web Push background handler.
 * Note: This file does NOT contain hardcoded API keys. When the user opts in to Web Push
 * and VITE_FIREBASE_VAPID_KEY is configured, the main app handles foreground alerts directly
 * and browsers display standard FCM Web Push notification payloads sent by Cloud Functions.
 */
self.addEventListener("push", (event) => {
  if (!event.data) return;
  let payload = {};
  try {
    payload = event.data.json();
  } catch {
    payload = { notification: { title: "Cargo", body: event.data.text() } };
  }
  const title = (payload.notification && payload.notification.title) || (payload.data && payload.data.title) || "Cargo";
  const body = (payload.notification && payload.notification.body) || (payload.data && payload.data.body) || "";
  event.waitUntil(
    self.registration.showNotification(String(title).slice(0, 100), {
      body: String(body).slice(0, 300),
      icon: "/icons/icon-192.png",
      badge: "/icons/icon-192.png",
      dir: "rtl",
      lang: "ar",
      data: payload.data || {},
    })
  );
});

self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  event.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then((clients) => {
      for (const client of clients) {
        if ("focus" in client) return client.focus();
      }
      if (self.clients.openWindow) return self.clients.openWindow("/");
      return undefined;
    })
  );
});
