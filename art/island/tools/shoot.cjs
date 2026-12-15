// usage: NODE_PATH=$(npm root -g) node shoot.cjs <abs path to build/Crusoe.html> <output dir>  (8 stops + overhead, 412x915 @2x)
const { chromium } = require('playwright');
const [,, html, outDir] = process.argv;
const stops = ['Kezdőpart','Tábor','Nyugati híd','Törött tutaj','Dzsungel','Jaguár','Kalózhajóroncs','Uszadék-öböl'];
(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist'] });
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: 2 });
  const page = await ctx.newPage();
  const errors = [];
  page.on('pageerror', e => errors.push(String(e)));
  page.on('console', m => { if (m.type()==='error') errors.push(m.text()); });
  await page.goto('file://' + html);
  await page.waitForFunction(() => window.islandStatus === 1 || document.querySelector('#error') && getComputedStyle(document.querySelector('#error')).display === 'none', null, { timeout: 120000 }).catch(()=>{});
  await page.waitForTimeout(4000);
  let i = 0;
  for (const name of stops) {
    await page.click('#location'); await page.waitForTimeout(300);
    await page.click(`#places button:text-is("${name}")`);
    await page.waitForTimeout(5000);
    await page.screenshot({ path: `${outDir}/${String(++i).padStart(2,'0')}-${name.replace(/ /g,'_')}.png` });
  }
  // overhead mode at the start beach
  await page.click('#location'); await page.click('#places button:text-is("Kezdőpart")'); await page.waitForTimeout(2500);
  await page.keyboard.press('KeyV'); await page.waitForTimeout(4000);
  await page.screenshot({ path: `${outDir}/09-Felulnezet.png` });
  console.log(JSON.stringify(errors.slice(0,5)));
  await browser.close();
})();
