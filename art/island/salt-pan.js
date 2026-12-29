import * as T from 'three';
import { both, lash, log, row } from './carpentry.js';
import { mix, tone } from './sculpt.js';

// The shallow clay pan on a low frame of logs in which sea water dries to salt, with water or with salt in it.
const { sin, cos, PI, max, hypot } = Math, TAU = 2 * PI;
const CLAY = 0xc4612f, FRAME = 0x9b6c3c, CORD = 0xb98a50;
const RIM = .80, TOP = .640, LEVEL = .575;

const pan = full => s => {
    // The frame: four stout legs, a beam along each side, its ends lie crosswise over one another.
    const c = .47;
    for (const [x, z] of [[c, c], [c, -c], [-c, -c], [-c, c]]) {
        log(s, [x * 1.10, 0, z * 1.10], [x, .36, z], .088, FRAME, { steps: 2, sides: 9, top: .076, rough: .07 });
        both(e => lash(s, [x, .285, z], [x * .6, 1, e * z * .9], .096, 2, .019, CORD));
    }
    both(e => {
        log(s, [-c - .22, .265, e * c], [c + .22, .265, e * c], .062, 0xa87641, { steps: 3, sides: 9 });
        log(s, [e * c, .345, -c - .22], [e * c, .345, c + .22], .062, FRAME, { steps: 3, sides: 9 });
    });
    const burnt = (x, y, z) => { const a = Math.atan2(x, z); return mix(mix(tone(CLAY, .62), CLAY, .35 + 1.5 * (y - .36)).getHex(), 0xe08a55, .30 * max(0, sin(a * 5 + y * 30) * sin(a * 3 + 1)) + (y > TOP - .012 ? .30 : 0)); };
    s.lathe([[0, .372], [.42, .372], [.56, .395], [.67, .470], [.735, .560], [RIM - .035, .600], [RIM, .618], [RIM + .004, TOP - .012], [RIM - .030, TOP], [RIM - .075, TOP - .010], [RIM - .100, TOP - .045], [.62, .500]], burnt, 'skin', { sides: 34, bump: a => 1 + .007 * sin(a * 5 + 1) + .005 * sin(a * 9) });
    const wide = .690;
    if (!full) {
        // Sea water with the sky in it: thin white clouds on blue, dull where the clay shows through at the edge.
        s.sheet((u, v) => { const a = -u * TAU, r = v * wide; return [r * sin(a), LEVEL, r * cos(a)]; }, 38, 11, (x, y, z) => {
            const q = x * .8 + z * .6, w = z * .8 - x * .6, cloud = max(0, sin(q * 7 + 1.6 * sin(w * 5 + 1)) * .6 + sin(q * 3.1 + w * 9 + 2 * sin(q * 6)) * .5), r = hypot(x, z) / wide;
            return mix(mix(0x5d8fc4, 0xeef2ee, cloud * .85).getHex(), 0x9c7a62, max(0, r - .86) * 4.5);
        }, 'glass');
        return;
    }
    // Coarse salt, heaped a little toward the middle.
    const heap = (x, z) => LEVEL + .012 + .042 * (1 - (hypot(x, z) / wide) ** 2) + .010 * sin(x * 31 + 2 * sin(z * 17)) * sin(z * 29 + x * 7);
    s.sheet((u, v) => { const a = -u * TAU, r = v * wide * (1 + .012 * sin(a * 13)); return [r * sin(a), heap(r * sin(a), r * cos(a)), r * cos(a)]; }, 44, 12, (x, y, z) => mix(0xcfc6bb, 0xffffff, .62 + .5 * sin(x * 37 + z * 11) * sin(z * 41 - x * 9)), 'stone');
    if (s.rough) return;
    row(120, i => {
        const a = i * 2.39996, r = wide * .97 * Math.sqrt((i + .5) / 120), x = r * sin(a), z = r * cos(a), k = .017 + .013 * s.random();
        s.at([x, heap(x, z) + k * .35, z], [i, i * 1.7, i * .6], 1, q => q.ball([0, 0, 0], [k * 1.2, k, k * .9], i % 4 ? 0xfdfbf6 : 0xe6ded4, 'glass', { nu: 4, nv: 3 }));
    });
};
export const pans = { saltPan: pan(false), saltPanFull: pan(true) };
/** The kit has no such model (live.js asks it for one): what a finger touches, in their place. */
export const panModels = () => Object.keys(pans).map(name => {
    const mesh = new T.Mesh(new T.CylinderGeometry(RIM, .55, TOP, 12).translate(0, TOP / 2, 0));
    mesh.name = name;
    return mesh;
});
