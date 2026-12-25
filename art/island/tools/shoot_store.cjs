// The 3D ground of the Play Store pictures: a real game state in the 3D view.
// native/scripts/store_pictures.py lays the game's own controls and the caption over it, in both languages.
//   CRUSOE_STORE_SHOTS=1 ./gradlew testDebugUnitTest --tests '*StoreShotsTest'   (in native/, writes native/artifacts/store)
//   node android.mjs build/android
//   NODE_PATH=$(npm root -g) node tools/shoot_store.cjs build/android/island ../../native/artifacts/store/hu ../../native/artifacts/store/3d [quality] [name parts, with commas]
// Landscape 1920x1080, portrait 1080x1920, no alpha.
// With a last argument the ground of the feature graphic: 3000x1000, he faces us, saved under that name.
const { chromium } = require('playwright');
const http = require('http'), fs = require('fs'), path = require('path');
const [,, dir, states, outDir, quality = 'ultra', only = '', title = ''] = process.argv;
const types = { '.html': 'text/html', '.js': 'text/javascript', '.glb': 'model/gltf-binary', '.png': 'image/png' };
const server = http.createServer((req, res) => {
  const name = decodeURIComponent(req.url.split('?')[0]);
  fs.readFile(name.startsWith('/states/') ? path.join(states, name.slice(8)) : path.join(dir, name), (err, data) => {
    if (err) { res.writeHead(404); return res.end(); }
    res.writeHead(200, { 'Content-Type': types[path.extname(name)] || 'application/octet-stream' });
    res.end(data);
  });
}).listen(0, async () => {
  fs.mkdirSync(outDir, { recursive: true });
  const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  for (const file of fs.readdirSync(states).filter(f => f.endsWith('.json') && only.split(',').some(part => f.includes(part))).sort()) {
    const name = title || file.slice(0, -5), state = JSON.parse(fs.readFileSync(path.join(states, file), 'utf8'));
    if (title) Object.assign(state, { yaw: .05, face: .45, lift: .12, zoom: .5 });
    const hud = fs.readFileSync(path.join(states, file.slice(0, -5) + '-hud.png')), wide = hud.readUInt32BE(16) > hud.readUInt32BE(20);
    const page = await browser.newPage({ viewport: title ? { width: 1500, height: 500 } : wide ? { width: 960, height: 540 } : { width: 540, height: 960 }, deviceScaleFactor: 2 });
    const errors = [];
    page.on('pageerror', e => errors.push(String(e)));
    await page.addInitScript(() => { let now = 1000; performance.now = () => now; window.tick = ms => { now += ms; }; });
    await page.goto(`http://127.0.0.1:${server.address().port}/index.html?quality=${quality}`);
    await page.waitForFunction(() => window.islandStatus, null, { timeout: 60000 });
    await page.evaluate(s => { window.tick(50); window.drawIsland(s); }, state);
    const { terrain, objects, ...next } = state;
    for (let k = 0; k < 10; k++) await page.evaluate(s => { window.tick(50); window.drawIsland(s); }, next);
    await page.screenshot({ path: path.join(outDir, name + '.png'), timeout: 60000 });
    console.log(name, title ? '3000x1000' : wide ? '1920x1080' : '1080x1920', errors.slice(0, 3).join(' '));
    await page.close();
  }
  await browser.close();
  server.close();
});
