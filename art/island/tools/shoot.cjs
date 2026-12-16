// usage: NODE_PATH=$(npm root -g) node shoot.cjs <abs path to build/Crusoe.html> <output dir> [stop names, comma separated]
// 8 stops + overhead, 412x915. SCALE=2 for double resolution (default 1).
// Prints draw calls and triangles per stop as JSON lines.
const { chromium } = require('playwright');
const [,, html, outDir, only] = process.argv;
const all = ['Kezdőpart','Tábor','Nyugati híd','Törött tutaj','Dzsungel','Jaguár','Kalózhajóroncs','Uszadék-öböl'];
// HOUR=h[,WEATHER=w] opens the preview at that time. CLIP=x,y,w,h crops the stop shots (CSS pixels), e.g. a close-up of Robinson.
const clip = process.env.CLIP ? (([x, y, width, height]) => ({ x, y, width, height }))(process.env.CLIP.split(',').map(Number)) : undefined;
const stops = only ? only.split(',') : all;
(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'] });
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: +(process.env.SCALE || 1) });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', e => errors.push(String(e)));
  page.on('console', m => { if (m.type()==='error') errors.push(m.text()); });
  // HOUR=18.6 (and WEATHER=1) preview another time of day.
  const query = process.env.HOUR ? `?hour=${process.env.HOUR}&weather=${process.env.WEATHER || 0}` : '';
  await page.goto('file://' + html + query);
  await page.waitForFunction(() => window.islandInfo && document.querySelector('#error')?.hidden, null, { timeout: 180000 }).catch(()=>{});
  await page.waitForTimeout(3000);
  for (const name of stops) {
    await page.click('#location'); await page.waitForTimeout(300);
    await page.click(`#places button:text-is("${name}")`);
    await page.waitForTimeout(4000);
    const i = all.indexOf(name) + 1;
    await page.screenshot({ path: `${outDir}/${String(i).padStart(2,'0')}-${name.replace(/ /g,'_')}.png`, timeout: 180000, clip });
    console.log(JSON.stringify({ name, ...(await page.evaluate(() => window.islandInfo?.())) }));
  }
  if (!only) {
    await page.click('#location'); await page.click('#places button:text-is("Kezdőpart")'); await page.waitForTimeout(2500);
    await page.keyboard.press('KeyV'); await page.waitForTimeout(4000);
    await page.screenshot({ path: `${outDir}/09-Felulnezet.png`, timeout: 180000 });
  }
  console.log(JSON.stringify(errors.slice(0,5)));
  await browser.close();
})();
