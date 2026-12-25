// Opens the built website in a real browser and checks that the game starts, that progress moves
// between the app and the website, and that the pages of the PWA are in place.
//
//   npm install --no-save playwright-core && node web/test/check.js [FOLDER]
//
// CHROME: which browser to use (default: the installed Chrome). REGEN=1 writes web-save.json anew.
const http = require('http'), fs = require('fs'), path = require('path');
let playwright; try { playwright = require('playwright-core'); } catch (e) { playwright = require('playwright'); }
const root = path.resolve(__dirname, '../..');
const dir = path.resolve(process.argv[2] || root + '/web/build/dist/wasmJs/productionExecutable');
const types = { '.html': 'text/html', '.js': 'text/javascript', '.wasm': 'application/wasm', '.json': 'application/json', '.png': 'image/png', '.ttf': 'font/ttf', '.webmanifest': 'application/manifest+json' };
const problems = [];
const check = (ok, what) => { console.log((ok ? 'ok    ' : 'FAIL  ') + what); if (!ok) problems.push(what); };
/** What a save file holds, whatever the order. Numbers are stored as 32 bits, so they are compared as such. */
const values = (text) => { const d = JSON.parse(text).d; return JSON.stringify(Object.keys(d).sort().map((k) => [k, d[k][0], d[k][0] === 'f' ? Math.fround(d[k][1]) : d[k][1]])); };

(async () => {
  const server = http.createServer((q, r) => {
    // As on GitHub Pages: the site lives in a folder, not at the top.
    const rel = decodeURIComponent(q.url.split('?')[0]).replace(/^\/Spellcast\//, '/').replace(/\/$/, '/index.html');
    fs.readFile(path.join(dir, rel), (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': types[path.extname(rel)] || 'application/octet-stream' }); r.end(d); });
  });
  await new Promise((k) => server.listen(0, k));
  const url = `http://localhost:${server.address().port}/Spellcast/`;
  const how = process.env.CHROME ? { executablePath: process.env.CHROME } : { channel: 'chrome' };
  const browser = await playwright.chromium.launch({ ...how, args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  try {
    const page = await (await browser.newContext({ viewport: { width: 412, height: 800 } })).newPage();
    const errors = [], missing = [];
    page.on('pageerror', (e) => errors.push(String(e.stack || e)));
    page.on('response', (r) => { if (r.status() === 404 && r.url().startsWith(url)) missing.push(r.url()); });
    const started = Date.now();
    await page.goto(url);
    await page.waitForFunction(() => !document.getElementById('loading') && window.scTest, null, { timeout: 60000 });
    check(true, `the game opens (${Date.now() - started} ms)`);

    const app = fs.readFileSync(__dirname + '/android-save.json', 'utf8');
    check(await page.evaluate((t) => scTest.importSave(t), app), 'the website reads a save file of the app');
    const file = await page.evaluate(() => scTest.exportSave());
    check(values(file) === values(app), 'and nothing in it changes');
    if (process.env.REGEN) fs.writeFileSync(__dirname + '/web-save.json', file);
    check(values(file) === values(fs.readFileSync(__dirname + '/web-save.json', 'utf8')), 'the file it writes is the one the app is tested with');
    check(await page.evaluate((t) => scTest.importSave(t), fs.readFileSync(__dirname + '/older-save.json', 'utf8')) && values(await page.evaluate(() => scTest.exportSave())) === values(file), 'a file from an older version becomes the same save');
    check(!(await page.evaluate(() => scTest.importSave('{"v":1,"d":{"xp":["s","lots"]}}'))) && values(await page.evaluate(() => scTest.exportSave())) === values(file), 'a bad file changes nothing');
    await page.reload();
    await page.waitForFunction(() => window.scTest, null, { timeout: 60000 });
    check(values(await page.evaluate(() => scTest.exportSave())) === values(file), 'the progress is still there after the page is opened again');

    // The same gift code CodesTest opens in the app.
    const gift = JSON.parse(fs.readFileSync(__dirname + '/code.json', 'utf8'));
    const open = (code, key = gift.key) => page.evaluate(([k, c]) => scTest.openCode(k, c), [key, code]);
    check(await open(' ' + gift.code.replace(/(.{30})/g, '$1\n')) === '010203040506 1000 שלום', 'a signed code of the app opens here');
    const at = gift.code.length - 20, changed = gift.code.slice(0, at) + (gift.code[at] === 'A' ? 'B' : 'A') + gift.code.slice(at + 1);
    check(await open(changed) === '' && await open(gift.code, gift.key.replace(/^../, '00')) === '' && await open('SPELL1:AAAA') === '', 'and a changed one does not');

    const manifest = JSON.parse(fs.readFileSync(dir + '/manifest.webmanifest', 'utf8'));
    check(manifest.icons.length > 1 && manifest.icons.every((i) => fs.existsSync(path.join(dir, i.src))), 'the icons of the installed app exist');
    check(Number.isInteger(JSON.parse(fs.readFileSync(dir + '/version.json', 'utf8')).versionCode), 'the version file is filled in');
    await page.waitForTimeout(3000);
    check(errors.length === 0, 'no errors in the page' + errors.map((e) => '\n' + e.slice(0, 600)).join(''));
    check(missing.length === 0, 'no missing files ' + missing.join(' '));

    // A new visitor, once; then the internet is gone.
    const context = await browser.newContext({ viewport: { width: 412, height: 800 } }), visit = await context.newPage();
    await visit.goto(url + '?offline');
    const wanted = JSON.parse(fs.readFileSync(dir + '/files.json', 'utf8')).length;
    const kept = () => visit.evaluate(async () => { let n = 0; for (const k of await caches.keys()) n += (await (await caches.open(k)).keys()).length; return n; });
    for (let i = 0; i < 120 && await kept() < wanted; i++) await visit.waitForTimeout(500);
    await context.setOffline(true);
    await visit.reload();
    await visit.waitForFunction(() => !document.getElementById('loading') && window.scTest, null, { timeout: 60000 });
    check(true, `after one visit it opens without internet (${wanted} files kept)`);
  } catch (e) {
    check(false, String(e.stack || e));
  }
  await browser.close();
  server.close();
  process.exit(problems.length ? 1 : 0);
})();
