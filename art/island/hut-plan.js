// The plans of the rooms he can walk in (HutRoom.java), in world units around the middle of the
// floor: the hut has 7 by 5 cells of half a tile, the tent 3 by 4. North is -z.
// Walls are numbered 0 north, 1 east, 2 south, 3 west.
const { abs, hypot } = Math;
export const CELL = 1.28, ROW = .29;
export const outward = wall => [[0, -1], [1, 0], [0, 1], [-1, 0]][wall];
// `turn` says where the back of a thing looks, numbered like the walls.
export const turned = turn => -turn * Math.PI / 2;

function plan(wide, deep, more) {
    const halfX = wide * CELL / 2, halfZ = deep * CELL / 2, p = { wide, deep, halfX, halfZ, wallX: halfX, wallZ: halfZ, reachX: halfX, reachZ: halfZ, ...more };
    p.middle = (col, row) => [(col + .5) * CELL - halfX, (row + .5) * CELL - halfZ];
    // Middle of an opening in the room.
    p.placeOf = ({ wall, along, low, high }) => {
        const [x, z] = outward(wall);
        return [x ? x * p.wallX : along, (low + high) / 2, z ? z * p.wallZ : along];
    };
    // How far a point is outside of a wall, level.
    p.beyond = (wall, x, y, z) => wall === 0 ? -z - p.wallZ : wall === 2 ? z - p.wallZ : (wall === 1 ? x : -x) - p.sideAt(y);
    return p;
}
// The faces of the space in it, looking out: [x, y, z, distance, wall or -1].
const ends = z => [[0, 0, -1, z, 0], [0, 0, 1, z, 2], [0, -1, 0, 0, -1]];

// ---- the hut ----------------------------------------------------------------------
export const WALL = 2.92, RIDGE = 4.62, FALL = .52;
export const roofAt = z => RIDGE - FALL * abs(z);
const lean = hypot(1, FALL);
export const hut = plan(7, 5, { name: 'hut', top: WALL, ridge: RIDGE, sideAt: () => 7 * CELL / 2, beside: [.75, 1.15], far: [4.4, 4.3], chest: [6, 0, 0] });
// Openings: the wall they are in, the middle along that wall in x or z, half the width, the
// heights. The first is the door.
const hole = (wall, along) => ({ wall, along, half: .53, low: 3 * ROW, high: 8 * ROW });
hut.openings = [{ wall: 2, along: hut.middle(3, 4)[0], half: .56, low: 0, high: 8 * ROW, door: true },
    hole(0, hut.middle(2, 0)[0]), hole(1, hut.middle(6, 2)[1]), hole(2, hut.middle(1, 4)[0]), hole(2, hut.middle(5, 4)[0]), hole(3, hut.middle(0, 2)[1])];
hut.faces = [...ends(hut.wallZ), [1, 0, 0, hut.wallX, 1], [-1, 0, 0, hut.wallX, 3], ...[-1, 1].map(e => [0, 1 / lean, e * FALL / lean, (RIDGE - .3) / lean, -1])];

// ---- the tent ---------------------------------------------------------------------
// The canvas on the east side, from the ground to the ridge: [x, y].
export const SLOPE = [[2.62, 0], [2.42, .90], [2.10, 1.85], [1.28, 2.86], [0, 3.92]];
export function slopeAt(y) {
    let i = 1;
    while (i < SLOPE.length - 1 && SLOPE[i][1] < y) i++;
    const [[x0, y0], [x1, y1]] = [SLOPE[i - 1], SLOPE[i]];
    return Math.max(0, x0 + (x1 - x0) * (y - y0) / (y1 - y0));
}
export const tent = plan(3, 4, { name: 'tent', tent: true, wallX: 2.42, wallZ: 2.74, reachX: 2.62, reachZ: 2.80, top: 2.92, ridge: SLOPE.at(-1)[1], sideAt: slopeAt, beside: [.62, .78], far: [4.2, 4.1] });
tent.openings = [{ wall: 2, along: 0, half: .60, low: 0, high: 2.44, door: true }, { wall: 0, along: 0, half: .40, low: .82, high: 2.16, eye: 1.52 }];
tent.faces = [...ends(tent.wallZ), ...SLOPE.slice(1).flatMap(([x, y], i) => {
    const [p, q] = SLOPE[i], l = hypot(y - q, p - x), nx = (y - q) / l, ny = (p - x) / l;
    return [[nx, ny, 0, nx * x + ny * y, 1], [-nx, ny, 0, nx * x + ny * y, 3]];
})];
export const planOf = room => room.tent ? tent : hut;
