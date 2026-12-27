// Writes the island of the game as one file for the native 3D trial (../README.md):
//   node tools/export.cjs <out dir>
// or, with `live <pictures>` behind it, what the running game says to the native renderer on that way (live.bin).
// `pairs <x,z,face,hour,weather[,lamp[,fire[,selected]]]> ...` stands still at each, for the picture of the page and the packets of the same moment.
// QUALITY: another graphics tier than ultra, such as low or custom&parts=201020.
// It bundles art/island with a few extra hooks, opens the page without drawing anything,
// lets the walk of the test build go once around and copies what the page holds.
const { chromium } = require('playwright'), { execFileSync } = require('child_process');
const fs = require('fs'), http = require('http'), path = require('path'), os = require('os');
const { landOf, signOf } = require('./layout.cjs');
const island = path.resolve(__dirname, '../../../art/island'), out = path.resolve(process.argv[2]), live = process.argv[3] === 'live' && +process.argv[4], pairs = process.argv[3] === 'pairs' && process.argv.slice(4);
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
hook('viewer.js', '    window.islandInfo = ', '    window.probe = () => ({ T, scene, renderer, camera, world, sun, fill, hero, light, native, land, rug: roomPictures(false).rugPicture.value });\n    window.islandInfo = ');
hook('viewer.js', "import { nativeLink } from './native.js';", "import * as native from './native.js';\nimport * as land from './native-land.js';\nimport { pictures as roomPictures } from './hut-paint.js';\nconst { nativeLink } = native;");
hook('viewer.js', '    if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);\n    else renderer.render(scene, camera);',
    '    if (window.blind) scene.updateMatrixWorld();\n    else if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);\n    else renderer.render(scene, camera);');
execFileSync('node', ['android.mjs', path.join(copy, 'built')], { cwd: copy, stdio: 'inherit' });

const b64 = a => Buffer.from(a).toString('base64');
const types = { '.html': 'text/html', '.js': 'text/javascript', '.glb': 'model/gltf-binary' };
const dir = path.join(copy, 'built/island');
const server = http.createServer((q, r) => {
    const name = q.url.split('?')[0].replace(/^\/$/, '/index.html');
    fs.readFile(path.join(dir, name), (e, d) => { r.writeHead(e ? 404 : 200, { 'Content-Type': types[path.extname(name)] ?? 'application/octet-stream' }); r.end(d); });
}).listen(0, async () => {
    const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
    const finish = async () => { await browser.close(); server.close(); fs.rmSync(copy, { recursive: true }); };
    const page = await (await browser.newContext({ viewport: { width: 491, height: 1064 } })).newPage();
    page.on('pageerror', e => console.error(String(e)));
    await page.addInitScript(() => { let now = 1000; performance.now = () => now; window.tick = ms => { now += ms; }; });
    await page.goto(`http://127.0.0.1:${server.address().port}/?quality=${process.env.QUALITY ?? 'ultra'}${live || pairs ? '&native=' + signOf(landOf('island').terrain) : ''}`);
    await page.waitForFunction(() => window.islandStatus === 1 || window.islandStatus === -1, null, { timeout: 120000 });
    const state = { x: WAY[0][0], z: WAY[0][1], hour: 12, weather: 0, face: 0, stride: 0, moving: true, afloat: false, raftArt: 0, selected: -1, tilt: 1, viewRows: 15, lift: .3, zoom: 1, head: true, yaw: 0, wear: [-1, -1, -1, -1], home: [] };
    // `area` on its own hands the whole island over again.
    let objects, size;
    const land = area => { const got = landOf(area); ({ objects, size } = got); return { area, passage: -1, terrain: got.terrain, objects: b64(objects) }; };
    Object.assign(state, land('island'));
    let first;
    while ((first = await page.evaluate(q => { window.tick(17); return window.drawIsland(q); }, state)) === 'wait') await new Promise(d => setTimeout(d, 40));
    for (const k of ['area', 'passage', 'terrain', 'objects', 'home']) delete state[k];
    fs.mkdirSync(out, { recursive: true });
    if (live) {
        // The same steps as `walk` in gather.js. Each packet with its length before it.
        const file = fs.openSync(path.join(out, 'live.bin'), 'w');
        const step = n => page.evaluate(([state, n]) => {
            const all = [];
            for (let i = 0; i < n; i++) { window.tick(1000 / 60); all.push(window.drawIsland(state)); }
            return all;
        }, [state, n]);
        const keep = list => { for (const text of list) { const raw = Buffer.from(text, 'base64'), size = Buffer.alloc(4); size.writeInt32LE(raw.length); fs.writeSync(file, size); fs.writeSync(file, raw); } return list.length; };
        await page.evaluate(way => { const { camera } = window.probe(); camera.aspect = 1080 / 2340; camera.updateProjectionMatrix(); window.startWalk(way); }, WAY);
        // The very first answer holds most of the models.
        keep([first]);
        let sent = 0;
        while (sent < 600 + live) sent += keep(await step(Math.min(60, 600 + live - sent)));
        fs.closeSync(file);
        console.log('live', sent, 'pictures', (fs.statSync(path.join(out, 'live.bin')).size / 1e6).toFixed(1) + ' MB');
        await finish();
        return;
    }
    if (pairs) {
        // The same moment for both: the packets into live.bin, the picture of the page beside it.
        const file = fs.openSync(path.join(out, 'live.bin'), 'w');
        const keep = text => { const raw = Buffer.from(text, 'base64'), size = Buffer.alloc(4); size.writeInt32LE(raw.length); fs.writeSync(file, size); fs.writeSync(file, raw); };
        keep(first);
        let sent = 0;
        for (const [i, whole] of pairs.entries()) {
            // What follows a semicolon is JSON for the state, such as {"home":[[6,17688,1,0]]}.
            const [shot, more = '{}'] = whole.split(/;(.*)/s), [x, z, face, hour, weather, lamp = 0, fire = 0, selected = -1] = shot.split(',').map(Number); let now = Uint8Array.from(objects); const wants = JSON.parse(more);
            if (wants.area) { Object.assign(state, land(wants.area)); now = Uint8Array.from(objects); }
            // "put":[[tile,item],...] sets things on the map, such as a hut.
            for (const [tile, item] of wants.put ?? []) now[tile] = item + 1;
            delete wants.put;
            // "later":{"pictures":30,"go":[.04,0],…}: for the last pictures he walks on, or something else in the state changes.
            const later = wants.later ?? {};
            delete wants.later;
            // A campfire two tiles in front of him.
            if (fire) now[Math.round(z + 2 * Math.cos(face)) * size + Math.round(x + 2 * Math.sin(face))] = 17;
            Object.assign(state, { x, z, face, yaw: face, hour, weather, lamp, selected, objects: b64(now), moving: false, home: [], place: undefined }, wants);
            const [texts, picture, why] = await page.evaluate(async ([state, n, { pictures = 0, go = [0, 0], ...more }]) => {
                const texts = [];
                for (let i = 0; i < n; i++) { if (i >= n - pictures) { Object.assign(state, more); state.x += go[0]; state.z += go[1]; } window.tick(1000 / 60); const answer = window.drawIsland(state); if (answer === 'wait') continue; if (typeof answer === 'string') texts.push(answer); for (const k of ['area', 'passage', 'terrain']) delete state[k]; }
                const why = window.nativeWhy();
                // Eight times: for what it mirrors of the picture before, and its lists of plants are renewed in turns.
                // The first of them waits for the shaders of the page.
                for (let i = 0; i < 8;) { window.tick(.01); if (window.drawIsland(state, undefined, true) === 'wait') await new Promise(d => setTimeout(d, 20)); else i++; }
                return [texts, document.querySelector('canvas').toDataURL('image/png'), why];
            }, [state, 240, later]);
            if (later.pictures) delete state.deed;
            for (const k of ['area', 'passage', 'terrain']) delete state[k];
            texts.forEach(keep);
            sent += texts.length;
            fs.writeFileSync(path.join(out, `page${i}.png`), Buffer.from(picture.split(',')[1], 'base64'));
            // host.cpp counts from the end of the ten seconds before the walk; the very first packet is -601.
            // ASK: what else to look up in the page at that moment.
            if (process.env.ASK) console.log(await page.evaluate(process.env.ASK));
            console.log(shot, `${((sent - 601) / 60).toFixed(4)}:0`, why);
        }
        fs.closeSync(file);
        await finish();
        return;
    }
    await page.evaluate(fs.readFileSync(path.join(__dirname, 'gather.js'), 'utf8'));
    const file = fs.openSync(path.join(out, 'island.bin'), 'w');
    for (const part of ['land', 'pictures', 'skies', 'walk', 'scene']) {
        const [head, length] = await page.evaluate(([part, state, way]) => window.gather(part, state, way), [part, { ...state, area: 'island' }, WAY]);
        console.log(part, head, (length / 1e6).toFixed(1) + ' MB');
        for (let from = 0; from < length; from += 6e6)
            fs.writeSync(file, Buffer.from(await page.evaluate(from => window.piece(from, from + 6e6), from), 'base64'));
    }
    fs.closeSync(file);
    // For the address of the page (NativeIsland.java).
    fs.writeFileSync(path.join(out, 'sign'), String(signOf(landOf('island').terrain)));
    await finish();
});
