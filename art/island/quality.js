// The player's graphics tier. All four share the same plants and rocks.
// `medium` keeps the light and water of 0.14-test143. The native
// settings panel passes the tier in the page address, so one page holds one.
const medium = {
    name: 'medium',
    // Drawing buffer: device pixel ratio cap, pixel budget, adaptive steps.
    pixelRatio: 1.5, pixels: 1600000, scales: [1, .88, .75],
    // Sun shadow: map size, half extent in world units, frames between updates.
    shadowMap: 1024, shadowReach: 14, shadowDistance: 22, shadowEvery: 4,
    // Tiles around Robinson that keep every shadow caster, in or out of view.
    casterTiles: 8,
    fairFog: .52,
    // Farthest tile of each plant. Unlisted names fall back to 20. The low ones
    // thin out on the way there and grow in, so nothing appears at once (foliage.js).
    ranges: { tuft: 34, flower: 54, groundcover: 25, fronds: 60, fern: 49, rock: 90,
        tree: 101, southPalm: 101, strandGrass: 41, bamboo: 77, meadow: 49,
        wrack: 36, bridge: 72, southChest: 38, log: 40, giantLog: 49,
        straw: 36, thorn: 36, reed: 54, lily: 41, fallen: 68, hummock: 59, snag: 81 },
    // World units from the camera drawn with the fine ground.
    fineGround: 95,
    // Screen pixels to a world unit where the second and the third model of a
    // plant or a boulder take over (levels.js). The second has the same leaves, but the third
    // only one in two or three: from nearer than this one sees a tree change its shape.
    detail: { tree: [70, 14], bamboo: [78, 14], low: [94, 17], rock: [114, 36] },
    // Side of the painted leaf sheet (leaf-paint.js) in pixels.
    leafSheet: 2048,
    // Item ranges, as a share of the full distance.
    objects: 1,
    // The water, light, materials and weather of the ultra picture (post.js, surface.js).
    ultra: false,
    // On top of those: the undergrowth of lush.js, and corner shade with sun shafts (post.js).
    lush: false, shades: false,
};

// How far high sees each plant: farther than medium, nearer than ultra.
const highRanges = { tuft: 38, flower: 60, groundcover: 28, fronds: 66, fern: 54, rock: 100,
    tree: 112, southPalm: 112, strandGrass: 46, bamboo: 86, meadow: 54,
    wrack: 40, bridge: 80, southChest: 42, log: 44, giantLog: 54,
    straw: 40, thorn: 40, reed: 60, lily: 46, fallen: 76, hummock: 66, snag: 90 };

export const tiers = {
    low: {
        ...medium,
        name: 'low',
        pixelRatio: 1.25, pixels: 1000000, scales: [1, .85, .7],
        shadowMap: 512, shadowReach: 11, shadowEvery: 4,
        casterTiles: 6,
        fairFog: .68,
        ranges: { tuft: 20, flower: 36, groundcover: 15, fronds: 42, fern: 32, rock: 72,
            tree: 82, southPalm: 82, strandGrass: 25, bamboo: 58, meadow: 30,
            wrack: 22, bridge: 64, southChest: 30, log: 26, giantLog: 34,
            straw: 20, thorn: 22, reed: 34, lily: 24, fallen: 50, hummock: 40, snag: 62 },
        fineGround: 70,
        detail: { tree: [72, 15], bamboo: [80, 15], low: [98, 18], rock: [118, 38] },
        leafSheet: 1024,
        objects: .8,
    },
    medium,
    // The ultra picture without what costs a phone most: about four fifths of ultra in size and shadows
    // (ultra's was too hot to hold for long), no shades and no extra undergrowth. Water, wet ground and glow as ultra has them.
    high: {
        ...medium,
        name: 'high', scales: [1, .88, .76, .64], ultra: true,
        pixelRatio: 1.75, pixels: 2100000,
        shadowReach: 19, shadowDistance: 31, shadowEvery: 3, casterTiles: 9, fairFog: .5, ranges: highRanges,
        fineGround: 120,
        detail: { tree: [67, 12], bamboo: [75, 12], low: [91, 16], rock: [111, 33] },
    },
    ultra: {
        ...medium,
        name: 'ultra',
        pixelRatio: 2, pixels: 2600000, scales: [1, .88, .76, .64],
        shadowMap: 2048, shadowReach: 25, shadowDistance: 40, shadowEvery: 2,
        casterTiles: 11,
        fairFog: .44,
        ranges: { ...highRanges, tuft: 50, flower: 74, groundcover: 36, fronds: 80, fern: 66, rock: 114,
            tree: 126, southPalm: 126, strandGrass: 60, bamboo: 98, meadow: 68, wrack: 50, straw: 52, thorn: 48,
            turf: 36, monstera: 46, creeper: 44, strew: 28 },
        fineGround: 140,
        detail: { tree: [66, 12], bamboo: [74, 12], low: [90, 15], rock: [110, 32] },
        ultra: true, lush: true, shades: true,
    },
};

// Every pixel of the screen, for who gives pictures a second for it. Only the custom tier asks for this.
const WHOLE = { pixelRatio: 4, pixels: 6000000, scales: [1, .92, .84, .76, .64] };

// The custom tier of the settings: a digit for each part, 0 to 2, and 3 for the whole screen (GraphicsSettings.java).
// Every part comes from one of the four tiers, so 000000 is low, 101111 medium, 111111 high
// and 222222 ultra. `label` is for the measurements.
const take = (tier, ...keys) => Object.fromEntries(keys.map(key => [key, tier[key]]));
const TALL = ['rock', 'tree', 'southPalm', 'bamboo', 'bridge', 'southChest', 'log', 'giantLog'];
export function customTier(parts) {
    if (!/^[0-3][012]{5}$/.test(parts ?? '')) return medium;
    const [size, light, shadow, plants, reach, detail] = [...parts].map(Number);
    const { low, high, ultra } = tiers, steps = [low, light ? high : medium, ultra];
    const ranges = { ...steps[plants].ranges };
    for (const name of TALL) ranges[name] = steps[reach].ranges[name];
    return {
        ...take(steps[size] ?? WHOLE, 'pixelRatio', 'pixels', 'scales'),
        ultra: light > 0, shades: light > 1,
        ...take(steps[shadow], 'shadowMap', 'shadowReach', 'shadowDistance', 'shadowEvery', 'casterTiles'),
        lush: plants > 1, ranges,
        ...take(steps[reach], 'fairFog', 'fineGround', 'objects'),
        ...take(steps[detail], 'name', 'detail', 'leafSheet'),
        custom: true, label: `custom ${parts}`,
    };
}

// The native engine (native.js) has the materials and the light of the ultra picture only. A tier keeps
// its plants, reach, shadows and size there, and whether water and wet ground mirror what stands around them.
// From this size it goes a little up and down with the time the chip has (Pace.h). Low is for weak chips: its
// picture has two thirds of the points that medium has at the least, and simpler paints (Trial::LIGHT).
const forNative = tier => {
    const size = tier;
    const least = tier.name === 'low' && !tier.custom ? size : { pixelRatio: 1.5, pixels: 1500000 };
    return { ...tier, ultra: true, mirrors: tier.ultra, glow: tier.ultra, pixelRatio: Math.max(least.pixelRatio, size.pixelRatio), pixels: Math.max(least.pixels, size.pixels) };
};

export function pickTier(search) {
    const asked = new URLSearchParams(search ?? '');
    const tier = asked.get('quality') === 'custom' ? customTier(asked.get('parts')) : tiers[asked.get('quality')] ?? medium;
    return asked.has('native') ? forNative(tier) : tier;
}
export const quality = pickTier(globalThis.location?.search);
