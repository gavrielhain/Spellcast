// A duel between the app's own code and the website in a browser, both ways round, through a
// small broker on this computer: the same MQTT, encryption and messages as over the internet.
//
//   node web/test/meet.js [FOLDER]      (needs playwright-core, gradle and the built website)
//
// Pictures go to $SHOTS when it is set. The app's half is AppMeetsWebTest.
const http = require('http'), fs = require('fs'), os = require('os'), path = require('path'), crypto = require('crypto');
const { spawn } = require('child_process');
let playwright; try { playwright = require('playwright-core'); } catch (e) { playwright = require('playwright'); }
const root = path.resolve(__dirname, '../..');
const dir = path.resolve(process.argv[2] || root + '/web/build/dist/wasmJs/productionExecutable');
const meet = fs.mkdtempSync(path.join(os.tmpdir(), 'meet-'));
const types = { '.html': 'text/html', '.js': 'text/javascript', '.wasm': 'application/wasm', '.json': 'application/json' };

/** MQTT over WebSocket, as little as the game needs. */
function broker(server, seen) {
  const lines = new Map();
  server.on('upgrade', (q, s) => {
    const accept = crypto.createHash('sha1').update(q.headers['sec-websocket-key'] + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11').digest('base64');
    s.write(`HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ${accept}\r\nSec-WebSocket-Protocol: mqtt\r\n\r\n`);
    const send = (b) => { const n = b.length; if (!s.destroyed) s.write(Buffer.concat([Buffer.from(n < 126 ? [0x82, n] : [0x82, 126, n >> 8, n & 255]), b])); };
    let raw = Buffer.alloc(0), mqtt = Buffer.alloc(0);
    s.on('error', () => {}); s.on('close', () => lines.delete(send));
    s.on('data', (d) => {
      raw = Buffer.concat([raw, d]);
      while (raw.length >= 6) {
        let n = raw[1] & 127, at = 2; if (n === 126) { n = raw.readUInt16BE(2); at = 4; }
        if (raw.length < at + 4 + n) break;
        const mask = raw.subarray(at, at + 4), body = Buffer.from(raw.subarray(at + 4, at + 4 + n)).map((b, i) => b ^ mask[i & 3]), kind = raw[0] & 15;
        raw = raw.subarray(at + 4 + n);
        if (kind === 8) { s.end(); return; }
        mqtt = Buffer.concat([mqtt, body]);
      }
      for (;;) {
        let len = 0, i = 1, whole = false;
        while (i < mqtt.length) { const b = mqtt[i]; len |= (b & 127) << (7 * (i - 1)); i++; if (!(b & 128)) { whole = true; break; } }
        if (!whole || mqtt.length < i + len) return;
        const packet = mqtt.subarray(0, i + len), b = mqtt.subarray(i, i + len), type = mqtt[0] >> 4; mqtt = mqtt.subarray(i + len);
        const text = (o) => b.subarray(o + 2, o + 2 + b.readUInt16BE(o)).toString();
        if (type === 1) send(Buffer.from([0x20, 2, 0, 0]));
        else if (type === 8) { lines.set(send, text(2)); send(Buffer.from([0x90, 3, b[0], b[1], 0])); }
        else if (type === 12) send(Buffer.from([0xD0, 0]));
        else if (type === 3) { seen.push(Buffer.from(packet)); for (const [to, topic] of lines) if (topic === text(0)) to(packet); }
      }
    });
  });
}

(async () => {
  const server = http.createServer((q, r) => fs.readFile(path.join(dir, q.url.split('?')[0].replace(/\/$/, '/index.html')), (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': types[path.extname(q.url)] || 'text/html' }); r.end(d); }));
  const seen = []; broker(server, seen);
  await new Promise((k) => server.listen(0, '127.0.0.1', k));
  const port = server.address().port;
  const app = spawn('gradle', [':shared:testDebugUnitTest', '--tests', '*AppMeetsWebTest', `-Dmeet.port=${port}`, `-Dmeet.dir=${meet}`, '-q'], { cwd: root, stdio: ['ignore', 'inherit', 'inherit'] });
  const ended = new Promise((k) => app.on('exit', k)); let over = false; ended.then(() => { over = true; });
  const file = async (name) => { const f = path.join(meet, name); while (!fs.existsSync(f) || !fs.statSync(f).size) { if (over) throw new Error('the app stopped before ' + name); await new Promise((k) => setTimeout(k, 200)); } return fs.readFileSync(f, 'utf8'); };
  const browser = await playwright.chromium.launch({ ...(process.env.CHROME ? { executablePath: process.env.CHROME } : { channel: 'chrome' }), args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  let ok = false;
  try {
    const context = await browser.newContext({ viewport: { width: 412, height: 800 }, permissions: ['clipboard-read', 'clipboard-write'] });
    // Every broker address leads to the one above.
    await context.addInitScript((p) => { const W = window.WebSocket; window.WebSocket = class extends W { constructor(u, proto) { super(`ws://127.0.0.1:${p}/`, proto); } }; }, port);
    const page = await context.newPage();
    const click = async (x, y, ms = 1500) => { await page.mouse.click(x, y); await page.waitForTimeout(ms); };
    const shot = (n) => process.env.SHOTS ? page.screenshot({ path: path.join(process.env.SHOTS, `meet-${n}.png`) }) : null;
    const open = async () => {
      const up = () => page.waitForFunction(() => !document.getElementById('loading') && window.scTest, null, { timeout: 60000 });
      await page.goto(`http://localhost:${port}/`); await up();
      await page.evaluate((t) => scTest.importSave(t), '{"v":1,"d":{"save_version":["i",5],"name":["s","Webby"],"robe":["i",2],"glow":["i",1],"created":["b",true]}}');
      await page.reload(); await up();
      await page.waitForTimeout(500); await click(206, 200); // past the opening
      await click(206, 610); await click(206, 335); await shot('lobby');
    };
    const triangle = async () => {
      const at = [[206, 330], [130, 470], [282, 470], [206, 330]];
      await page.mouse.move(...at[0]); await page.mouse.down();
      for (let i = 1; i < 4; i++) for (let k = 1; k <= 8; k++) { await page.mouse.move(at[i - 1][0] + (at[i][0] - at[i - 1][0]) * k / 8, at[i - 1][1] + (at[i][1] - at[i - 1][1]) * k / 8); await page.waitForTimeout(12); }
      await page.mouse.up(); await page.waitForTimeout(1500);
    };
    const fight = async (name) => {
      for (let i = 0; i < 20 && !fs.existsSync(path.join(meet, name + '-ok')); i++) { await triangle(); if (i < 6) await shot(name + i); }
      console.log('ok    ' + name + ': ' + await file(name + '-ok')); await shot(name);
    };
    const code = await file('app-code');
    await open(); await page.mouse.move(200, 600); await page.mouse.wheel(0, 2000); await page.waitForTimeout(800);
    await click(206, 327, 500); await page.keyboard.type(code, { delay: 40 }); await shot('typed'); await click(206, 417, 1000); await shot('joining');
    await fight('app-host');
    await page.waitForTimeout(4000);
    await open(); await click(206, 625, 3000); await shot('room'); await click(206, 275, 700);
    const mine = await page.evaluate(() => navigator.clipboard.readText());
    if (!/^[A-Z0-9]{7}$/.test(mine)) throw new Error('no code was copied');
    fs.writeFileSync(path.join(meet, 'web-code'), mine);
    await fight('app-guest');
    const all = Buffer.concat(seen).toString('latin1');
    if ([code, mine, 'Webby', 'app-host', 'app-guest'].some((w) => all.includes(w))) throw new Error('something is readable on the broker');
    console.log(`ok    nothing readable in ${seen.length} messages`);
    ok = await ended === 0;
    console.log(ok ? 'ok    the app and the website play together' : 'FAIL  the app\'s side');
  } catch (e) { console.log('FAIL  ' + (e.stack || e)); app.kill(); }
  await browser.close(); server.close(); fs.rmSync(meet, { recursive: true });
  process.exit(ok ? 0 : 1);
})();
