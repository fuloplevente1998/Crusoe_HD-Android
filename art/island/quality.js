// The player's graphics tier. `medium` is the look of 0.14-test143 and has to
// stay pixel-identical: change `low` or `ultra` instead. The native settings
// panel passes the tier in the page address, so one page holds one tier.
const medium = {
    name: 'medium',
    // Drawing buffer: device pixel ratio cap, pixel budget, adaptive steps.
    pixelRatio: 1.75, pixels: 2300000, scales: [1, .88, .75],
    // Sun shadow: map size, half extent in world units, frames between updates.
    shadowMap: 1024, shadowReach: 14, shadowDistance: 22, shadowEvery: 1,
    // Tiles around Robinson that keep every shadow caster, in or out of view.
    casterTiles: 9,
    fairFog: .82,
    // Farthest tile of each plant. Unlisted names fall back to 20.
    ranges: { tuft: 12, flower: 23, groundcover: 10, fronds: 28, fern: 22, rock: 60,
        canopy: 64, lianas: 9, southPalm: 64, strandGrass: 14, bamboo: 39, meadow: 16,
        wrack: 12, bridge: 54, southChest: 36, log: 32, giantLog: 42 },
    // Tiles drawn with the full model before the silhouette takes over.
    detailTiles: { tree: 9, bamboo: 7, low: 6, rock: 7 },
    // Camera distance of the two extra tree layers. Zero leaves them out.
    middleLimit: 29, nearLimit: 22,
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
        fairFog: 1.08,
        ranges: { tuft: 7, flower: 15, groundcover: 6, fronds: 18, fern: 13, rock: 48,
            canopy: 52, lianas: 6, southPalm: 52, strandGrass: 8, bamboo: 28, meadow: 9,
            wrack: 8, bridge: 48, southChest: 30, log: 26, giantLog: 34 },
        detailTiles: { tree: 6, bamboo: 4, low: 4, rock: 5 },
        middleLimit: 0, nearLimit: 0,
        objects: .8,
    },
    medium,
    ultra: {
        ...medium,
        name: 'ultra',
        pixelRatio: 2, pixels: 2600000, scales: [1, .88, .76, .64],
        shadowMap: 2048, shadowReach: 25, shadowDistance: 40,
        casterTiles: 11,
        fairFog: .74,
        ranges: { ...medium.ranges, tuft: 18, flower: 32, groundcover: 13, fronds: 38, fern: 32,
            lianas: 15, strandGrass: 22, bamboo: 46, meadow: 25, wrack: 24,
            turf: 14, monstera: 19, creeper: 20, strew: 13 },
        detailTiles: { tree: 12, bamboo: 9, low: 8, rock: 8 },
        middleLimit: 36, nearLimit: 27,
        ultra: true,
    },
};

export const pickTier = search => tiers[new URLSearchParams(search ?? '').get('quality')] ?? medium;
export const quality = pickTier(globalThis.location?.search);
