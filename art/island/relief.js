// The lie of the land. The shared map holds no heights, but its ground types and
// cliff tiles tell the hills from the plains, as on the map screen (ReliefMap.java).
// Scenery only: paths, obstacles and taps stay on the same tiles as in the 2D view.
const wet = new Set([5, 6, 12, 13, 14]);
// World units above the shore for each ground type. Robinson is about 1.8 tall.
const rises = [.55, 1.3, 3.5, 2.4, 0, 0, 0, 7.2, .7, 2, 5.2, 3, 0, 0, 0, 6.2];
// The most a path climbs from one tile to the next, a trunk or bush spans, a cliff drops.
const beach = .26, path = .66, thicket = 1.3, cliff = 4.6;
const DIAGONAL = Math.SQRT2;

// Slow swells between .72 and 1.28, so that one kind of ground is no flat shelf.
const swell = (x, z) => 1 + .17 * Math.sin(x * .23 + 1.7 * Math.sin(z * .11)) + .11 * Math.sin(z * .31 - x * .13 + 2);

// One height per tile. Every tile rises toward its type, but never faster above
// its neighbours than the ground between them allows: paths become slopes that
// can be walked, cliff tiles become walls, and every shore stays where it was.
export function relief({ area, size, cells }) {
    const rise = new Float32Array(size * size), step = new Float32Array(size * size);
    // The tidal crossing of the cove must stay level with the sea.
    const low = t => wet.has(t) || t === 4 || (area === 'cove' && t === 8);
    const sheer = ([t, plant, rock]) => !!rock && !plant;
    for (let i = 0; i < cells.length; i++) {
        const [t, plant] = cells[i], x = i % size, z = (i - x) / size;
        step[i] = sheer(cells[i]) ? cliff : plant && !low(t) ? thicket : t === 0 || t === 8 || low(t) ? beach : path;
        let level = low(t) || cells[i][4] ? 0 : rises[t] * swell(x, z);
        // Level ground around the water, where rafts land and footbridges end.
        if (level && !sheer(cells[i])) for (let b = Math.max(0, z - 1); b <= Math.min(size - 1, z + 1); b++)
            for (let a = Math.max(0, x - 1); a <= Math.min(size - 1, x + 1); a++) {
                const near = cells[b * size + a];
                if ((low(near[0]) && !sheer(near)) || near[4]) level = 0;
            }
        rise[i] = level;
    }
    const lower = (i, k, far) => {
        const most = rise[k] + (step[i] + step[k]) / 2 * far;
        if (rise[i] <= most) return false;
        rise[i] = most;
        return true;
    };
    // Sweep to and fro until nothing is too steep any more.
    function settle() {
        for (let changed = true, turn = 0; changed && turn < 64; turn++) {
            changed = false;
            for (let n = 0; n < rise.length; n++) {
                const i = turn & 1 ? rise.length - 1 - n : n, x = i % size;
                if (!rise[i]) continue;
                const west = x > 0, east = x < size - 1;
                for (let row = i - size; row <= i + size; row += size) {
                    if (row < 0 || row >= rise.length) continue;
                    const far = row === i ? 1 : DIAGONAL;
                    if (row !== i) changed = lower(i, row, 1) || changed;
                    if (west) changed = lower(i, row - 1, far) || changed;
                    if (east) changed = lower(i, row + 1, far) || changed;
                }
            }
        }
    }
    settle();
    // Round off the creases between slopes, but not the edges of the cliffs.
    for (let pass = 0; pass < 2; pass++) {
        const before = rise.slice();
        for (let i = 0; i < rise.length; i++) {
            if (!before[i] || step[i] === cliff) continue;
            const x = i % size;
            let sum = before[i] * 2, weight = 2;
            for (const k of [x > 0 ? i - 1 : -1, x < size - 1 ? i + 1 : -1, i - size, i + size]) {
                if (k < 0 || k >= rise.length || step[k] === cliff) continue;
                sum += before[k];
                weight++;
            }
            rise[i] = sum / weight;
        }
    }
    settle();
    return rise;
}

// How the ground leans at a tile position: the rise per world unit along x and z.
export function slopeAt(height, x, z, tile, reach = .3) {
    if (height(x, z) < .1) return [0, 0];
    const run = 2 * reach * tile;
    return [(height(x + reach, z) - height(x - reach, z)) / run, (height(x, z + reach) - height(x, z - reach)) / run];
}

// Lay a model on the slope below it, whichever way it faces.
export function layOn(model, [alongX, alongZ]) {
    const { rotation } = model, sin = Math.sin(rotation.y), cos = Math.cos(rotation.y);
    const lean = v => Math.atan(Math.max(-.32, Math.min(.32, v)));
    rotation.order = 'YXZ';
    rotation.x = -lean(sin * alongX + cos * alongZ);
    rotation.z = lean(cos * alongX - sin * alongZ);
}
