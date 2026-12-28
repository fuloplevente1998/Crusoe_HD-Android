// What grows where. Scenery only: every plant still stands on an obstacle of
// the shared map, so paths, wood and items are the same as in the 2D view.
// Each list holds [tree, upper bound of a random number between 0 and 1].
const biomes = {
    // Open sand and the tidal flats.
    coast: { trees: [['treeAlmond', .45], ['treePandanus', .85], ['treeRavenala', 1]], low: { fern: 'strandGrass' } },
    // The bay around the first camp.
    bay: { trees: [['treeAlmond', .32], ['treeRain', .55], ['treeBanana', .72], ['treeTall', .88], ['treeFern', 1]], wet: true },
    jungle: { trees: [['treeFern', .3], ['treeTall', .58], ['treeBanana', .78], ['treeRavenala', .9], ['treeAlmond', 1]], wet: true, soil: [.80, .95, .95] },
    // Stilt roots and fans on the islets of the lake.
    swamp: { trees: [['treePandanus', .42], ['treeRavenala', .68], ['treeFern', .84], ['treeBanana', 1]], wet: true, soil: [.84, .97, 1] },
    // Wide crowns over grass.
    grove: { trees: [['treeRain', .72], ['treeSlim', .9], ['treeFlame', 1]], low: { fronds: 'strandGrass', fern: 'flower' }, soil: [1.10, 1.02, .82] },
    woods: { trees: [['treeRain', .42], ['treeAlmond', .74], ['treeSlim', 1]], low: { fronds: 'fern' } },
    highland: { trees: [['treeSlim', .6], ['treeFern', .86], ['treeRain', 1]], low: { fronds: 'fern', flower: 'fern' }, soil: [.92, .96, .95] },
    // Flame trees on the south-eastern island.
    bloom: { trees: [['treeFlame', .46], ['treeRain', .66], ['treeAlmond', .86], ['treeRavenala', 1]], low: { fern: 'flower' }, soil: [1, 1.04, .88] },
};
// Centre and reach of each region in tiles.
const regions = {
    island: [['jungle', 48, 54, 30, 20], ['woods', 36, 22, 20, 17], ['highland', 138, 30, 44, 30], ['swamp', 133, 84, 42, 30],
        ['grove', 76, 118, 23, 46], ['woods', 42, 92, 21, 20], ['bay', 33, 137, 26, 26], ['bloom', 148, 148, 34, 36], ['woods', 80, 22, 24, 22]],
    fog: [['highland', 20, 20, 30, 30]],
    reef: [['grove', 16, 16, 30, 30]],
    cove: [['coast', 12, 12, 30, 30]],
};
const sandy = new Set([0, 4, 8]);

export function regionAt(area, x, z) {
    // Bend the borders so that no forest ends along a straight line.
    const u = x + 3 * Math.sin(z * .31) + 1.5 * Math.sin(x * .7 + z), v = z + 3 * Math.sin(x * .27) + 1.5 * Math.cos(z * .8 - x);
    let best, least = Infinity;
    for (const [name, cx, cz, rx, rz] of regions[area] ?? regions.cove) {
        const d = ((u - cx) / rx) ** 2 + ((v - cz) / rz) ** 2;
        if (d < least) [best, least] = [name, d];
    }
    return biomes[best];
}
export const biomeAt = (area, x, z, terrain) => sandy.has(terrain) ? biomes.coast : regionAt(area, x, z);
export const treeIn = (biome, chance) => biome.trees.find(([, limit]) => chance <= limit)[0];
export { biomes };
