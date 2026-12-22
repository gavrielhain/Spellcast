// Keeps the game's files for quick starts and playing without the internet. Every build has its
// own store; the page itself is always asked for from the network first, so updates arrive.
const STORE = 'spellcast-@BUILD@';
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', (e) => e.waitUntil((async () => {
  for (const k of await caches.keys()) if (k !== STORE) await caches.delete(k);
  await self.clients.claim();
})()));
self.addEventListener('fetch', (e) => {
  const u = new URL(e.request.url);
  if (e.request.method !== 'GET' || u.origin !== location.origin || u.pathname.endsWith('version.json')) return;
  // Compiled files carry their own hash in the name: once kept they never change.
  const fixed = /\.(wasm|ttf|png)$/.test(u.pathname);
  e.respondWith((async () => {
    const c = await caches.open(STORE);
    if (fixed) { const hit = await c.match(e.request); if (hit) return hit; }
    try {
      const r = await fetch(e.request);
      if (r.ok) c.put(e.request, r.clone());
      return r;
    } catch (err) {
      const hit = await c.match(e.request, { ignoreSearch: true });
      if (hit) return hit;
      throw err;
    }
  })());
});
// files.json is written by the build: everything the game may ask for.
self.addEventListener('message', (e) => {
  if (e.data === 'keep') e.waitUntil((async () => {
    const c = await caches.open(STORE);
    for (const f of await (await fetch('files.json')).json()) {
      try { if (!await c.match(f)) await c.add(f); } catch (err) { /* asked for again next time */ }
    }
  })());
});
