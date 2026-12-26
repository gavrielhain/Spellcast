// Two players of the website in real browsers: one opens a room, the other comes by the invite link,
// and the battle must run over a direct connection (WebRTC), then over the broker once that is cut.
//
//   node web/test/pair.js [FOLDER]      (needs playwright-core and the built website)
//
// Pictures go to $SHOTS when it is set.
const http = require('http'), fs = require('fs'), path = require('path'), broker = require('./broker.js');
let playwright; try { playwright = require('playwright-core'); } catch (e) { playwright = require('playwright'); }
const dir = path.resolve(process.argv[2] || path.resolve(__dirname, '../..') + '/web/build/dist/wasmJs/productionExecutable');
const types = { '.html': 'text/html', '.js': 'text/javascript', '.wasm': 'application/wasm', '.json': 'application/json' };
const problems = [];
const check = (ok, what) => { console.log((ok ? 'ok    ' : 'FAIL  ') + what); if (!ok) problems.push(what); };

(async () => {
  const server = http.createServer((q, r) => { const f = q.url.split('?')[0].replace(/\/$/, '/index.html'); fs.readFile(path.join(dir, f), (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': types[path.extname(f)] || 'application/octet-stream' }); r.end(d); }); });
  const seen = []; broker(server, seen);
  await new Promise((k) => server.listen(0, '127.0.0.1', k));
  const port = server.address().port, url = `http://localhost:${port}/`;
  // The two are on one computer: their own addresses are enough, hidden ones could not be looked up here.
  const browser = await playwright.chromium.launch({ ...(process.env.CHROME ? { executablePath: process.env.CHROME } : { channel: 'chrome' }), args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist', '--disable-features=WebRtcHideLocalIpsWithMdns'] });
  const player = async (name) => {
    const context = await browser.newContext({ viewport: { width: 412, height: 800 }, permissions: ['clipboard-read', 'clipboard-write'] });
    // Every broker address leads to the one above; what the direct channels do is written down.
    await context.addInitScript((p) => {
      const W = window.WebSocket; window.WebSocket = class extends W { constructor(u, proto) { super(`ws://127.0.0.1:${p}/`, proto); } };
      const R = window.RTCPeerConnection; window.net = { pcs: [], sent: 0, got: 0, blocked: false };
      window.RTCPeerConnection = class extends R {
        constructor(c) { super(c); if (net.blocked) { this.close(); throw new Error('blocked'); } net.pcs.push(this); this.all = []; }
        createDataChannel(l, o) {
          const c = super.createDataChannel(l, o), send = c.send.bind(c); this.all.push(c);
          c.send = (b) => { net.sent++; send(b); }; c.addEventListener('message', () => net.got++); return c;
        }
      };
    }, port);
    const page = await context.newPage(); page.on('pageerror', (e) => check(false, name + ': ' + String(e.stack || e).slice(0, 400)));
    const up = () => page.waitForFunction(() => !document.getElementById('loading') && window.scTest, null, { timeout: 60000 });
    await page.goto(url); await up();
    await page.evaluate((n) => scTest.importSave(`{"v":1,"d":{"save_version":["i",5],"name":["s","${n}"],"robe":["i",2],"glow":["i",1],"created":["b",true]}}`), name);
    return { name, page, up, click: async (x, y, ms = 1200) => { await page.mouse.click(x, y); await page.waitForTimeout(ms); }, shot: (n) => process.env.SHOTS ? page.screenshot({ path: path.join(process.env.SHOTS, `pair-${n}.png`) }) : null };
  };
  const triangle = async (p) => {
    const at = [[206, 330], [130, 470], [282, 470], [206, 330]];
    await p.page.mouse.move(...at[0]); await p.page.mouse.down();
    for (let i = 1; i < 4; i++) for (let k = 1; k <= 8; k++) { await p.page.mouse.move(at[i - 1][0] + (at[i][0] - at[i - 1][0]) * k / 8, at[i - 1][1] + (at[i][1] - at[i - 1][1]) * k / 8); await p.page.waitForTimeout(12); }
    await p.page.mouse.up();
  };
  const direct = (p) => p.page.evaluate(() => net.pcs.some((c) => c.connectionState === 'connected' && c.all.length === 2 && c.all.every((d) => d.readyState === 'open')));
  const until = async (what, seconds, f) => { const from = Date.now(); while (Date.now() - from < seconds * 1000) { if (await f()) { check(true, `${what} (${Date.now() - from} ms)`); return true; } await new Promise((k) => setTimeout(k, 100)); } check(false, what); return false; };
  try {
    const [a, b] = await Promise.all([player('Alma'), player('Boaz')]);
    await a.page.reload(); await a.up(); await a.page.waitForTimeout(500);
    await a.click(206, 200); await a.shot('menu');
    await a.click(206, 610); await a.shot('multi');
    await a.click(206, 399); await a.shot('lobby');
    await a.click(206, 170, 2500); await a.shot('room');
    await a.click(206, 333, 700);
    const code = await a.page.evaluate(() => navigator.clipboard.readText());
    check(/^[A-Z0-9]{7}$/.test(code), 'the host gets a room code');
    await b.page.goto(`${url}join/#${code}`); await b.up();
    check(!(await b.page.url()).includes(code), 'the invite link opens the game');
    await until('the two are directly connected', 30, async () => await direct(a) && await direct(b));
    await a.page.waitForTimeout(7000); await b.shot('battle');
    const before = seen.length, sent = await a.page.evaluate(() => net.sent);
    await triangle(a); await a.page.waitForTimeout(700); await b.shot('hit');
    await Promise.all([a.page.waitForTimeout(3000), triangle(b)]);
    check(await a.page.evaluate(() => net.sent) > sent + 5, 'the battle goes over the direct connection');
    console.log(`      the broker carried ${seen.length - before} messages meanwhile`);
    // The networks stop letting anything through directly.
    for (const p of [a, b]) await p.page.evaluate(() => { net.blocked = true; net.pcs.forEach((c) => c.close()); });
    const cut = seen.length;
    await a.page.waitForTimeout(3000); await triangle(a); await a.page.waitForTimeout(700); await b.shot('server');
    check(seen.length > cut + 10, `and over the broker when that is cut (${seen.length - cut} messages)`);
    const all = Buffer.concat(seen).toString('latin1');
    check(![code, 'Alma', 'Boaz', 'candidate'].some((w) => all.includes(w)), 'nothing is readable on the broker');
  } catch (e) { check(false, String(e.stack || e)); }
  await browser.close(); server.close();
  process.exit(problems.length ? 1 : 0);
})();
