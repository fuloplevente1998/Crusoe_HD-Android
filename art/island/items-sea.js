import { mix, smooth, tone } from './sculpt.js';

// Fish and what the tide leaves behind.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI } = Math;

// Nose at +x. `tall` and `wide` are the half height and width at the belly.
const fish = ({ tall = .25, wide = .14, back, side, belly, fin, mark, tail = 'fork', spines, nose = .5, lift = 0 }) => s => s.at([0, .16 + wide, 0], [-1.0, 0, .05], 1, f => {
    const size = t => sin(PI * t ** nose * .905) ** .8 * (1 - .30 * t) + .012;
    const paint = (x, y, z) => {
        const q = y / tall, base = q > .1 ? mix(side, back, (q - .1) * 2.1) : mix(side, belly, (.1 - q) * 1.7), hex = base.getHex();
        return mark?.(x, q, z, hex) ?? hex;
    };
    const at = (u, v) => {
        const t = v ** 1.7, r = v === 0 ? 0 : size(t), a = u % 1 * TAU, x = .52 - .98 * t;
        return [x, tall * r * cos(a) + lift * (1 - t) * .1, wide * r * sin(a) * (1 + .16 * cos(a) * -1)];
    };
    f.sheet(at, 18, 20, paint, 'scales', { flip: true });
    // Fins: thin rays, brighter at the rim.
    const web = (line, root) => f.plate(line, .022, (x, y) => mix(tone(fin, .8), fin, Math.hypot(x - root[0], y - root[1]) * 3.2 + .16 * sin((x + y) * 60)), 'leaf', { bevel: .3 });
    const r = tall * size(.98), T0 = -.44;
    if (tail === 'fan') web(smooth([[T0, r * .8], [-.62, .20], [-.88, .34], [-.98, .18], [-.90, 0], [-1.0, -.16], [-.86, -.33], [-.62, -.18], [T0, -r * .8]], 22), [T0, 0]);
    else if (tail === 'round') web(smooth([[T0, r * .8], [-.58, .14], [-.72, .15], [-.76, 0], [-.72, -.15], [-.58, -.14], [T0, -r * .8]], 16), [T0, 0]);
    else web([[T0, r * .8], [-.56, .10], [-.70, .23], [-.80, .27], [-.72, .10], [-.66, 0], [-.72, -.10], [-.80, -.27], [-.70, -.23], [-.56, -.10], [T0, -r * .8]], [T0, 0]);
    if (!spines) {
        const top = t => tall * size(t) * .93;
        web(smooth([[.52 - .98 * .30, top(.30)], [.12, top(.38) + .11], [-.02, top(.52) + .125], [-.18, top(.68) + .08], [-.27, top(.78) + .06], [-.24, top(.78)], [0, top(.5) - .03]], 18), [0, tall * .5]);
        web(smooth([[-.02, -top(.55)], [-.12, -top(.6) - .09], [-.26, -top(.74) - .07], [-.25, -top(.78)], [-.1, -top(.6) + .03]], 12), [-.1, -tall * .5]);
    }
    for (const z of [1, -1]) {
        f.at([.16, -.02, z * wide * .97], [0, z * .5, 0], 1, p => p.leaf([0, 0, 0], [-1, -.35, z * .5], .20, .062, fin, { droop: .15, steps: 4, twist: PI / 2 }));
        const ex = .335, ey = tall * .24, ez = z * wide * size(.19) * .90;
        f.ball([ex, ey, ez], [.050, .050, .026], 0xfff7e0, 'glass', { nu: 10, nv: 7 });
        f.ball([ex + .006, ey, ez + z * .016], [.030, .030, .017], 0x14161c, 'glass', { nu: 9, nv: 6 });
        // The edge of the gill cover, and the mouth.
        f.tube(Array.from({ length: 6 }, (_, i) => { const a = .55 + 2.0 * i / 5, q = size(.31); return [.215 - .05 * sin(a), tall * q * cos(a) * .97, z * wide * q * sin(a) * 1.02]; }), .010, tone(side, .55), 'scales', { sides: 5, steps: 7 });
        f.tube([[.515, -.012, z * .012], [.465, -.040, z * wide * .42]], .010, tone(side, .4), 'scales', { sides: 5, steps: 2 });
    }
    if (spines) for (let i = 0; i < 70; i++) {
        const y = 1 - 2 * (i + .5) / 70, a = i * 2.39996, q = Math.sqrt(1 - y * y), t = .5 - y * .38, k = size(t);
        const p = [.52 - .98 * t, tall * k * cos(a), wide * k * sin(a)], d = [y * .6, cos(a), sin(a)];
        f.tube([p, p.map((v, j) => v + d[j] * .075)], [.013, .002], spines, 'shell', { sides: 4, steps: 1, cap: false });
    }
});

// A tube that winds around an axis and grows: every snail of the beach.
const snail = ({ turns = 3, grow = 2.1, rise = .5, start = .035, colour, lip, spikes, flat = 1, open = 0xf3c9a4, sides = 12, rows = 13 }) => s => {
    const end = turns * TAU, k = Math.log(grow) / TAU, path = [], size = [];
    const n = Math.round(turns * rows);
    const at = a => { const r = start * Math.exp(k * a); return { r, p: [r * .98 * sin(a), -rise * r * 2.4, r * .98 * cos(a)] }; };
    for (let i = 0; i <= n; i++) { const { r, p } = at(end * i / n); path.push(p); size.push(r * .80); }
    const R = at(end).r;
    s.at([0, 0, 0], [PI / 2 - .30, 0, 0], 1 / R, shell => {
        const steps = n, pick = v => size[Math.min(n, Math.round(v * n))];
        // The rings follow the points themselves, so the whorls keep touching.
        const frame = i => { const a = end * i / n; return [[sin(a), 0, cos(a)], [0, 1, 0]]; };
        shell.sheet((u, v) => {
            const i = Math.round(v * steps), a = u % 1 * TAU, r = i ? pick(v) : 0, [out, up] = frame(i), ridge = spikes && i % spikes === 0 ? 1 + .55 * max(0, cos(a - .7)) ** 4 : 1;
            return path[i].map((c, j) => c + r * ridge * (cos(a) * out[j] + sin(a) * up[j] * flat));
        }, sides, steps, (x, y, z, u, v) => colour(v * turns, u, v), 'shell', { flip: true, grain: (u, v) => [v * turns * 1.6, u * .8, 0] });
        // The mouth: a rolled lip around a shaded opening.
        const [c, r, [out]] = [path[n], size[n], frame(n)], forward = [cos(end), 0, -sin(end)];
        const rim = (q, w, d) => c.map((v, j) => v + r * w * (cos(q) * out[j] + (j === 1 ? sin(q) * flat : 0)) + forward[j] * d * r);
        shell.sheet((u, v) => { const q = u % 1 * TAU, flare = lip ? lip * max(0, cos(q + .5)) ** .6 : 0; const [w, d] = [[1, 0], [1.09 + flare * .6, .05], [1.12 + flare, .10], [.95 + flare * .6, .08], [.78, -.10], [.40, -.45], [0, -.6]][Math.round(v * 6)]; return rim(q, w, d); },
            18, 6, (x, y, z, u, v) => v < .4 ? colour(turns, u, 1) : mix(open, tone(open, .45), (v - .5) * 2), 'shell', { flip: true });
    });
};

// One valve: ribs run from the hinge to the rim.
const valve = ({ ribs = 9, rib = .05, wide = 1, deep = .42, spread = 1.25, colour, inside, point = 1 }) => m => {
    const at = (lift, full = 1) => (u, v) => {
        const a = (u - .5) * 2 * spread, r = v ** .9 * (.92 + .08 * full), ridge = 1 + rib * cos(u * TAU * ribs) * v;
        return [wide * r * sin(a) * ridge, lift + deep * full * Math.sqrt(max(0, 1 - (1.02 * v - .28) ** 2 * 1.9)) * (1 - .55 * ((u - .5) * 2) ** 4) * (.35 + .65 * min(1, v * 4)) * ridge - deep * .5 * v ** 5, r * cos(a) ** point * ridge];
    };
    const nu = max(18, ribs * 4);
    m.sheet(at(.025), nu, 9, (x, y, z, u, v) => colour(u, v), 'shell', { flip: true, grain: (u, v) => [v * .9, u * .4, 0] });
    m.sheet(at(0, .8), 14, 7, (x, y, z, u, v) => mix(inside, tone(inside, .72), 1 - v), 'shell');
};

function oyster(s) {
    const shell = valve({ ribs: 5, rib: .06, deep: .20, spread: 1.7, colour: (u, v) => mix(0x8a7f72, 0xc9bca4, .5 + .5 * sin(v * 26 + 3 * sin(u * 14))), inside: 0xece6f2 });
    s.at([0, .20, -.42], [.0, 0, PI], [1, .9, 1], shell);
    s.at([0, .24, -.44], [-1.05, 0, 0], [1, .9, 1], shell);
    s.ball([0, .19, .10], [.42, .07, .34], (x, y, z) => mix(0xc9a9bd, 0xe9d8de, .5 + .5 * sin(z * 6)), 'glass', { nu: 16, nv: 7, bump: (x, y, z) => 1 + .06 * sin(x * 9) });
    s.ball([.05, .33, .14], .125, (x, y, z) => mix(0xfffaf2, 0xe2d2ea, .5 - y * .6), 'glass', { nu: 16, nv: 11 });
}
const clam = s => {
    s.at([-.06, .02, -.46], [.02, .15, .06], 1, valve({ ribs: 16, rib: .012, wide: 1.05, deep: .46, spread: 1.32, colour: (u, v) => mix(0xf1dcb6, 0xb98252, .5 + .5 * sin(v * 24)), inside: 0xfff4e4 }));
};
const mussel = s => {
    const wide = t => .255 * sin(PI * min(1, .03 + t ** .75 * .97)) ** .62;
    for (const [at, turn, size] of [[[-.28, .17, .02], [.10, .35, .15], 1], [[.30, .15, .14], [-.05, -.5, -.1], .86], [[.02, .40, -.10], [.2, -.15, .1], .8]]) {
        s.at(at, turn, size, m => m.sheet((u, v) => {
            const a = u % 1 * TAU, r = wide(v);
            return v === 0 || v === 1 ? [0, 0, .62 - 1.2 * v] : [r * sin(a) * .95 - .06 * sin(v * PI), r * cos(a) * .72, .62 - 1.2 * v];
        }, 18, 14, (x, y, z, u, v) => abs(u - .25) < .03 || abs(u - .75) < .03 ? 0xb9a88f : mix(mix(0x232c4a, 0x4d6596, v ** 3), 0x8296ba, .22 * max(0, sin(v * 40))), 'shell', { grain: (u, v) => [v, u * .4, 0] }));
    }
};
const scallop = s => {
    s.at([0, .03, -.48], [-.10, 0, 0], 1, m => {
        valve({ ribs: 10, rib: .055, wide: 1.02, deep: .30, spread: 1.12, colour: (u, v) => mix(mix(0xf6a56a, 0xd9502f, v), 0xffe0bd, .32 * max(0, cos(u * TAU * 10)) + .35 * max(0, sin(v * 15)) ** 3), inside: 0xffe9d6 })(m);
        m.plate([[-.30, -.10], [-.26, .14], [.26, .14], [.30, -.10], [0, -.15]], .07, 0xe98a55, 'shell');
    });
};

function star(s) {
    const arm = a => { const q = ((a / TAU * 5) % 1 + 1) % 1 * 2 - 1; return .27 + .73 * (1 - abs(q)) ** 1.55; };
    s.sheet((u, v) => {
        const a = u % 1 * TAU, r = arm(a) * v, up = Math.sqrt(max(0, 1 - v * v));
        return v === 0 ? [0, .22, 0] : [r * sin(a), .045 + .175 * up * (.52 + .48 * arm(a)) * (1 - .35 * v) + .03 * sin(a * 2) * v, r * cos(a)];
    }, 60, 9, (x, y, z, u, v) => mix(mix(0xf0703a, 0xd43f33, v), 0xffc07a, max(0, 1 - 16 * abs(u * 5 % 1 - .5) * (.2 + v)) * .55), 'stone', { flip: true });
    for (let k = 0; k < 5; k++) for (let i = 0; i < 7; i++) {
        const a = (k + .5) / 5 * TAU, r = .10 + i * .125, w = .055 * (1 - i / 9);
        for (const side of i ? [-1, 1] : [0]) s.ball([r * sin(a) + side * w * 1.5 * cos(a), .205 - .012 * i - .10 * r * r, r * cos(a) - side * w * 1.5 * sin(a)], [.030, .022, .030], 0xffd79a, 'shell', { nu: 7, nv: 4 });
    }
}

function urchin(s) {
    s.ball([0, .34, 0], [.34, .28, .34], (x, y, z) => mix(0x4a2456, 0x7f4a86, .5 + .5 * cos(Math.atan2(x, z) * 10)), 'stone', { nu: 20, nv: 12 });
    for (let i = 0; i < 96; i++) {
        const y = 1 - 1.72 * (i + .5) / 96, a = i * 2.39996, q = Math.sqrt(max(0, 1 - y * y)), d = [q * sin(a), y, q * cos(a)], l = .30 + .12 * s.random();
        const p = [d[0] * .32, .34 + d[1] * .26, d[2] * .32];
        s.tube([p, p.map((v, j) => max(.01, v + d[j] * l))], [.017, .003], t => mix(0x3d1d4a, 0xa36bb0, t), 'shell', { sides: 5, steps: 2, cap: false });
    }
}

const banded = (light, dark, n = 7) => (turn, u) => mix(light, dark, max(0, sin(turn * TAU * n + 1.5 * sin(u * TAU))) ** .5 * (.35 + .65 * max(0, cos(u * TAU))));

export const sea = {
    silverFish: fish({ tall: .19, wide: .11, back: 0x3d6076, side: 0xb8cdd6, belly: 0xf6fafa, fin: 0x86a2ae, nose: .6, mark: (x, q) => abs(q - .22) < .07 ? 0x6e93a8 : undefined }),
    brownFish: fish({ tall: .27, wide: .16, back: 0x6a3f20, side: 0xb0713a, belly: 0xf0d3a0, fin: 0x9a5c2c, tail: 'round', mark: (x, q, z) => q > -.3 && sin(x * 27 + 2) * sin(q * 7 + z * 20) > .52 ? 0x5a3218 : undefined }),
    blueFish: fish({ tall: .33, wide: .12, back: 0x0e4fb4, side: 0x1f86e6, belly: 0x7fd0f4, fin: 0xffc928, mark: (x, q) => x < -.30 ? 0xffc928 : abs(q - .35 + .9 * x) < .13 ? 0x0b2f77 : undefined }),
    yellowFish: fish({ tall: .35, wide: .11, back: 0xf0a81e, side: 0xffd838, belly: 0xfff2a8, fin: 0xf59f1e, nose: .62, mark: (x, q) => abs(x - .33) < .055 || abs(x + .02) < .045 || abs(x + .27) < .04 ? 0x1f3a86 : undefined }),
    puffer: fish({ tall: .33, wide: .29, back: 0x9c7a36, side: 0xe0bd6c, belly: 0xfffbf0, fin: 0xe0a63c, tail: 'round', spines: 0xf6e6bd, mark: (x, q, z) => q > .1 && sin(x * 25) * sin(z * 27 + q * 5) > .4 ? 0x5d4522 : undefined }),
    goldfish: fish({ tall: .28, wide: .17, back: 0xe04a12, side: 0xff7a1c, belly: 0xffd38a, fin: 0xffa63c, tail: 'fan', mark: (x, q, z) => sin(x * 9 + 1) * cos(q * 3 + 1) > .62 ? 0xfff3e0 : undefined }),
    spiral: snail({ turns: 2.7, grow: 2.75, rise: 0, start: .022, rows: 22, colour: banded(0xfff0dc, 0xa8431f, 5), open: 0xffe3c8 }),
    whelk: snail({ turns: 5, grow: 1.62, rise: 1.15, start: .03, colour: banded(0xf0cf9a, 0x9a5a2c, 5), lip: .25, open: 0xffc79a }),
    conch: snail({ turns: 4.5, grow: 1.75, rise: .95, start: .03, colour: (t, u) => mix(0xf4dcc0, 0xd98a6a, .4 + .4 * sin(t * 40)), lip: .32, spikes: 3, open: 0xff8f86 }),
    seaShell: snail({ turns: 4.4, grow: 1.6, rise: .62, start: .035, colour: (t, u) => mix(0xe9d6b4, 0x6f8a7c, .5 + .5 * sin(u * TAU * 3 + t * 3)), open: 0xeaf2ec }),
    oyster, clam, mussel, scallop, star, urchin,
};
