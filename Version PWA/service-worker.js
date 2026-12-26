// Minimal offline cache for this app's own static files — no network dependency,
// same "works fully offline" guarantee as the Android app (see CLAUDE.md's license_text).
//
// Network-first, falling back to cache: online, every load fetches the latest files and
// refreshes the cache, so a deploy reaches users on their very next load without needing a
// manual cache-busting step. Offline, the last successfully fetched (or pre-cached) copy is
// served instead, so the app keeps working with no network at all after a first visit.
//
// Bump CACHE_NAME on every deploy that changes any file under ASSETS. The browser only checks
// for a new service-worker.js (and discards old caches, see 'activate' below) when this file's
// bytes change — if CACHE_NAME stays the same, a stale pre-install cache could be served to a
// user who never goes online again before the old entry is overwritten by the fetch handler.
const CACHE_NAME = 'basic-card-score-v2';
const ASSETS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './css/styles.css',
  './js/i18n.js',
  './js/gameRules.js',
  './js/storage.js',
  './js/app.js',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-maskable-512.png',
  './icons/apple-touch-icon.png',
  './icons/favicon-32.png',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)).then(() => self.skipWaiting()),
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key))))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  event.respondWith(
    fetch(event.request)
      .then((response) => {
        const copy = response.clone();
        caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
        return response;
      })
      .catch(() => caches.match(event.request)),
  );
});
