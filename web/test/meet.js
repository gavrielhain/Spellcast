// A duel between the app's own code and the website in a browser, both ways round, through a
// small broker on this computer: the same MQTT, encryption and messages as over the internet.
//
//   node web/test/meet.js [FOLDER]      (needs playwright-core, gradle and the built website)
//
// Pictures go to $SHOTS when it is set. The app's half is AppMeetsWebTest.
const http = require('http'), fs = require('fs'), os = require('os'), path = require('path');
const { spawn } = require('child_process'), broker = require('./broker.js');
let playwright; try { playwright = require('playwright-core'); } catch (e) { playwright = require('playwright'); }
const root = path.resolve(__dirname, '../..');
const dir = path.resolve(process.argv[2] || root + '/web/build/dist/wasmJs/productionExecutable');
const meet = fs.mkdtempSync(path.join(os.tmpdir(), 'meet-'));
const types = { '.html': 'text/html', '.js': 'text/javascript', '.wasm': 'application/wasm', '.json': 'application/json' };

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
      await click(206, 610); await click(206, 399); await shot('lobby');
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
    // By the link of an invitation.
    await open(); await page.goto(`http://localhost:${port}/join/#${code}`);
    await page.waitForFunction(() => !document.getElementById('loading') && window.scTest, null, { timeout: 60000 }); await shot('joining');
    await fight('app-host');
    await page.waitForTimeout(4000);
    await open(); await click(206, 170, 3000); await shot('room'); await click(206, 333, 700);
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
