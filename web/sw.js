/* Simple service worker for Travin Calendar web app.
 * Caches app shell; network-first for CSV data. */
const CACHE = 'travin-calendar-v49';
const SHELL = [
  './',
  './index.html',
  './styles.css',
  './theme.css',
  './app.js',
  './manifest.webmanifest',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/vk_icon.png',
  './backgrounds/bg-summer.png',
  './backgrounds/bg-autumn.png',
  './backgrounds/bg-winter.png',
  './backgrounds/bg-spring.png',
  './backgrounds-mobile/bg-summer.png',
  './backgrounds-mobile/bg-autumn.png',
  './backgrounds-mobile/bg-winter.png',
  './backgrounds-mobile/bg-spring.png',
  './cards/card-club.png',
  './cards/card-water.png',
  './cards/card-hiking.png',
  './cards/card-ski.png',
  './cards/card-attest.png',
  './cards/card-lecture.png',
  './cards/card-tursection.png',
  './cards/card-other.png',
  './cards/card-masterclass.png',
  './cards/card-seminar.png'
];

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(SHELL)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  // Network-first for spreadsheet data and external resources
  if (url.hostname.includes('google.com') || url.hostname.includes('corsproxy.io') || url.hostname.includes('allorigins')) {
    event.respondWith(fetch(event.request).catch(() => caches.match(event.request)));
    return;
  }
  // Network-first for app shell (avoids stale UI after updates)
  event.respondWith(
    fetch(event.request).then(resp => {
      const copy = resp.clone();
      caches.open(CACHE).then(cache => cache.put(event.request, copy)).catch(() => {});
      return resp;
    }).catch(() => caches.match(event.request).then(cached => cached || caches.match('./index.html')))
  );
});
