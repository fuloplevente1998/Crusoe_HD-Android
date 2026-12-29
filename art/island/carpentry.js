import * as T from 'three';
import { mix, smooth, tone } from './sculpt.js';

// Joinery shared by the camp and the ships: logs, lashings, cushions, cloth.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;
export const WOOD = 0x9a5f36, DARK = 0x6a3f26, OAK = 0xc98a4c, PALE = 0xe2b47a, ROPE = 0xd8ae70, LINEN = 0xf3e6c8, TEAL = 0x23877f, RED = 0xc2432c, IRON = 0x4a555f, BRASS = 0xe3a93a, STONE = 0x918b84;
export const both = draw => { for (const e of [-1, 1]) draw(e); };
export const row = (n, draw) => { for (let i = 0; i < n; i++) draw(i, n > 1 ? i / (n - 1) : .5); };

// Turn that points the local y axis from one place to another.
export function aim(from, to) {
    const d = new T.Vector3(...to).sub(new T.Vector3(...from)), length = d.length();
    const e = new T.Euler().setFromQuaternion(new T.Quaternion().setFromUnitVectors(T.Object3D.DEFAULT_UP, d.normalize()));
    return { turn: [e.x, e.y, e.z], length };
}
// A round timber with sawn ends that show their rings.
export function log(s, from, to, r, colour = WOOD, { sides = 10, steps = 2, top = r, rough = .045, ends = true, kind = 'wood' } = {}) {
    const { turn, length } = aim(from, to), seed = s.random() * 9;
    return s.at(from, turn, 1, b => {
        const bump = (a, y) => 1 + rough * (sin(a * 2 + seed + y * 3) + .7 * sin(a * 3 - y * 6 + seed * 2));
        const at = t => [r + (top - r) * t, .02 * r + (length - .04 * r) * t];
        b.lathe([[r * .90, 0], ...Array.from({ length: steps + 1 }, (_, i) => at(i / steps)), [top * .90, length]], (x, y, z) => mix(colour, tone(colour, .74), .5 + .5 * sin(Math.atan2(x, z) * 3 + y * 5 + seed)), kind, { sides, bump });
        if (!ends) return;
        const rings = (x, y, z, u, v) => Math.round(v * 3) % 2 ? tone(PALE, .80) : PALE;
        b.lathe([0, .34, .62, .90].map(q => [q * r, 0]), rings, 'skin', { sides, bump });
        b.lathe([.90, .62, .34, 0].map(q => [q * top, length]), rings, 'skin', { sides, bump });
    });
}
// A branch or a thin trunk as it grew: never quite straight, thicker at one end, with knots.
export function branch(s, from, to, r, colour = WOOD, { sides = 8, steps = 8, bend = .03, taper = .86, ends = false, kind = 'bark' } = {}) {
    const a = new T.Vector3(...from), d = new T.Vector3(...to).sub(a), seed = s.random() * 9, side = new T.Vector3(abs(d.y) > abs(d.x) + abs(d.z) ? 1 : 0, abs(d.y) > abs(d.x) + abs(d.z) ? 0 : 1, 0).cross(d).normalize(), up = side.clone().cross(d).normalize();
    const path = Array.from({ length: 5 }, (_, i) => { const t = i / 4, off = i % 4 ? bend : 0; return a.clone().addScaledVector(d, t).addScaledVector(side, off * sin(seed * 3 + i * 2.1)).addScaledVector(up, off * cos(seed * 5 + i * 1.7)).toArray(); });
    return s.tube(path, [r, r * taper], (t, u) => mix(colour, tone(colour, .62), .5 + .5 * sin(u * 13 + t * 9 + seed)), kind, { sides, steps, cap: ends, bump: (t, u) => 1 + .07 * sin(u * 2 + seed + t * 5) + .06 * sin(u * 3 - t * 17) + .16 * max(0, sin(t * 11 + seed * 2)) ** 8 * max(0, cos(u - seed)) });
}
// Turns of cord around a timber, across the line from `at` along `dir`.
export function lash(s, at, dir, r, turns = 3, thick = .018, colour = ROPE) {
    const { turn } = aim([0, 0, 0], dir);
    return s.at(at, turn, 1, c => c.at([0, -turns * thick * .85, 0], null, 1, q => q.coil(r + thick * .6, thick, turns, colour, 'straw', { steps: 9, wobble: .02 })));
}
export const cord = (s, path, r = .015, colour = ROPE) => s.tube(path, r, colour, 'straw', { sides: 5, steps: path.length > 2 ? path.length * 4 : 1 });
// Boards vary a little in tone and lie.
export const board = (s, at, size, colour = OAK, turn) => s.at(at, turn ?? [0, (s.random() - .5) * .014, 0], 1, b => b.box([0, 0, 0], size, tone(colour, .86 + .24 * s.random()), 'wood', { worn: .22 }));
// Thin laths, where nobody sees whether their edges are worn: a ninth of the triangles.
export const plain = (s, draw) => { const { rough } = s; s.rough = Math.max(1, rough); draw(s); s.rough = rough; };
// A stuffed pillow, mattress or sack.
export function cushion(s, at, [w, h, d], colour, kind = 'cloth', { power = 3.2, turn, bump = () => 0, nu = 26, nv = 12 } = {}) {
    return s.at(at, turn, 1, c => c.sheet((u, v) => {
        const a = (u % 1) * TAU, b = v * PI, round = (q, p) => Math.sign(q) * abs(q) ** (2 / p);
        const ring = max(0, sin(b)) ** (2 / 2.4), x = round(sin(a), power) * ring, z = round(cos(a), power) * ring;
        return v === 0 || v === 1 ? [0, h / 2 * (v ? -1 : 1), 0] : [x * w / 2, round(cos(b), 2.4) * h / 2 + bump(x, z), z * d / 2];
    }, nu, nv, colour, kind, { flip: true }));
}
export const stone = (s, at, r, colour = STONE, detail = [12, 8]) => {
    const seed = s.random() * 20, size = Array.isArray(r) ? r : [r, r * .8, r];
    return s.ball(at, size, (x, y, z) => mix(tone(colour, .70), tone(colour, 1.12), .55 + .45 * y + .12 * sin(x * 7 + seed)), 'stone', { nu: detail[0], nv: detail[1], bump: (x, y, z) => 1 + .10 * sin(x * 3.1 + seed) * sin(z * 2.7 + seed * 2) + .07 * sin(y * 5 + x * 4 + seed) });
};
// Glowing coals on ash.
export function embers(s, r, n = 12, y = .05) {
    s.lathe([[r * 1.12, 0], [r, y * .7], [r * .6, y], [0, y * 1.15]], (x, h, z) => mix(0x3a302c, 0x8a7d74, .5 + .5 * sin(x * 21) * sin(z * 17)), 'stone', { sides: 20, bump: a => 1 + .08 * sin(a * 4 + 1) });
    row(n, i => { const a = i * 2.4, q = r * .82 * Math.sqrt((i + .5) / n); s.ball([q * sin(a), y * 1.1, q * cos(a)], [.055, .034, .046], i % 3 ? 0xff6a1c : 0xffc23c, i % 3 ? 'skin' : 'glass', { nu: 7, nv: 5, bump: (x, u, z) => 1 + .12 * sin(x * 5 + i) }); });
}
export function lantern(s, at, scale = 1, glass = (x, y) => mix(0xffb53a, 0xfff0b0, 1 - abs(y) * 9)) {
    s.at(at, null, scale, l => {
        l.lathe([[0, -.16], [.092, -.16], [.098, -.13], [.075, -.10]], IRON, 'iron', { sides: 14 });
        l.lathe([[.068, -.105], [.088, -.03], [.088, .05], [.064, .11]], glass, 'glass', { sides: 14 });
        l.lathe([[.098, .105], [.090, .13], [.045, .17], [.03, .20], [0, .205]], IRON, 'iron', { sides: 14 });
        row(4, i => { const a = i / 4 * TAU + .4; l.tube([[.084 * sin(a), -.12, .084 * cos(a)], [.098 * sin(a), 0, .098 * cos(a)], [.084 * sin(a), .12, .084 * cos(a)]], .009, IRON, 'iron', { sides: 4, steps: 4 }); });
        l.tube(smooth([[-.075, .11, 0], [-.07, .23, 0], [0, .29, 0], [.07, .23, 0], [.075, .11, 0]], 9), .008, IRON, 'iron', { sides: 4, steps: 10 });
    });
}
// Eight-pointed compass star on the local xy plane.
export function star(s, r, light = 0xf6e3b0, shade = BRASS) {
    row(8, i => {
        const a = i / 8 * TAU, l = r * (i % 2 ? .62 : 1), w = r * .17;
        const p = (q, x) => [q * sin(a) + x * cos(a), q * cos(a) - x * sin(a)];
        both(e => s.plate([[0, 0], p(l, 0), p(r * .30, e * w)], .014, e > 0 ? light : shade, 'brass', { bevel: .1 }));
    });
}
