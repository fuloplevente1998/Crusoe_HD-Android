// Writes the island of the game as one file for the native 3D trial (../README.md):
//   node tools/export.cjs <out dir>
// It bundles art/island with a few extra hooks, opens the page without drawing anything,
// lets the walk of the test build go once around and copies what the page holds.
const { chromium } = require('playwright'), { execFileSync } = require('child_process');
const fs = require('fs'), http = require('http'), path = require('path'), os = require('os');
const island = path.resolve(__dirname, '../../../art/island'), out = path.resolve(process.argv[2]);
// TestWalk.java, printed by TitleSettingsTest.
const WAY = [[43,90],[44,91],[44,92],[44,93],[44,94],[44,95],[43,96],[43,97],[43,98],[43,99],[44,100],[45,100],[46,100],[47,100],[48,101],[49,102],[50,103],[51,104],[51,105],[51,106],[51,107],[51,108],[51,109],[52,110],[53,111],[54,112],[55,113],[56,114],[57,115],[58,116],[59,117],[60,118],[61,119]];

// The hooks go into a copy, the game stays as it is.
const copy = fs.mkdtempSync(path.join(os.tmpdir(), 'island-'));
for (const name of fs.readdirSync(island)) {
    if (/\.(js|mjs|glb|json|html|css)$/.test(name)) fs.copyFileSync(path.join(island, name), path.join(copy, name));
    else if (name !== 'tools') fs.symlinkSync(path.join(island, name), path.join(copy, name));
}
function hook(file, from, to) {
    const at = path.join(copy, file), text = fs.readFileSync(at, 'utf8');
    if (text.split(from).length !== 2) throw Error(`${file}: ${from}`);
    fs.writeFileSync(at, text.replace(from, () => to));
}
hook('viewer.js', '    window.islandInfo = ', '    window.probe = () => ({ T, scene, renderer, camera, world, sun, fill, hero, light, native });\n    window.islandInfo = ');
hook('viewer.js', "import { nativeLink } from './native.js';", "import * as native from './native.js';\nconst { nativeLink } = native;");
hook('viewer.js', '    if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);\n    else renderer.render(scene, camera);',
    '    if (window.blind) scene.updateMatrixWorld();\n    else if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);\n    else renderer.render(scene, camera);');
hook('world.js', '    return { root, ground,', '    return { instances, meshes, limitsOf, root, ground,');
execFileSync('node', ['android.mjs', path.join(copy, 'built')], { cwd: copy, stdio: 'inherit' });

const size = 180, cells = new Uint8Array(size * size * 3), objects = new Uint8Array(size * size);
for (const line of fs.readFileSync(path.join(island, 'build/layout.csv'), 'utf8').trim().split(/\r?\n/).slice(1)) {
    const [area, x, y, g, p, r, o, b] = line.split(',');
    if (area !== 'island') continue;
    const i = +y * size + +x;
    cells.set([+g, +p, +b ? 2 : +r ? 1 : 0], 3 * i);
    objects[i] = +o + 1;
}
const b64 = a => Buffer.from(a).toString('base64');
const types = { '.html': 'text/html', '.js': 'text/javascript', '.glb': 'model/gltf-binary' };
const dir = path.join(copy, 'built/island');
const server = http.createServer((q, r) => {
    const name = q.url.split('?')[0].replace(/^\/$/, '/index.html');
    fs.readFile(path.join(dir, name), (e, d) => { r.writeHead(e ? 404 : 200, { 'Content-Type': types[path.extname(name)] ?? 'application/octet-stream' }); r.end(d); });
}).listen(0, async () => {
    const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
    const page = await (await browser.newContext({ viewport: { width: 491, height: 1064 } })).newPage();
    page.on('pageerror', e => console.error(String(e)));
    await page.addInitScript(() => { let now = 1000; performance.now = () => now; window.tick = ms => { now += ms; }; });
    await page.goto(`http://127.0.0.1:${server.address().port}/?quality=ultra`);
    await page.waitForFunction(() => window.islandStatus === 1 || window.islandStatus === -1, null, { timeout: 120000 });
    const state = { x: WAY[0][0], z: WAY[0][1], hour: 12, weather: 0, face: 0, stride: 0, moving: true, afloat: false, raftArt: 0, selected: -1, tilt: 1, viewRows: 15, lift: .3, zoom: 1, head: true, yaw: 0, wear: [-1, -1, -1, -1], area: 'island', passage: -1, terrain: b64(cells), objects: b64(objects), home: [] };
    while (await page.evaluate(q => { window.tick(17); return window.drawIsland(q); }, state) === 'wait') await new Promise(d => setTimeout(d, 40));
    for (const k of ['area', 'passage', 'terrain', 'objects', 'home']) delete state[k];
    await page.evaluate(fs.readFileSync(path.join(__dirname, 'gather.js'), 'utf8'));
    fs.mkdirSync(out, { recursive: true });
    const file = fs.openSync(path.join(out, 'island.bin'), 'w');
    for (const part of ['ground', 'pictures', 'kinds', 'skies', 'walk', 'scene']) {
        const [head, length] = await page.evaluate(([part, state, way]) => window.gather(part, state, way), [part, state, WAY]);
        console.log(part, head, (length / 1e6).toFixed(1) + ' MB');
        for (let from = 0; from < length; from += 6e6)
            fs.writeSync(file, Buffer.from(await page.evaluate(from => window.piece(from, from + 6e6), from), 'base64'));
    }
    fs.closeSync(file);
    await browser.close();
    server.close();
    fs.rmSync(copy, { recursive: true });
});
