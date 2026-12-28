import test from 'node:test';
import assert from 'node:assert/strict';
// Each test file runs in its own process: this one loads the ultra tier.
globalThis.location = { search: '?quality=ultra' };
const { customTier, pickTier, quality, tiers } = await import('./quality.js');

test('the page address picks the tier, anything else is medium', () => {
    assert.equal(quality, tiers.ultra);
    assert.equal(pickTier('?quality=low'), tiers.low);
    assert.equal(pickTier('?quality=high'), tiers.high);
    for (const search of [undefined, '', '?quality=', '?quality=extreme']) assert.equal(pickTier(search), tiers.medium);
});

test('medium keeps the light and buffers of 0.14-test143 and sees farther', () => {
    const { ranges, ...medium } = tiers.medium;
    assert.deepEqual(medium, {
        name: 'medium', pixelRatio: 1.75, pixels: 2300000, scales: [1, .88, .75],
        shadowMap: 1024, shadowReach: 14, shadowDistance: 22, shadowEvery: 1, casterTiles: 9, fairFog: .5, fineGround: 105,
        detail: { tree: [68, 13], bamboo: [76, 13], low: [92, 16], rock: [112, 34] },
        leafSheet: 2048, objects: 1, ultra: false, lush: false, shades: false,
    });
    assert.deepEqual(ranges, { tuft: 38, flower: 60, groundcover: 28, fronds: 66, fern: 54, rock: 100,
        tree: 112, southPalm: 112, strandGrass: 46, bamboo: 86, meadow: 54,
        wrack: 40, bridge: 80, southChest: 42, log: 44, giantLog: 54,
        // Bare ground and swamp (wilds.js).
        straw: 40, thorn: 40, reed: 60, lily: 46, lilyFlower: 46, mangrove: 76, hummock: 66, snag: 90 });
});

test('the parts of the custom tier add up to the four tiers', () => {
    for (const [parts, tier] of [['000000', 'low'], ['101111', 'medium'], ['111111', 'high'], ['222222', 'ultra']]) {
        const { custom, label, ...rest } = pickTier(`?quality=custom&parts=${parts}`);
        assert.ok(custom && label.endsWith(parts));
        assert.deepEqual(rest, tiers[tier], tier);
    }
    for (const parts of ['', '11111', '1111111', '411111', '131111', undefined]) assert.equal(customTier(parts), tiers.medium);
    const { pixelRatio, pixels, scales, label, ...rest } = customTier('322222'), { label: _, ...same } = customTier('222222');
    // A phone of three pixels to a CSS pixel, and a large one of four, get every pixel of their screen.
    assert.ok(pixelRatio >= 4 && pixels > 1440 * 3200 && scales[0] === 1);
    assert.deepEqual({ ...rest, pixelRatio: 2, pixels: 2600000, scales: tiers.ultra.scales }, same);
    const mixed = customTier('201020');
    assert.ok(!mixed.ultra && !mixed.lush && mixed.pixels === tiers.ultra.pixels && mixed.shadowMap === 1024);
    assert.equal(mixed.ranges.tree, tiers.ultra.ranges.tree);
    assert.equal(mixed.ranges.tuft, tiers.low.ranges.tuft);
    const lush = customTier('020202');
    assert.ok(lush.lush && lush.shades && lush.ranges.turf > 0 && lush.ranges.tree === tiers.low.ranges.tree);
});

test('low draws nothing farther or finer than medium', () => {
    const { low, medium } = tiers;
    for (const name in medium.ranges) assert.ok(low.ranges[name] <= medium.ranges[name], name);
    // A higher limit in pixels swaps a model sooner.
    for (const name in medium.detail) for (const i of [0, 1]) {
        assert.ok(low.detail[name][i] >= medium.detail[name][i], name);
        assert.ok(tiers.ultra.detail[name][i] <= medium.detail[name][i], name);
    }
    for (const key of ['pixelRatio', 'pixels', 'shadowMap', 'leafSheet', 'objects', 'fineGround']) {
        assert.ok(low[key] <= medium[key], key);
    }
});

test('high has the ultra picture with the plants of medium, and ultra keeps everything', () => {
    const { high, medium, ultra } = tiers;
    assert.ok(high.ultra && !high.lush && !high.shades);
    assert.ok(ultra.ultra && ultra.lush && ultra.shades && ultra.shadowEvery === 2);
    assert.deepEqual(high.ranges, medium.ranges);
    assert.ok(high.pixels <= ultra.pixels && high.shadowMap <= ultra.shadowMap);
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

test('Ultra keeps the two painted scales and filters the single height sample before taking derivatives', async () => {
    const { finishGround } = await import('./surface.js');
    const { readGround } = await import('./ground-paint.js');
    const shader = { uniforms: {}, fragmentShader: readGround() + '\n#include <normal_fragment_maps>' };
    finishGround(shader);
    const code = shader.fragmentShader;
    assert.match(code, /texture2D\(soilPicture,nearAt\)/);
    assert.match(code, /texture2D\(soilPicture,wideAt\)/);
    assert.equal(code.match(/textureLod\(soilPicture,/g)?.length, 1);
    assert.match(code, /float fine = max\(2\.,log2\(footprint\*\.21\*512\.0\)\+1\.5\)/);
    assert.match(code, /if \(closeUp > 0\.\) \{[^}]*textureLod\(soilPicture,nearAt,fine\)[^}]*\}\s*normal = embossed/);
});

test('a tree keeps its leaves until it is small on the screen', () => {
    // The third model has one leaf in two or three. From 22 on one saw palms and trunks change
    // their shape a dozen tiles away (test165 to test181).
    for (const { name, detail } of Object.values(tiers)) for (const kind of ['tree', 'bamboo']) assert.ok(detail[kind][1] <= 15, `${name} ${kind}`);
});

test('the native engine draws every tier with the light of ultra', () => {
    for (const [name, tier] of Object.entries(tiers)) {
        const { ultra, mirrors, pixels, pixelRatio, ...rest } = pickTier(`?quality=${name}&native=123`), { ultra: had, pixels: few, pixelRatio: coarse, ...own } = tier;
        assert.ok(ultra);
        assert.equal(mirrors, had, name);
        assert.ok(pixels >= few && pixelRatio >= Math.max(name === 'low' ? 1.25 : 1.5, coarse), name);
        assert.deepEqual(rest, own);
    }
    assert.equal(pickTier('?quality=custom&parts=201020&native=1').mirrors, false);
    // Low is for weak chips.
    assert.equal(pickTier('?quality=low&native=1').pixelRatio, 1.25);
    // High differs from ultra in its plants, not in how sharp it is; his own tier has the size he chose.
    assert.equal(pickTier('?quality=high&native=1').pixelRatio, tiers.ultra.pixelRatio);
    assert.equal(pickTier('?quality=custom&parts=111111&native=1').pixelRatio, tiers.medium.pixelRatio);
});
