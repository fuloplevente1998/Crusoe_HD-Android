// The plan of the hut from the inside (HutRoom.java): 7 by 5 cells of half a tile, in world
// units around the middle of the room, the floor at 0. North is -z.
export const CELL = 1.28, WIDE = 7, DEEP = 5, HALF_X = WIDE * CELL / 2, HALF_Z = DEEP * CELL / 2;
export const WALL = 2.92, RIDGE = 4.62, FALL = .52, ROW = .29;
export const roofAt = z => RIDGE - FALL * Math.abs(z);
export const middle = (col, row) => [(col + .5) * CELL - HALF_X, (row + .5) * CELL - HALF_Z];
// Openings: the wall they are in (0 north, 1 east, 2 south, 3 west), the middle along that wall
// in x or z, half the width, the heights. The first is the door.
const [door] = middle(3, 4), hole = (wall, along) => ({ wall, along, half: .53, low: 3 * ROW, high: 8 * ROW });
export const openings = [{ wall: 2, along: door, half: .56, low: 0, high: 8 * ROW },
    hole(0, middle(2, 0)[0]), hole(1, middle(6, 2)[1]), hole(2, middle(1, 4)[0]), hole(2, middle(5, 4)[0]), hole(3, middle(0, 2)[1])];
export const outward = wall => [[0, -1], [1, 0], [0, 1], [-1, 0]][wall];
// Middle of an opening in the room.
export function placeOf({ wall, along, low, high }) {
    const [x, z] = outward(wall);
    return [x ? x * HALF_X : along, (low + high) / 2, z ? z * HALF_Z : along];
}
// `turn` says where the back of a thing looks: 0 north, 1 east, 2 south, 3 west.
export const turned = turn => -turn * Math.PI / 2;
export const CHEST = [6, 0, 0];
