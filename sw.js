// Service worker: cache-first app shell so the dashboard opens with no network.
// Bump CACHE_NAME whenever index.html changes so clients pick up the new file.
const CACHE_NAME = 'threads-bank-shell-v11';
const ASSETS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './seed.json',
  './fonts/inter-400.woff2',
  './fonts/inter-500.woff2',
  './fonts/inter-600.woff2',
  './fonts/inter-700.woff2',
  './icons/icon-192.png',
  './icons/icon-512.png'
];

// A new version stays in 'waiting' so the page can prompt the user to reload
// (see the update toast in index.html) instead of silently serving the old
// shell. It activates as soon as the page posts SKIP_WAITING.
self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(ASSETS))
  );
});

self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  event.respondWith(
    caches.match(event.request).then((cached) => {
      const network = fetch(event.request)
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
          }
          return res;
        })
        .catch(() => cached);
      return cached || network;
    })
  );
});
