// Extra ground cover of the ultra tier (shapes: plant-shapes.js). Everything
// here is scenery on top of the shared map: low, soft or tucked against an
// existing obstacle, so paths, items and the walkable tiles read the same as
// in the other tiers.
// `tile` carries the facts world.js already worked out for its own planting.
export function plantLush(place, random, { x, z, a, r, meadow, forest, sand, open, base, rock, bare, barren }) {
    if (meadow && !rock) {
        for (let i = 0; i < 4; i++) {
            const b = a + i * 1.571 + .5 * random(x + i, z);
            const d = .24 + .18 * random(z, x - i);
            place('turf', x + d * Math.cos(b), z + d * Math.sin(b), .82 + .5 * random(x - i, z + i), b);
        }
    }
    if (forest && !rock) place('strew', x + .2 * Math.cos(a), z + .2 * Math.sin(a), .85 + .4 * r, a);
    if (barren) return;
    if ((base === 'canopy' || base === 'palm') && r > .34) {
        place('monstera', x + .36 * Math.cos(a + 2.2), z + .36 * Math.sin(a + 2.2), .78 + .42 * r, a + 2.2);
    } else if (rock && r > .58) {
        place('monstera', x + .36 * Math.cos(a), z + .36 * Math.sin(a), .6 + .35 * r, a);
    }
    if (sand && open && bare && r > .945) place('creeper', x + .3 * Math.cos(a), z + .3 * Math.sin(a), .8 + 8 * (r - .945), a);
}
