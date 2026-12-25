import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { Sculpt } from './sculpt.js';

// A room in two pieces: the floor with the roof over it, and the walls around it. The camera
// may stand outside of one wall or of two that meet, and those are left out then. So the walls
// lie one after the other in the index, twice around: what remains is always one stretch of it.
export function roomShell(name, seed, { side, corner = () => {}, floor, roof, proxy }) {
    const s = new Sculpt(seed), w = new Sculpt(seed + 1), bare = new Sculpt(1, 1), marks = [0];
    floor(s);
    const below = s.index.length;
    roof(s);
    proxy(bare);
    const core = withShade(crafted(s.geometry(), name), crafted(bare.geometry(), name));
    // Up to here without the roof: the camera is above it on its way to the map view.
    core.userData.open = below;
    core.userData.full = core.drawRange.count;
    for (let i = 0; i < 4; i++) for (const part of [side, corner]) { part(w, i); marks.push(w.index.length); }
    const around = w.index.length;
    w.index = w.index.concat(w.index);
    const walls = crafted(w.geometry(), name + ' walls');
    walls.userData.marks = marks;
    walls.setDrawRange(0, around);
    return { core, walls };
}
// `out` says of each wall whether it is left out.
export function leaveOut({ userData: { marks }, drawRange }, out) {
    const around = marks[8], at = i => marks[i % 8] + (i >= 8 ? around : 0), last = out.findIndex((gone, i) => gone && !out[(i + 1) % 4]);
    if (last < 0) { drawRange.start = 0; drawRange.count = out[0] ? 0 : around; return; }
    let n = 0;
    while (!out[(last + 1 + n) % 4]) n++;
    drawRange.start = at(2 * last + 2);
    drawRange.count = at(2 * last + 1 + 2 * n) - drawRange.start;
}
