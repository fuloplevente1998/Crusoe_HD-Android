// Walks across the map in the ANDROID_GAME bundle and prints the recorder's report (perf.js).
// The drawing itself is skipped: this finds stutters made by our own code, not the graphics chip.
// usage (from art/island): node android.mjs build/android
//   NODE_PATH=$(npm root -g) node tools/walk.cjs build/android/island build/layout.csv
// QUALITY=low|medium|ultra, PATH_TILES=7:147;60:120;94:94 sets the way, SLOWDOWN=4 imitates a slower phone.
const { chromium } = require('playwright');
const http = require('http'), fs = require('fs'), path = require('path');
const [,, dir, csv] = process.argv;
const way = (process.env.PATH_TILES || '7:147;30:125;60:112;94:94').split(';').map(s => s.split(':').map(Number));
const size = 180, cells = new Uint8Array(size * size * 3), objects = new Uint8Array(size * size);
for (const line of fs.readFileSync(csv, 'utf8').trim().split(/\r?\n/).slice(1)) {
  const [area, x, y, ground, plant, rock, object, bridge] = line.split(',');
  if (area !== 'island') continue;
  const i = +y * size + +x;
  cells.set([+ground, +plant, +bridge ? 2 : +rock ? 1 : 0], 3 * i);
  objects[i] = +object + 1;
}
const b64 = a => Buffer.from(a).toString('base64');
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
  const page = await (await browser.newContext({ viewport: { width: 412, height: 915 } })).newPage();
  page.on('pageerror', e => console.log(String(e)));
  await page.addInitScript(() => {
    for (const name of ['drawElements', 'drawArrays', 'drawElementsInstanced', 'drawArraysInstanced', 'drawRangeElements'])
      WebGL2RenderingContext.prototype[name] = () => {};
  });
  await page.goto(`http://127.0.0.1:${server.address().port}/?quality=${process.env.QUALITY || 'medium'}`);
  await page.waitForFunction(() => window.islandStatus, null, { timeout: 180000 });
  const slow = +(process.env.SLOWDOWN || 1);
  if (slow > 1) await (await page.context().newCDPSession(page)).send('Emulation.setCPUThrottlingRate', { rate: slow });
  console.log(await page.evaluate(async ({ way, first, idle }) => {
    const base = { hour: 12, weather: 0, stride: 0, moving: true, afloat: false, raftArt: 0, selected: -1, tilt: 1, viewRows: 15, lift: .3, zoom: 1, head: true, wear: [-1, -1, -1, -1] };
    let [x, z] = way[0], step = 0;
    const draw = more => window.drawIsland({ ...base, x, z, face: 2.4, yaw: 2.4 - Math.PI, stride: step++ * .05 % 1, ...more });
    const next = () => new Promise(requestAnimationFrame);
    while (draw(first) === 'wait') await new Promise(done => setTimeout(done, 40));
    // IDLE=ms is the time on the title screen before the walk.
    await new Promise(done => setTimeout(done, idle));
    for (let i = 0; i < 30; i++) { await next(); draw({ moving: false }); }
    window.startPerf();
    let last = performance.now();
    for (const [tx, tz] of way.slice(1)) {
      while (Math.hypot(tx - x, tz - z) > .2) {
        const now = await next(), far = Math.hypot(tx - x, tz - z), go = Math.min(far, Math.min(.05, (now - last) / 1000) * 3.4);
        last = now;
        x += (tx - x) / far * go; z += (tz - z) / far * go;
        const yaw = Math.atan2(tx - x, tz - z) + .5 * Math.sin(now / 1700);
        draw({ face: yaw, yaw: yaw - Math.PI });
      }
    }
    return window.stopPerf();
  }, { way, idle: +(process.env.IDLE || 0), first: { area: 'island', passage: -1, terrain: b64(cells), objects: b64(objects) } }));
  await browser.close();
  server.close();
});
