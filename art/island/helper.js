import { packShape, share } from './ahead.js';
import { quality } from './quality.js';
import { paintLeaves } from './leaf-paint.js';
import { paintGround } from './ground-paint.js';
import { paintStone } from './stone-paint.js';
import { beastNames, drawBeast } from './beasts.js';
import { camp, drawItem, items } from './items.js';
import { drawPlant, farPlants, horizonPlants, plantNames } from './plant-shapes.js';
import './trees.js';
import './wilds.js';

// Runs in a helper thread (ahead.js): the pictures and the full models of the island.
const picture = paint => () => { const made = paint(); return [made, [made.buffer]]; };
const shape = draw => () => {
    const made = packShape(draw());
    return [made, [made.index.buffer, ...made.parts.map(part => part[1].buffer)]];
};
// Name, and roughly how long it takes.
export const jobs = new Map([
    ['leaves', 660, picture(() => paintLeaves(quality.leafSheet))],
    ['stone', 230, picture(() => paintStone(quality.leafSheet * 3 / 16))],
    ['ground', 200, picture(() => paintGround(quality.leafSheet / 4))],
    ...beastNames.map(name => ['beast-' + name, 33, shape(() => drawBeast(name))]),
    ...[...Object.keys(items), ...Object.keys(camp)].map(name => ['item-' + name, 11, shape(() => drawItem(name))]),
    ...plantNames.map(name => [`plant-${name}-0`, 40, shape(() => drawPlant(name, 0))]),
    ...farPlants.map(name => [`plant-${name}-1`, 40, shape(() => drawPlant(name, 1))]),
    ...horizonPlants.map(name => [`plant-${name}-2`, 40, shape(() => drawPlant(name, 2))]),
].map(([key, cost, make]) => [key, { cost, make }]));

if (typeof document === 'undefined' && typeof postMessage === 'function' && typeof process === 'undefined') onmessage = ({ data: [mine, count] }) => {
    for (const key of share([...jobs].map(([key, { cost }]) => [key, cost]), count)[mine]) {
        // A failure here costs nothing: the page makes it for itself.
        try {
            const [made, buffers] = jobs.get(key).make();
            postMessage({ key, made }, [...new Set(buffers)]);
        } catch { /* left out */ }
    }
    postMessage(null);
};
