// Android-like check: the ANDROID_GAME bundle fed by a fake IslandFrame state.
// usage (from art/island): node android.mjs build/android
//   NODE_PATH=$(npm root -g) node tools/shoot_android.cjs build/android/island build/layout.csv <output dir> [hours, e.g. 12,18.6,23]
// Shoots a few stops at each hour, 412x915, SCALE=1 by default. Prints draw calls and triangles.
const { chromium } = require('playwright');
const http = require('http');
const fs = require('fs');
const path = require('path');
const [,, dir, csv, outDir, hourList] = process.argv;
const hours = (hourList || '12,18.6,23').split(',').map(Number);
// STOPS=Hid,Tutaj picks stops; ROWS=6 zooms in (default 15 visible rows).
const only = process.env.STOPS ? process.env.STOPS.split(',') : null;
const viewRows = +(process.env.ROWS || 15);
// AT=Name:x:z:yaw[;Name:x:z:yaw] adds custom stops (tile coordinates) and shoots only those.
const extra = process.env.AT ? process.env.AT.split(';').map(s => s.split(':').map((v, i) => i ? +v : v)) : null;
const stops = extra || [['Kezdopart', 7, 147, 1.27], ['Tabor', 24, 129, 2], ['Hid', 13, 90, 1.35], ['Tutaj', 94, 94, -.4],
  ['Dzsungel', 36, 22, 1.3], ['Roncs', 152, 30, .24]].filter(([name]) => !only || only.includes(name));

const size = 180, cells = new Uint8Array(size * size * 3), objects = new Uint8Array(size * size), walk = new Uint8Array(size * size);
for (const line of fs.readFileSync(csv, 'utf8').trim().split(/\r?\n/).slice(1)) {
  const [area, x, y, ground, plant, rock, object, bridge, w] = line.split(',');
  if (area !== 'island') continue;
  const i = +y * size + +x;
  cells.set([+ground, +plant, +bridge ? 2 : +rock ? 1 : 0], 3 * i);
  objects[i] = +object + 1;
  walk[i] = +w;
}
const b64 = a => Buffer.from(a).toString('base64');
function near(x, z) {
  let best;
  for (let dz = -6; dz <= 6; dz++) for (let dx = -6; dx <= 6; dx++)
    if (walk[(z + dz) * size + x + dx] && (!best || Math.hypot(dx, dz) < Math.hypot(best[0] - x, best[1] - z))) best = [x + dx, z + dz];
  return best || [x, z];
}

const types = { '.html': 'text/html', '.js': 'text/javascript', '.glb': 'model/gltf-binary' };
const server = http.createServer((req, res) => {
  const file = path.join(dir, decodeURIComponent(req.url.split('?')[0]).replace(/^\/$/, '/index.html'));
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); return res.end(); }
    res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream' });
    res.end(data);
  });
}).listen(0, async () => {
  const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: +(process.env.SCALE || 1) });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', e => errors.push(String(e)));
  page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
  await page.goto(`http://127.0.0.1:${server.address().port}/`);
  await page.waitForFunction(() => window.islandStatus === 1 || window.islandStatus === -1, null, { timeout: 180000 });
  let first = true;
  for (const hour of hours) {
    for (const [name, sx, sz, yaw] of stops) {
      const [x, z] = near(sx, sz);
      const state = { x, z, hour, weather: 0, face: yaw - .35, stride: 0, moving: false, afloat: false, selected: -1,
        yaw: yaw - Math.PI, tilt: 1, viewRows, wear: name === 'Tabor' ? [0, 0, 107, 103] : [-1, -1, -1, -1] };
      if (first) Object.assign(state, { area: 'island', passage: -1, terrain: b64(cells), objects: b64(objects) });
      first = false;
      await page.evaluate(s => window.drawIsland(s), state);
      for (let k = 0; k < 8; k++) { await page.waitForTimeout(120); await page.evaluate(s => window.drawIsland(s), { ...state, terrain: undefined, objects: undefined }); }
      const zoom = viewRows === 15 ? '' : `-r${viewRows}`;
      await page.screenshot({ path: `${outDir}/a${String(hour).replace('.', '_')}-${name}${zoom}.png`, timeout: 180000 });
      console.log(JSON.stringify({ hour, name, ...(await page.evaluate(() => window.islandInfo?.())) }));
    }
  }
  console.log(JSON.stringify(errors.slice(0, 5)));
  await browser.close();
  server.close();
});
