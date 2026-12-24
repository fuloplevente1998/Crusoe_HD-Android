// The player's graphics tier. All three share the same plants and rocks.
// `medium` keeps the light and water of 0.14-test143. The native
// settings panel passes the tier in the page address, so one page holds one.
const medium = {
    name: 'medium',
    // Drawing buffer: device pixel ratio cap, pixel budget, adaptive steps.
    pixelRatio: 1.75, pixels: 2300000, scales: [1, .88, .75],
    // Sun shadow: map size, half extent in world units, frames between updates.
    shadowMap: 1024, shadowReach: 14, shadowDistance: 22, shadowEvery: 1,
    // Tiles around Robinson that keep every shadow caster, in or out of view.
    casterTiles: 9,
    fairFog: .7,
    // Farthest tile of each plant. Unlisted names fall back to 20. The low ones
    // thin out over the last third and grow in, so nothing appears at once (foliage.js).
    ranges: { tuft: 23, flower: 40, groundcover: 18, fronds: 44, fern: 36, rock: 66,
        tree: 74, southPalm: 74, strandGrass: 28, bamboo: 56, meadow: 34,
        wrack: 24, bridge: 54, southChest: 42, log: 44, giantLog: 54 },
    // Tiles drawn with the full model before the silhouette takes over.
    detailTiles: { tree: 7, bamboo: 5, low: 6, rock: 7 },
    // Side of the painted leaf sheet (leaf-paint.js) in pixels.
    leafSheet: 2048,
    // Item ranges, as a share of the full distance.
    objects: 1,
    ultra: false,
};

export const tiers = {
    low: {
        ...medium,
        name: 'low',
        pixelRatio: 1.25, pixels: 1000000, scales: [1, .85, .7],
        shadowMap: 512, shadowReach: 11, shadowEvery: 2,
        casterTiles: 6,
        fairFog: .95,
        ranges: { tuft: 13, flower: 24, groundcover: 10, fronds: 28, fern: 21, rock: 50,
            tree: 56, southPalm: 56, strandGrass: 16, bamboo: 38, meadow: 19,
            wrack: 14, bridge: 48, southChest: 30, log: 26, giantLog: 34 },
        detailTiles: { tree: 5, bamboo: 3, low: 4, rock: 5 },
        leafSheet: 1024,
        objects: .8,
    },
    medium,
    ultra: {
        ...medium,
        name: 'ultra',
        pixelRatio: 2, pixels: 2600000, scales: [1, .88, .76, .64],
        shadowMap: 2048, shadowReach: 25, shadowDistance: 40,
        casterTiles: 11,
        fairFog: .62,
        ranges: { ...medium.ranges, tuft: 32, flower: 50, groundcover: 24, fronds: 54, fern: 46, rock: 74,
            tree: 84, southPalm: 84, strandGrass: 38, bamboo: 64, meadow: 44, wrack: 32,
            turf: 24, monstera: 30, creeper: 30, strew: 19 },
        detailTiles: { tree: 9, bamboo: 7, low: 8, rock: 8 },
        ultra: true,
    },
};

export const pickTier = search => tiers[new URLSearchParams(search ?? '').get('quality')] ?? medium;
export const quality = pickTier(globalThis.location?.search);
