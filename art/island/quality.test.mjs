import test from 'node:test';
import assert from 'node:assert/strict';
// Each test file runs in its own process: this one loads the ultra tier.
globalThis.location = { search: '?quality=ultra' };
const { pickTier, quality, tiers } = await import('./quality.js');

test('the page address picks the tier, anything else is medium', () => {
    assert.equal(quality, tiers.ultra);
    assert.equal(pickTier('?quality=low'), tiers.low);
    for (const search of [undefined, '', '?quality=', '?quality=extreme']) assert.equal(pickTier(search), tiers.medium);
});

test('medium keeps the light and buffers of 0.14-test143 and sees farther', () => {
    const { ranges, ...medium } = tiers.medium;
    assert.deepEqual(medium, {
        name: 'medium', pixelRatio: 1.75, pixels: 2300000, scales: [1, .88, .75],
        shadowMap: 1024, shadowReach: 14, shadowDistance: 22, shadowEvery: 1, casterTiles: 9, fairFog: .7,
        detailTiles: { tree: 7, bamboo: 5, low: 6, rock: 7 },
        leafSheet: 2048, objects: 1, ultra: false,
    });
    assert.deepEqual(ranges, { tuft: 23, flower: 40, groundcover: 18, fronds: 44, fern: 36, rock: 66,
        tree: 74, southPalm: 74, strandGrass: 28, bamboo: 56, meadow: 34,
        wrack: 24, bridge: 54, southChest: 42, log: 44, giantLog: 54 });
});

test('low draws nothing farther or finer than medium', () => {
    const { low, medium } = tiers;
    for (const name in medium.ranges) assert.ok(low.ranges[name] <= medium.ranges[name], name);
    for (const name in medium.detailTiles) assert.ok(low.detailTiles[name] <= medium.detailTiles[name], name);
    for (const key of ['pixelRatio', 'pixels', 'shadowMap', 'leafSheet', 'objects']) {
        assert.ok(low[key] <= medium[key], key);
    }
});

test('ultra planting stays off water, bridges and the centre of open tiles', async () => {
    const { plantLush } = await import('./lush.js');
    const { randomAt } = await import('./world.js');
    const seen = new Set();
    for (let x = 0; x < 60; x++) for (let z = 0; z < 60; z++) {
        const r = randomAt(x, z), forest = (x + z) % 3 === 0, plant = x % 4 === 0;
        plantLush((name, px, pz, scale) => {
            seen.add(name);
            assert.ok(scale > .4 && scale < 1.6, name);
            assert.ok(Math.abs(px - x) < .5 && Math.abs(pz - z) < .5, `${name} left its tile`);
            // Tall leaves only where an obstacle already blocks the way.
            if (name === 'monstera') assert.ok(plant);
        }, randomAt, { x, z, a: r * 6.28, r, forest, meadow: forest, sand: !forest, open: !plant,
            base: plant ? 'canopy' : null, rock: 0, bare: !plant });
    }
    assert.deepEqual([...seen].sort(), ['creeper', 'monstera', 'strew', 'turf']);
    for (const name of seen) assert.ok(tiers.ultra.ranges[name] > 0, name);
});
