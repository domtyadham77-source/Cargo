/* Cargo PWA Service Worker — Versioned Caching, Low-Data Tile Cache & Offline Fallback */
const CACHE_VERSION = "cargo-pwa-v1.6.0";
const STATIC_CACHE = `${CACHE_VERSION}-static`;
const TILE_CACHE = "cargo-pwa-tiles-v1";
const MAX_TILE_CACHE_ENTRIES = 220;
const OFFLINE_URL = "/offline.html";

const PRECACHE_ASSETS = [
  OFFLINE_URL,
  "/manifest.webmanifest",
  "/icons/icon-192.webp",
  "/icons/icon-512.webp",
  "/icons/icon-192.png",
  "/icons/apple-touch-icon.png",
];

// Never cache authenticated API, Firestore, Auth, or live routing/geocoding responses.
const BYPASS_HOSTS = [
  "firestore.googleapis.com",
  "identitytoolkit.googleapis.com",
  "securetoken.googleapis.com",
  "firebaseinstallations.googleapis.com",
  "fcm.googleapis.com",
  "valhalla1.openstreetmap.de",
  "router.project-osrm.org",
  "routing.openstreetmap.de",
  "photon.komoot.io",
  "nominatim.openstreetmap.org",
];

const TILE_HOSTS = ["tiles.openfreemap.org"];

async function trimCache(cacheName, maxEntries) {
  try {
    const cache = await caches.open(cacheName);
    const keys = await cache.keys();
    if (keys.length <= maxEntries) return;
    const excess = keys.length - maxEntries;
    await Promise.all(keys.slice(0, excess).map((k) => cache.delete(k)));
  } catch {
    // Ignore storage quota cleanup errors
  }
}

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches
      .open(STATIC_CACHE)
      .then((cache) => cache.addAll(PRECACHE_ASSETS))
      .catch(() => Promise.resolve())
  );
  // Intentionally wait for explicit SKIP_WAITING from the UI so users control update reload.
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter(
              (key) =>
                key.startsWith("cargo-pwa-") &&
                key !== STATIC_CACHE &&
                key !== TILE_CACHE
            )
            .map((key) => caches.delete(key))
        )
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener("message", (event) => {
  if (!event.data || typeof event.data !== "object") return;
  if (event.data.type === "SKIP_WAITING") {
    self.skipWaiting();
  }
  if (event.data.type === "GET_VERSION" && event.ports && event.ports[0]) {
    event.ports[0].postMessage({ version: CACHE_VERSION });
  }
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;

  let url;
  try {
    url = new URL(req.url);
  } catch {
    return;
  }

  if (url.protocol !== "https:" && url.protocol !== "http:") return;
  if (BYPASS_HOSTS.some((h) => url.hostname === h || url.hostname.endsWith(`.${h}`))) {
    return;
  }

  // Bounded cache-first for OpenFreeMap vector tiles, sprites & glyphs (major mobile data savings).
  if (TILE_HOSTS.some((h) => url.hostname === h || url.hostname.endsWith(`.${h}`))) {
    event.respondWith(
      caches.open(TILE_CACHE).then(async (cache) => {
        const cached = await cache.match(req);
        if (cached) return cached;
        const res = await fetch(req);
        if (res && (res.status === 200 || res.type === "opaque")) {
          cache.put(req, res.clone());
          trimCache(TILE_CACHE, MAX_TILE_CACHE_ENTRIES);
        }
        return res;
      })
    );
    return;
  }

  // Navigation requests: network-first so updated HTML/assets are never mixed with stale versions.
  if (req.mode === "navigate") {
    event.respondWith(
      fetch(req)
        .then((res) => res)
        .catch(async () => {
          const cached = await caches.match(OFFLINE_URL);
          return cached || new Response("Offline", { status: 503, headers: { "Content-Type": "text/plain; charset=utf-8" } });
        })
    );
    return;
  }

  // Same-origin static assets: pure cache-first (CACHE_VERSION handles updates cleanly with zero wasted data).
  if (url.origin === self.location.origin) {
    if (
      url.pathname.startsWith("/assets/") ||
      url.pathname.startsWith("/icons/") ||
      url.pathname === "/manifest.webmanifest" ||
      url.pathname === OFFLINE_URL
    ) {
      event.respondWith(
        caches.match(req).then((cached) => {
          if (cached) return cached;
          return fetch(req).then((res) => {
            if (res && res.status === 200 && res.type === "basic") {
              const copy = res.clone();
              caches.open(STATIC_CACHE).then((cache) => cache.put(req, copy));
            }
            return res;
          });
        })
      );
    }
  }
});

// Notification click handler so tapped Web Push alerts focus or open Cargo cleanly.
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
