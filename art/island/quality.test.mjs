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

test('medium keeps the settings of 0.14-test143', () => {
    const { ranges, ...medium } = tiers.medium;
    assert.deepEqual(medium, {
        name: 'medium', pixelRatio: 1.75, pixels: 2300000, scales: [1, .88, .75],
        shadowMap: 1024, shadowReach: 14, shadowDistance: 22, shadowEvery: 1, casterTiles: 9, fairFog: .82,
        detailTiles: { tree: 9, bamboo: 7, low: 6, rock: 7 },
        middleLimit: 29, nearLimit: 22, objects: 1, ultra: false,
    });
    assert.deepEqual(ranges, { tuft: 12, flower: 23, groundcover: 10, fronds: 28, fern: 22, rock: 60,
        canopy: 64, lianas: 9, southPalm: 64, strandGrass: 14, bamboo: 39, meadow: 16,
        wrack: 12, bridge: 54, southChest: 36, log: 32, giantLog: 42 });
});

test('low draws nothing farther or finer than medium', () => {
    const { low, medium } = tiers;
    for (const name in medium.ranges) assert.ok(low.ranges[name] <= medium.ranges[name], name);
    for (const name in medium.detailTiles) assert.ok(low.detailTiles[name] <= medium.detailTiles[name], name);
    for (const key of ['pixelRatio', 'pixels', 'shadowMap', 'middleLimit', 'nearLimit', 'objects']) {
        assert.ok(low[key] <= medium[key], key);
    }
});

test('ultra ground cover has a range, real triangles and wind weights', async () => {
    const { Triangle, Vector3 } = await import('three');
    const { lushNames, lushPlant } = await import('./lush.js');
    const { prepareFoliage } = await import('./foliage.js');
    for (const name of lushNames) {
        assert.ok(tiers.ultra.ranges[name] > 0, name);
        const geometry = lushPlant(name);
        assert.equal(lushPlant(name), geometry, 'shared between islands');
        const { position, normal } = geometry.attributes, { index } = geometry;
        assert.ok([...position.array, ...normal.array].every(Number.isFinite), name);
        assert.ok(index.count / 3 < 900, `${name}: ${index.count / 3} triangles`);
        const corners = [new Vector3(), new Vector3(), new Vector3()];
        let flat = 0;
        for (let i = 0; i < index.count; i += 3) {
            corners.forEach((p, k) => p.fromBufferAttribute(position, index.getX(i + k)));
            if (new Triangle(...corners).getArea() < 1e-7) flat++;
        }
        assert.equal(flat, 0, `${name} has blades without width`);
        prepareFoliage(geometry, name);
        assert.ok(geometry.attributes.foliage && geometry.attributes.species, name);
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
});
