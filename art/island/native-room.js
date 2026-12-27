import * as T from 'three';
import { outward } from './hut-plan.js';
import { glow } from './hut-light.js';

// The inside of the hut and the tent for the native engine (native.js). What the shaders of
// hut-light.js know from the plan of the room is worked out here for every point: how much of
// the sky it sees.

const { abs, max, min } = Math, smoothstep = (a, b, x) => { const t = max(0, min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const openings = new Map();
export function skySeen({ openings: list, placeOf, wallX, wallZ, tent, name }, x, y, z, nx, ny, nz) {
    if (!openings.has(name)) openings.set(name, list.map(o => [...placeOf(o), 2 * o.half * (o.high - o.low), ...outward(o.wall)]));
    let open = 0;
    for (const [ax, ay, az, size, ox, oz] of openings.get(name)) {
        let a = ax - x, b = ay - y, c = az - z;
        const d2 = a * a + b * b + c * c, s = 1 / Math.sqrt(d2 + .01);
        a *= s; b *= s; c *= s;
        open += size * (.34 + .66 * max(0, nx * a + ny * b + nz * c)) * abs(a * ox + c * oz) / (d2 + 1.1);
    }
    const wide = wallX - abs(x), deep = wallZ - abs(z);
    const corner = smoothstep(-.1, .9, max(min(wide, deep), y)) * smoothstep(-.1, .8, max(wide, deep));
    return tent ? (1.55 + 1.25 * open / (1 + .4 * open)) * (.66 + .34 * corner)
        : (1 + 1.9 * open / (1 + .4 * open)) * (.6 + .4 * corner) * (1 - .18 * smoothstep(2.7, 4.5, y));
}

/** Only the points that are drawn: the walls are many ranges of one shape. */
export function trimmed(geometry) {
    const { index, drawRange: { start, count } } = geometry, end = min(index.count, start + count), known = new Map(), kept = [], corners = [];
    for (let i = start; i < end; i++) {
        const v = index.getX(i);
        if (!known.has(v)) { known.set(v, kept.length); kept.push(v); }
        corners.push(known.get(v));
    }
    const made = new T.BufferGeometry().setIndex(corners);
    for (const [name, { itemSize, array }] of Object.entries(geometry.attributes)) {
        const own = new Float32Array(itemSize * kept.length);
        kept.forEach((v, i) => { for (let e = 0; e < itemSize; e++) own[itemSize * i + e] = array[itemSize * v + e]; });
        made.setAttribute(name, new T.BufferAttribute(own, itemSize));
    }
    return made;
}

/** What it is made of, as bits of a model (Island.h): 256 painted as a room, 512 the tent, 1024 cloth that lets the sun through, 2048 without the sun, 4096 seen from one side. */
// 65536 a cave (cave-room.js), and with 512 what lies in it.
export const roomBits = ({ userData: { inside, cave }, side }) => cave ? 256 + 65536 + (cave === 2 ? 512 : 0) + (side === T.FrontSide ? 4096 : 0) : inside
    ? 256 + (inside.plan.tent ? 512 : 0) + (inside.plan.tent && inside.canvas ? 1024 : 0) + (inside.canvas === 'more' ? 2048 : 0) + (side === T.FrontSide ? 4096 : 0) : 0;

const zero = [0, 0, 0];
/** Whether he is inside, what shines there, how he looks, what the openings show, and once which plants stand in its way. */
export function roomWriter() {
    let told;
    return (out, room, world) => {
        out.int(!room ? 0 : room.above ? 2 : 1);
        if (!room) { told = undefined; return; }
        const { at, tint, seen, spot, hide } = room, place = v => [v.x + at.x, v.y + at.y, v.z + at.z];
        out.real(...glow.sky.value.toArray(), glow.lamp.value, ...place(glow.lampAt.value), glow.hand.value, ...place(glow.handAt.value), ...tint.toArray(), seen, ...spot?.toArray() ?? zero, glow.gap.value);
        const planes = room.above ? [] : hide.planes();
        out.int(planes.length / 12);
        out.put(Float32Array.from(planes));
        if (told === hide) { out.int(-1); return; }
        told = hide;
        const blocked = [];
        for (const [name, list] of world.instances) for (const item of list) {
            const { elements } = item.matrix;
            if (hide.room.blocked(name, item, elements[5])) blocked.push(elements[12], elements[14]);
        }
        out.int(blocked.length / 2);
        out.put(Float32Array.from(blocked));
    };
}
