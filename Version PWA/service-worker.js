// Minimal offline cache for this app's own static files — no network dependency,
// same "works fully offline" guarantee as the Android app (see CLAUDE.md's license_text).
//
// Network-first, falling back to cache: online, every load fetches the latest files and
// refreshes the cache, so a deploy reaches users on their very next load without needing a
// manual cache-busting step. Offline, the last successfully fetched (or pre-cached) copy is
// served instead, so the app keeps working with no network at all after a first visit.
//
// __COMMIT__ is substituted by .github/workflows/pages.yml with the short commit SHA of the
// deploy, so CACHE_NAME changes on every deploy even when no file under ASSETS changed — the
// browser then always detects new service-worker.js bytes and runs 'activate' below, which
// deletes every cache that isn't the new CACHE_NAME. Left as-is, this placeholder is still a
// valid (just unversioned) cache name for local testing straight from the checkout.
const CACHE_NAME = 'bcs-1.0.0-__COMMIT__';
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
