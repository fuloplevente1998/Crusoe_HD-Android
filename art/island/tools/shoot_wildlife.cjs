// Photographs wildlife-preview.html: every animal in three groups, Android bundle.
// usage (from art/island, after `node android.mjs build/android`):
//   NODE_PATH=$(npm root -g) node tools/shoot_wildlife.cjs <output dir> [rows=7] [hour=10.17]
// SCALE=2 for double resolution (the fixture's camera does not zoom). Writes w<group>.png and prints draw calls and triangles.
const { chromium } = require('playwright');
const http = require('http');
const fs = require('fs');
const path = require('path');
const [,, outDir, rows = '7', hour = '10.17'] = process.argv;
const island = path.join(__dirname, '..');
const root = path.join(island, 'build/android');
// CLIP=x,y,w,h crops to the animals (CSS pixels), e.g. CLIP=0,380,412,190 with SCALE=4.
const clip = process.env.CLIP ? (([x, y, width, height]) => ({ x, y, width, height }))(process.env.CLIP.split(',').map(Number)) : undefined;
const types = { '.html': 'text/html', '.js': 'text/javascript', '.glb': 'model/gltf-binary' };
const server = http.createServer((req, res) => {
  const url = decodeURIComponent(req.url.split('?')[0]);
  const file = url === '/' ? path.join(island, 'wildlife-preview.html') : path.join(root, url);
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); return res.end(); }
    res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream' });
    res.end(data);
  });
}).listen(0, async () => {
  fs.mkdirSync(outDir, { recursive: true });
  const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: +(process.env.SCALE || 1) });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', e => errors.push(String(e)));
  page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
  await page.goto(`http://127.0.0.1:${server.address().port}/?rows=${rows}&hour=${hour}`);
  const frame = page.frames().find(f => f !== page.mainFrame());
  await frame.waitForFunction(() => window.islandStatus === 1, null, { timeout: 180000 });
  // Swiftshader frames are slow, so hold each group still for a few frames before the shot.
  for (let group = 0; group < 3; group++) {
    await page.evaluate(g => { window.pin = g; window.pinnedFrames = -1e9; }, group);
    await page.waitForFunction(() => window.pinnedFrames > 8, null, { timeout: 180000 });
    await page.screenshot({ path: `${outDir}/w${group}-h${hour}.png`, timeout: 180000, clip });
    console.log(JSON.stringify({ group, ...(await frame.evaluate(() => window.islandInfo?.())) }));
  }
  console.log(JSON.stringify(errors.slice(0, 5)));
  await browser.close();
  server.close();
});
