// Make a local, self-contained preview. The layout and native artwork stay out of Git.
import { readFileSync, writeFileSync } from 'node:fs';
import { build } from 'esbuild';

const read = (file) => readFileSync(file, 'utf8');
const encode = (file) => readFileSync(file).toString('base64');
const names = ['objects', 'fauna', 'shore', 'gear', 'supplies', 'robinson', 'terrain'];
const sprites = names.map((name) => encode('../../native/app/src/main/assets/art/' + name + '.png'));
const areas = { island: [], cove: [] };
for (const line of read('build/layout.csv').trim().split(/\r?\n/).slice(1)) {
    const [area, x, y, ...values] = line.split(',');
    if (!areas[area]) continue;
    const width = area === 'island' ? 180 : 24;
    if (+y * width + +x !== areas[area].length) throw Error('Invalid map order');
    areas[area].push(values.map(Number));
}
if (areas.island.length !== 180 ** 2 || areas.cove.length !== 24 ** 2) throw Error('Incomplete map');

const { outputFiles } = await build({
    entryPoints: ['viewer.js'],
    define: { ANDROID_GAME: 'false' },
    bundle: true,
    minify: true,
    write: false,
    format: 'iife',
    legalComments: 'inline',
    target: 'es2022',
});
const data = { areas, sprites, models: encode('Crusoe.glb') };
const script = 'const ASSETS=' + JSON.stringify(data) + ';' + outputFiles[0].text;
const html = read('index.html').replace('/* viewer */', () => script.replaceAll('</script', '<\\/script'));
writeFileSync('build/Crusoe.html', html);
console.log('Preview: build/Crusoe.html');
