import { mix, tone } from './sculpt.js';

// A tree the wind has brought down, as in the 2D pictures: nothing about it is sawn. Below it tore off its roots and is
// hollow, with a ragged pale rim; above, one side of the trunk stayed on longer and stands up as a tall splinter.
// It lies along the x axis on the ground, the hollow end at -x. Angles go round it from the top (0) toward +z.
const { sin, cos, min, max, abs, floor, round, sqrt, PI } = Math, TAU = PI * 2;
const noise = (a, b) => { const n = sin(a * 12.9898 + b * 78.233) * 43758.5453; return n - floor(n); };
const between = (x, a, b) => { const t = max(0, min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
const near = (a, b) => abs(((a - b) % TAU + TAU + PI) % TAU - PI);
const PALE = 0xf6cf8c, WOOD = 0xdc9a4e, RUST = 0x9c5524, DARK = 0x2a150a;

/** `half` of its length without the splinter, `tall` how far that reaches. `bark` four shades, `green` those of the moss,
 *  `patches` of moss [along, angle, long, wide], `ferns` [x, z, size, turn], `stubs` of limbs [along, angle, size], `twig` [along, angle, size]. */
export function fallenTrunk(s, { half = .79, radius = .42, plates = 16, steps = 14, seed = 1, tall = .44, bark, furrow, green, patches, ferns, stubs, twig }) {
    // From afar with fewer plates, not with every second line of the same ones. A quarter turn is always a line.
    const far = s.rough, count = far ? far > 1 ? 4 : 8 : plates, sides = count * 3, rows = far ? far > 1 ? 4 : 6 : steps;
    const sheet = (point, nu, nv, colour, options) => s.sheet(point, nu * (far + 1), nv * (far + 1), colour, 'wood', options);
    const thick = x => radius * (1.02 + .17 * between(-x, half * .45, half * 1.1) - .07 * between(x, 0, half));
    // The splinter curves up and a little to the back.
    const rise = x => { const t = max(0, x - half * .62); return .95 * t * t / (.35 + t); };
    const place = (x, a, r) => {
        const lift = rise(x), y = radius * .98 + .025 * sin(x * 2.3 + seed) + r * cos(a) + lift;
        return [x - .22 * lift, max(y, .10 * r * cos(a) + .015), r * sin(a) - .16 * lift];
    };
    const tooth = (j, k) => (j % 2 ? .30 : 1) * noise(j, seed + k) ** 1.5;
    // A broad slab, higher in its middle, and a shorter one beside it.
    const horn = a => max((1 - between(near(a, 0), .55, 1.25)) * (1 - .45 * near(a, 0)), .42 * (1 - between(near(a, 4.7), .15, .55)));
    const lower = (a, j) => -half - .15 * tooth(j, 3) - .05 * cos(a * 2 + seed);
    const upper = (a, j) => half * .92 + tall * horn(a) * (near(a, 0) < .05 ? 1 : .62 + .40 * noise(j, seed + 9)) + .09 * tooth(j, 5);

    // The bark: long plates, a dark furrow on both sides of each and a crack where the next one begins.
    // The crack runs aslant, and no two neighbours break at the same place: no rows as in a wall.
    const slant = (k, side) => (side > 1 ? 1 : -1) * (noise(k, 7) > .5 ? .09 : -.09), step = 2 * half / rows;
    const plate = (k, x, side) => floor((x + (side ? slant(k, side) : 0) + half) * (1.7 + 1.1 * noise(k, seed + 2)) + noise(k, seed) * 3.7);
    const cracked = (k, x, side) => plate(k, x + step * .5, side) !== plate(k, x - step * .5, side);
    const wave = (k, x) => .05 * sin(x * 4.1 + k * 2.1 + seed) + .06 * sin(x * 1.9 + seed);
    const shell = (j, x) => {
        const k = floor(j / 3) % count, side = j % 3, a = j / sides * TAU;
        return thick(x) * (1 + .03 * sin(a * 2 + x * 3 + seed) + .022 * sin(a * 3 - x * 5)) - (side ? cracked(k, x, side) ? .032 : -.040 * noise(k + 3, plate(k, x, side) + seed) : .050);
    };
    sheet((u, v) => {
        const j = round(u * sides) % sides, a = j / sides * TAU, x = lower(a, j) + (upper(a, j) - lower(a, j)) * v, side = j % 3, k = floor(j / 3) % count;
        const turn = a + (far > 1 ? 0 : [0, -.16, .16][side] * TAU / count) + (v > 0 && v < 1 ? wave(side > 1 ? (k + 1) % count : k, x) * min(1, (1 - abs(2 * v - 1)) * 4) : 0);
        return place(x, turn, v > 0 && v < 1 ? shell(j, x) : thick(x) * (v ? .97 : 1.02));
    }, sides, rows, (x, y, z, u, v) => {
        const j = round(u * sides) % sides, side = j % 3, k = floor(j / 3) % count, own = plate(k, x, side), n = noise(k, own + seed), a = j / sides * TAU;
        const wood = !side ? tone(furrow, far ? 1.3 : 1) : cracked(k, x, side) && !far ? tone(bark[k % 4], .48) : tone(bark[floor(n * 4)], (side > 1 ? .70 : 1.10) + .40 * noise(j, round(x * 9)));
        const moss = cos(a) * .8 + .4 * sin(x * 4.7 + seed) + .3 * sin(a * 3 + x * 5) - (green.much ?? 1);
        return moss > 0 ? mix(wood, green[j % 3], min(.85, moss * 2.4) * (side ? 1 : .6)) : wood;
    }, { flip: true });

    // From afar every second ring of it will do.
    const rings = far ? [0, 1, 3, 5] : [0, 1, 2, 3, 4, 5], ring = v => rings[round(v * (rings.length - 1))];
    // Torn wood from the rim inward: streaks along the fibre, pale at the points and dark in the hollow.
    const streak = (j, i) => .84 + .46 * noise(j, i + seed) - (j % 2 ? .20 : 0);
    sheet((u, v) => {
        const j = round(u * sides) % sides, a = j / sides * TAU, i = ring(v), x = lower(a, j);
        const rough = 1 + .07 * (j % 2 ? 1 : -1) * (i > 0 && i < 5);
        return place([x, x + .03, -half + .06, -half + .20, -half + .42, -half + .60][i], a, thick(x) * [1.02, .85, .76, .68, .52, 0][i] * rough);
    }, sides, rings.length - 1, (x, y, z, u, v) => { const j = round(u * sides) % sides, i = ring(v); return tone([PALE, PALE, 0xc07c38, 0x5e3015, DARK, 0x120804][i], streak(j, min(i, 2))); });
    // The other end broke off across the fibre: a steep wall behind the splinter, down to a floor of stumps.
    const floorAt = half * .80;
    sheet((u, v) => {
        const j = round(u * sides) % sides, a = j / sides * TAU, i = ring(v), x = upper(a, j), deep = (x - floorAt) * (.45 + .3 * noise(j, 6));
        return place([x, x - .03, floorAt + deep, floorAt + .06 * noise(j, 2), floorAt + .05 * noise(j, 8), floorAt][i], a, thick(x) * [.97, .87, .84, .78, .38, 0][i] * (1 + .05 * (j % 2 ? 1 : -1) * (i > 1 && i < 4)));
    }, sides, rings.length - 1, (x, y, z, u, v) => { const j = round(u * sides) % sides, i = ring(v); return tone([PALE, PALE, 0xeab468, RUST, 0x7c4420, 0x7c4420][i], streak(j, i)); }, { flip: true });
    // Splinters stand up from that floor and out of the rim of the hollow. A flat wedge each: three corners at the foot, one point.
    if (!far) for (let i = 0; i < 30; i++) {
        const low = i > 21, a = i * 2.39996 + seed, x = low ? -half + .02 : floorAt - .02, r = radius * (low ? .84 : .80 * sqrt((i + 1) / 22)), long = low ? -.10 - .14 * noise(i, seed) : .10 + .24 * noise(i + 5, seed) + .10 * max(0, cos(a)), wide = .060;
        const at = [place(x, a - wide / r, r), place(x, a + wide / r, r), place(x, a, max(.01, r - .09)), place(x + long, a, r * 1.03)], colour = [PALE, 0xdc9c52, 0xf0bd72, 0xc98842][i % 4];
        for (let k = 0; k < 3; k++) s.sheet((u, v) => v > .5 ? at[3] : at[(k + round(u)) % 3], 1, 1, (p, q, o, u, v) => tone(colour, v > .5 ? 1.05 : .42), 'wood');
    }

    // Moss lies on it in thick patches with a ragged edge.
    patches.forEach(([along, angle, long, wide], n) => {
        const around = far ? far > 1 ? 6 : 8 : 18, rounds = far ? 1 : 3;
        const lump = (j, i) => noise(j + 31 * i, n + seed);
        sheet((u, v) => {
            const j = round(u * around) % around, i = round(v * rounds), b = j / around * TAU, out = v * (.80 + .25 * sin(b * 3 + n * 2) + (i === rounds ? (j % 2 ? .30 : -.12) : .12 * lump(j, i)));
            const x = along + long * out * cos(b), a = angle + wide * out * sin(b);
            return place(x, a, thick(x) + (i < rounds ? (far ? .100 : .030 + .030 * (i ? lump(j, i) : .5)) : far ? -.005 : -.035));
        }, around, rounds, (x, y, z, u, v) => { const j = round(u * around) % around, i = round(v * rounds); return i === rounds ? green[2] : mix(green[1], green[3], i ? 1.7 * lump(j, i) - .3 : .6); });
    });
    // What is left of its limbs, torn off as well.
    for (const [along, angle, size] of stubs) {
        const out = r => place(along + (r - thick(along)) * .35, angle, r), r = thick(along);
        s.tube([out(r - .08), out(r + .10 * size), out(r + .26 * size)], t => .115 * size * (1.25 - .40 * t), (t, u) => tone(bark[round(u * 8) % 4], t > .9 ? .8 : round(u * 8) % 2 ? .55 : 1), 'wood', { sides: 8, steps: 3, cap: false });
        // Torn off slantwise: a ragged pale face.
        const foot = out(r + .22 * size), tip = out(r + .40 * size);
        for (const k of far ? [0] : [0, 1, 2]) { const b = k * 2.1 + angle, w = .045 * size, o = [w * cos(b), w * .5 * sin(b), w * sin(b)]; s.tube([foot.map((v, i) => v + o[i]), tip.map((v, i) => foot[i] + (v - foot[i]) * (1 - .28 * k) + o[i] * 1.2)], t => .056 * size * (far ? 1.5 : 1) * (1 - .85 * t), t => mix(0x8a5f38, 0xe6c08a, t), 'wood', { sides: 5, steps: 1, cap: false }); }
    }
    if (twig) {
        const [along, angle, size] = twig, r = thick(along), [x, y, z] = place(along, angle, r - .04), dry = t => mix(0x5d4634, 0xa58a68, t);
        s.tube([[x, y, z], [x + .02 * size, y + .20 * size, z + .02], [x + .10 * size, y + .46 * size, z + .03], [x + .09 * size, y + .72 * size, z]], [.036 * size, .012 * size], dry, 'wood', { sides: 5, steps: 5 });
        s.tube([[x + .02 * size, y + .20 * size, z + .02], [x - .12 * size, y + .40 * size, z + .06], [x - .20 * size, y + .64 * size, z + .05]], [.028 * size, .010 * size], dry, 'wood', { sides: 5, steps: 3 });
    }
    // Ferns grow at its foot and on its back. One leaf with a notched edge makes a frond.
    ferns.forEach(([x, z, size, turn, high], n) => {
        const foot = high ? place(x, z, thick(x) - .02) : [x, .01, z], many = far ? 3 : 7;
        for (let i = 0; i < many; i++) {
            const a = turn + (high ? i / many * TAU : (i / (many - 1) - .5) * 3.4), long = size * (far ? 1.05 : .8 + .4 * noise(i, n + seed)), colour = green[4 + (i + n) % 2];
            s.leaf(foot, [sin(a), .95, cos(a)], long, long * .21, (p, q, o, u, v) => tone(colour, (u === .5 ? .70 : 1.08) * (.62 + .55 * v)), {
                droop: .62, fold: .35, steps: far ? 5 : 9, shape: t => far ? sin(PI * min(1, t * .9 + .1)) : t > .99 ? 0 : (round(t * 9) % 2 ? 1 : .38) * sqrt(max(0, 1 - t * .92)) * min(1, .3 + t * 5),
            });
        }
    });
}
