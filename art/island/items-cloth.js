import { BARK, BONE, CORD, SINEW, knot, laced, scrap, seam, stitch, toggle, uneven } from './needlework.js';
import { mix, smooth, tone } from './sculpt.js';

// Cloth, hides and everything Robinson can wear.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot } = Math;
const LINEN = 0xf0e2c2, LEATHER = 0x94552f, ROPE = 0xd8ae70, BRASS = 0xe3a93a, RED = 0xc8402e;
const ring = (n, draw, turn = 0) => { for (let i = 0; i < n; i++) draw(turn + i / n * TAU, i); };

// A folded bale: soft layers whose front edge is a round fold.
const bale = (s, layers, [w, h, d], colour, kind = 'cloth', bump = () => 0) => {
    for (let k = 0; k < layers; k++) s.at([.012 * sin(k * 3), h * (k + .5), .012 * cos(k * 2)], [0, .03 * sin(k * 5), 0], 1, l => l.sheet((u, v) => {
        const a = u % 1 * TAU, c = cos(a), q = sin(a), e = (abs(c) ** 2.6 + abs(q) ** 2.6) ** (-1 / 2.6), x = (v - .5) * w, end = min(1, (.5 - abs(v - .5)) * 9) ** .5;
        const m = v === 0 || v === 1 ? 0 : end;
        return [x, (h * .56 * c * e + bump(x, a, k)) * (.35 + .65 * m) * (m ? 1 : 0), d / 2 * q * e * (.90 + .10 * m) * (m ? 1 : 0)];
    }, 20, 12, (x, y, z, u, v) => typeof colour === 'function' ? colour(x, y, z, k) : mix(tone(colour, .84), colour, .5 + .5 * sin(k * 2 + u * 9)), kind));
};
const strap = (s, x, h, d, colour = ROPE, kind = 'straw', r = .022) => s.tube(smooth([[x, h, 0], [x, h * .97, d * .46], [x, h * .5, d * .54], [x, .01, d * .46], [x, .01, -d * .46], [x, h * .5, -d * .54], [x, h * .97, -d * .46]], 24, true), r, colour, kind, { sides: 6, steps: 32, closed: true });

function canvas(s) {
    bale(s, 3, [1.12, .125, .82], (x, y, z, k) => mix(0xd9c79f, 0xf7ecd0, .5 + .5 * sin(k * 2 + z * 7)));
    for (const x of [-.30, .30]) strap(s, x, .39, .82);
    s.at([0, .47, .05], [0, 0, PI / 2], 1, r => { r.lathe([[0, -.50], [.05, -.505], [.085, -.50], [.095, -.47], [.095, .47], [.085, .50], [.05, .505], [0, .50]], (x, y, z) => abs(y) > .495 ? mix(0xb89f74, 0xf7ecd0, .5 + .5 * sin(hypot(x, z) * 120)) : 0xefe0bb, 'cloth', { sides: 16 }); });
}
function sail(s) {
    bale(s, 4, [1.30, .135, .86], (x, y, z, k) => abs(x) < .10 || abs(abs(x) - .42) < .09 ? RED : mix(0xe2d2ac, 0xfbf1d8, .5 + .5 * sin(k * 3 + z * 6)));
    for (const x of [-.26, .26]) strap(s, x, .56, .86);
    for (const x of [-.52, .52]) s.at([x, .565, .30], [PI / 2, 0, 0], 1, r => r.tube(Array.from({ length: 10 }, (_, i) => [.055 * cos(i / 10 * TAU), .055 * sin(i / 10 * TAU), 0]), .016, BRASS, 'brass', { sides: 6, steps: 16, closed: true }));
    s.at([0, .62, -.16], [0, 0, PI / 2], 1, r => r.tube([[0, -.78, 0], [0, .78, 0]], .050, 0x8a5634, 'wood', { sides: 10, steps: 4 }));
}
function fabric(s) {
    bale(s, 3, [1.05, .13, .74], (x, y, z, k) => [0x2f8f88, LINEN, 0xc9533a][k]);
    s.at([.0, .50, .02], [0, .12, PI / 2], 1, r => {
        r.lathe([[0, -.50], [.04, -.50], [.105, -.50], [.120, -.47], [.120, .47], [.105, .50], [.04, .50], [0, .50]], (x, y, z) => abs(y) > .49 ? mix(0x9a6f3f, 0xf7ecd0, .5 + .5 * sin(hypot(x, z) * 100)) : abs(sin(y * 14)) < .22 ? 0xc9533a : 0xf3e5c4, 'cloth', { sides: 18 });
    });
}

// A raw skin laced into a drying frame that leans on its prop.
const hide = s => s.at([0, .06, .22], [-.62, 0, 0], 1, f => {
    const post = (a, b) => f.tube([a, b], t => .042 - .006 * t, 0x8f5a36, 'wood', { sides: 8, steps: 3 });
    post([-.62, -.06, 0], [-.55, 1.12, 0]); post([.62, -.06, 0], [.55, 1.12, 0]); post([-.74, .10, .02], [.74, .10, .02]); post([-.68, .98, .02], [.68, .98, .02]);
    const line = smooth([[0, .90], [.13, .84], [.30, .88], [.42, .84], [.34, .66], [.31, .50], [.36, .32], [.46, .20], [.30, .20], [.14, .25], [0, .18], [-.14, .25], [-.30, .20], [-.46, .20], [-.36, .32], [-.31, .50], [-.34, .66], [-.42, .84], [-.30, .88], [-.13, .84]], 56, true);
    f.sheet((u, v) => { const [x, y] = line[Math.round(u * 56) % 56]; return [x * v, .54 + (y - .54) * v, .030 + .035 * (1 - v * v) + .010 * sin(x * 19 + y * 13) * v]; }, 56, 7,
        (x, y, z, u, v) => v > .95 ? 0x8a5a38 : mix(0xe0b688, 0xb67c4c, abs(x) * 1.6 + .28 * sin(x * 13) * sin(y * 11)), 'leather');
    for (const [x, y, p, q] of [[.42, .84, .56, .97], [-.42, .84, -.56, .97], [.46, .20, .61, .11], [-.46, .20, -.61, .11], [.31, .52, .58, .54], [-.31, .52, -.58, .54], [0, .90, 0, .98], [0, .18, 0, .10], [.30, .88, .30, .98], [-.30, .88, -.30, .98], [.30, .20, .30, .10], [-.30, .20, -.30, .10]])
        f.tube([[x, y, .035], [p, q, .035]], .012, ROPE, 'straw', { sides: 5, steps: 1 });
    for (const [x, y] of [[-.61, .10], [.61, .10], [-.56, .98], [.56, .98]]) f.at([x, y, .012], [PI / 2, 0, 0], 1, r => r.coil(.058, .014, 2, ROPE));
    f.tube([[0, .98, -.02], [0, .40, -.98]], [.034, .040], 0x7a4c2c, 'wood', { sides: 7, steps: 2 });
});
function fur(s) {
    bale(s, 3, [1.0, .16, .76], (x, y, z, k) => mix(0x8a5a34, 0xd6a76c, .5 + .5 * sin(x * 9 + k * 2) * cos(z * 8)), 'fur', (x, a, k) => .018 * sin(x * 31 + a * 9 + k));
    strap(s, 0, .49, .78, LEATHER, 'leather', .028);
    s.tube(smooth([[.44, .40, .20], [.64, .30, .34], [.70, .10, .46], [.52, .07, .60]], 10), t => .075 * sin(PI * min(1, .2 + t * .78)) ** .6, t => t > .72 ? 0x4a2f1f : 0xb98a58, 'fur', { sides: 10, steps: 14, bump: (t, a) => 1 + .08 * sin(a * 5 + t * 40) });
}
function wool(s) {
    for (let i = 0; i < 17; i++) {
        const a = i * 2.39996, q = i < 11 ? .42 * Math.sqrt((i + .5) / 11) : .20 * Math.sqrt((i - 11) / 6), y = i < 11 ? .17 : .40, r = .185 + .03 * sin(i * 5);
        s.ball([q * sin(a) * 1.25, y, q * cos(a)], [r, r * .9, r], (x, y, z) => mix(0xd9c9ad, 0xfffaf0, .5 + .5 * y + .2 * sin(x * 13 + z * 11)), 'fur', { nu: 14, nv: 9, bump: (x, y, z) => 1 + .07 * sin(x * 9 + i) * sin(z * 8) * cos(y * 9) });
    }
    s.tube(smooth([[.50, .10, .20], [.70, .04, .34], [.86, .05, .20], [.94, .03, .36]], 10), t => .055 * (1 - t) + .012, 0xf6efe0, 'fur', { sides: 7, steps: 14 });
}

const yarn = (main, dark) => s => {
    const ball = (at, r, turn) => s.at(at, turn, r, b => {
        b.ball([0, 0, 0], .96, dark, 'straw', { nu: 14, nv: 9 });
        for (let k = 0; k < 4; k++) b.at([0, 0, 0], [k * 1.3, k * .9, k * 2.1], 1, w => { for (let i = -2; i <= 2; i++) { const y = i * .20, q = Math.sqrt(1 - y * y); w.tube(Array.from({ length: 10 }, (_, j) => [q * sin(j / 10 * TAU), y, q * cos(j / 10 * TAU)]), .086, i % 2 ? main : tone(main, .92), 'straw', { sides: 3, steps: 15, closed: true }); } });
    });
    ball([-.24, .40, -.06], .38, [0, 0, 0]);
    ball([.42, .27, .20], .26, [.7, .4, 1]);
    s.tube(smooth([[-.10, .06, .26], [.02, .03, .52], [.30, .03, .60], [.52, .03, .54], [.74, .03, .66], [.92, .03, .52]], 16), .024, main, 'straw', { sides: 5, steps: 26 });
};

function rug(s) {
    const w = 1.30, d = .84;
    s.sheet((u, v) => [(u - .5) * w, .040 + .010 * sin(u * 11) * sin(v * 9) + .035 * max(0, abs(u - .5) * 2 - .90) * 5 * (v > .5 ? 1 : .3), (v - .5) * d], 52, 34, (x, y, z) => {
        const a = abs(x) / (w / 2), b = abs(z) / (d / 2), rhomb = abs(x) / .42 + abs(z) / .26;
        if (a > .93 || b > .90) return 0x7e2a26;
        if (a > .84 || b > .76) return abs(sin(x * 19)) * abs(sin(z * 19 + 1.5)) > .42 ? 0xf0d9a0 : 0x236f6c;
        if (a > .80 || b > .70) return 0xf0d9a0;
        if (rhomb < .32) return 0xf0d9a0;
        if (rhomb < .62) return 0x236f6c;
        if (rhomb < .78) return 0xf0b04a;
        return abs(x) > .38 && abs(x) < .44 + .1 * (1 - b) ? 0xf0b04a : 0xb63d30;
    }, 'cloth', { flip: true });
    for (const e of [-1, 1]) for (let i = 0; i < 22; i++) { const z = (i / 21 - .5) * d * .97; s.tube([[e * w / 2, .045, z], [e * (w / 2 + .05), .035, z + .008 * sin(i * 5)], [e * (w / 2 + .11), .010, z + .014 * sin(i * 3)]], .011, 0xf3e3bd, 'straw', { sides: 4, steps: 2 }); }
}

// Everything here is home-made (needlework.js). Only the pirate coat (top1)
// came from the wreck, and it shows its years.
// Clothes lie on the ground as if just taken off: a padded outline. Returns
// a chart of the cloth, so stitches can sit on it.
const padded = (s, line, thick, colour, kind, { y = 0, bump, rows = 8 } = {}) => {
    const area = line.reduce((sum, [x, z], i) => { const [p, q] = line[(i + 1) % line.length]; return sum + x * q - p * z; }, 0);
    const n = line.length, cx = line.reduce((a, p) => a + p[0], 0) / n, cz = line.reduce((a, p) => a + p[1], 0) / n;
    const lift = (x, z, v) => y + thick * Math.sqrt(max(0, 1 - v ** 6)) * (1 + (bump?.(x, z) ?? .10 * sin(x * 13 + z * 5) + .08 * sin(z * 17)));
    s.sheet((u, v) => {
        const [x, z] = line[Math.round(u * n) % n], p = [cx + (x - cx) * v, cz + (z - cz) * v];
        return [p[0], lift(...p, v), p[1]];
    }, n, rows, (x, h, z, u, v) => colour(x, z, v), kind, { flip: area < 0 });
    const at = (x, z, up = 0) => {
        const a = Math.atan2(z - cz, x - cx);
        let best = 9, reach = 1;
        for (const [p, q] of line) { const d = abs(Math.atan2(sin(Math.atan2(q - cz, p - cx) - a), cos(Math.atan2(q - cz, p - cx) - a))); if (d < best) { best = d; reach = hypot(p - cx, q - cz); } }
        return [x, up + lift(x, z, min(1, hypot(x - cx, z - cz) / reach)), z];
    };
    at.y = (x, z) => at(x, z)[1];
    return at;
};
// Loose warp threads where the cloth was cut and never hemmed.
const fray = (s, top, path, n, out, colour) => smooth(path.map(([x, z]) => [x, 0, z]), n).forEach(([x, , z], i) => {
    const l = 1 + .5 * sin(i * 3.7), h = top.y(x, z);
    s.tube([[x, max(.015, h), z], [x + out[0] * .03 * l + .010 * sin(i * 5), max(.012, h * .55), z + out[1] * .03 * l], [x + out[0] * .055 * l + .012 * sin(i * 2.3), .008, z + out[1] * .055 * l]], .0055, colour, 'straw', { sides: 3, steps: 2, cap: false });
});
// The body of a top: sleeves and trunk pieced from cloth that does not match.
const cutTop = (s, { colours, kind = 'cloth', long = 1, thick = .165, hem = .53, bump, seed = 1, rows, v = 0 }) => {
    const [main, second, third] = colours, shade = (c, x, z, q) => mix(tone(c, .74), c, .55 + .28 * sin(x * 9 + z * 4 + seed) + .25 * (1 - q));
    const arms = [-1, 1].map(e => {
        const reach = long + (e > 0 ? .10 : -.04), x = e * (.29 + .24 * reach);
        let top;
        s.at([e * .30, .02, -.26], [0, e * -.42, 0], 1, m => {
            top = padded(m, uneven(smooth([[e * -.10, -.14], [e * .14, -.15], [x, -.095], [x + e * .012, .115], [e * .14, .17], [e * -.10, .20]], 26, true), .010, seed + e), .125, (a, b, q) => shade(e > 0 ? second : main, a, b, q), kind, { bump, rows });
            fray(m, top, [[x - e * .01, -.08], [x, .01], [x - e * .004, .10]], 9, [e, .1], tone(main, 1.08));
            seam(m, top, [[e * .035, -.135], [e * .05, .03], [e * .035, .175]], { n: 8, w: .026 });
        });
        return top;
    });
    const line = uneven(smooth([[-.13, -.44], [.13, -.44], [.36, -.36], [.37, -.10], [.35, .20], [.375, hem - .05], [.12, hem + .02], [-.12, hem - .03], [-.37, hem + .01], [-.35, .20], [-.37, -.10], [-.36, -.36]], 46, true), .012, seed);
    const top = padded(s, line, thick, (x, z, q) => shade(x > .19 + .02 * sin(z * 9) && third ? third : z > .30 + x * .10 && second ? second : main, x, z, q), kind, { bump, rows });
    return { top, arms, neck: (c, r, k = kind) => s.tube(uneven(smooth([[-.17, -.43], [-.12, -.36], [0, -.295 + v], [.12, -.36], [.17, -.43], [0, -.50]], 18, true), .008, seed).map(([x, z]) => [x, z < -.45 ? .11 : top.y(x, max(z, -.40)) + .010, z]), r, c, k, { sides: 7, steps: 30, closed: true, bump: r > .05 ? (t, a) => 1 + .12 * sin(t * 90) * sin(a * 3) : (t) => 1 + .15 * sin(t * 47) }) };
};
const opening = (s, top, deep, colour = 0x4a2c20, w = .15) => s.sheet((u, v) => { const x = (u - .5) * w * (1 - .8 * v), z = -.41 + v * deep; return [x, top.y(x, z) + .006, z]; }, 4, 8, colour, 'cloth', { flip: true });

// Tee: two lengths of hand-loomed cotton, laced at the throat with bark cord.
function tee(s) {
    const { top, neck } = cutTop(s, { colours: [0xeeddb8, 0xe0c794, 0xd9c6a0], long: .45, seed: 2 });
    opening(s, top, .30); laced(s, top, 0, [-.33, -.13], 3); knot(s, top(0, -.345, .024)); neck(0xcdb27e, .022);
    seam(s, top, [[.20, -.33], [.185, 0], [.20, .30], [.20, .50]], { n: 13, colour: CORD });
    seam(s, top, [[-.34, .295], [-.05, .30], [.18, .335]], { n: 10 });
    scrap(s, top, [-.19, .06], [.17, .15], .16, 0x7c9a8e, 'cloth', { thread: 0xf5e8c8 });
    scrap(s, top, [.05, .43], [.12, .11], -.25, 0xb07a48, 'leather');
    fray(s, top, [[-.35, .53], [-.12, .50], [.12, .55], [.36, .49]], 26, [0, 1], 0xf3e6c6);
}
// The one thing he did not make: an old crew coat, faded, torn and mended.
function pirateCoat(s) {
    const faded = (x, z) => mix(mix(0x74313a, 0x9a6a62, .35 + .35 * sin(x * 7 + z * 11)), 0xc9b49a, max(0, z - .36) * 3.0);
    const { top, neck } = cutTop(s, { colours: [0x7d3a40, 0x73343c], hem: .55, seed: 4 });
    s.sheet((u, v) => { const x = (u - .5) * .15, z = -.38 + v * .87; return [x, top.y(x, z) + .012, z]; }, 4, 14, (x, y, z) => mix(0xc79a48, 0x8a744c, .4 + .4 * sin(z * 19)), 'cloth', { flip: true });
    row5((z, i) => { for (const x of [-.115, .115]) if (!(x > 0 && (i === 1 || i === 4)) && !(x < 0 && i === 3)) s.ball([x, top.y(x, z) + .008, z], [.030, .020, .030], 0xc99a48, 'brass', { nu: 9, nv: 5 }); else stitch(s, [[x - .015, top.y(x, z) + .004, z], [x + .012, top.y(x, z) + .012, z + .02], [x + .03, top.y(x, z) + .004, z + .045]], 0x3a2024, .006); });
    neck(0xb38a44, .034, 'cloth');
    seam(s, top, [[.20, -.34], [.27, -.18], [.33, -.10]], { n: 6, cross: true, colour: SINEW });
    scrap(s, top, [-.22, .30], [.19, .17], -.12, 0x5d6b62, 'cloth'); scrap(s, top, [.24, .14], [.13, .15], .2, 0xa3683c, 'leather');
    s.sheet((u, v) => { const x = -.35 + .70 * u, z = .47 + .075 * v; return [x, top.y(x, .47) + .010 - .02 * v * v, z + .012 * sin(u * 31)]; }, 22, 2, (x, y, z) => faded(x, z), 'cloth', { flip: true });
    fray(s, top, [[-.35, .54], [-.10, .52], [.12, .56], [.36, .50]], 30, [0, 1], 0xb99a7c);
}
const row5 = draw => { for (let i = 0; i < 5; i++) draw(-.30 + i * .17, i); };
// Wool coat: thick uneven knitting, a fleece collar and driftwood toggles.
function woolCoat(s) {
    const knit = (x, z) => .055 * sin(z * 95 + 1.5 * sin(x * 9)) + .07 * sin(x * 11 + z * 5);
    const { top, neck } = cutTop(s, { colours: [0xe3d2b0, 0xc9b28a, 0xd8c39c], thick: .185, bump: knit, rows: 22, kind: 'straw', seed: 3 });
    neck(0xf6ead0, .074, 'fur');
    s.sheet((u, v) => { const x = -.035 + .07 * u + .012 * sin(v * 9), z = -.32 + .80 * v; return [x, top.y(x, z) + .010, z]; }, 2, 18, 0x9a7a54, 'cloth', { flip: true });
    [-.18, .02, .22, .40].forEach((z, i) => toggle(s, top, -.045 + .012 * sin(i * 4), z + .01 * sin(i * 3), i % 2 ? 0x8a6a4a : 0xa9845c, .11));
    scrap(s, top, [.23, .18], [.16, .17], .1, 0x9c6238, 'leather'); scrap(s, top, [-.24, -.12], [.12, .12], -.2, 0x7c9a8e);
    seam(s, top, [[-.34, .295], [-.20, .30], [-.08, .31]], { n: 6, colour: CORD });
    s.tube(uneven(smooth([[-.36, .52], [-.12, .50], [.12, .55], [.36, .49]], 15), .010, 5).map(([x, z]) => [x, max(.06, top.y(x, z) * .75), z]), .040, 0xd9c6a0, 'straw', { sides: 7, steps: 24, bump: t => 1 + .16 * sin(t * 80) });
}
// Leather coat: hides of three beasts, laced together with thongs.
function leatherCoat(s) {
    const { top, arms, neck } = cutTop(s, { colours: [0xa0643a, 0x7f4c2b, 0xb98350], kind: 'leather', hem: .50, seed: 6 });
    opening(s, top, .56, 0x3c2418, .13); laced(s, top, 0, [-.33, .13], 5, SINEW, .070); knot(s, top(0, -.345, .024), SINEW); neck(BARK, .030, 'leather');
    seam(s, top, [[.20, -.34], [.19, 0], [.21, .28], [.20, .46]], { n: 11, cross: true, w: .034, r: .010 });
    seam(s, top, [[-.35, .30], [-.05, .30], [.18, .335]], { n: 9, cross: true, w: .032, r: .010 });
    scrap(s, top, [-.21, .02], [.18, .20], .22, 0xc79a68, 'leather');
    for (const [x, z] of [[-.28, -.20], [-.24, -.23], [-.20, -.255]]) s.tube([[x, top.y(x, z) + .012, z], [x - .010, top.y(x, z + .07) + .016, z + .075]], t => .013 * (1 - t) + .003, BONE, 'shell', { sides: 6, steps: 3 });
    for (let i = 0; i < 17; i++) { const x = (i / 16 - .5) * .68, l = 1 + .45 * sin(i * 4.3); s.tube([[x, .09, .475], [x * 1.04, .045, .475 + .06 * l], [x * 1.08 + .012 * sin(i * 3), .012, .475 + .12 * l]], [.018, .008], [0x8a5532, 0xa0643a, 0x70432a][i % 3], 'leather', { sides: 4, steps: 3 }); }
}

const cutTrousers = ({ colours, kind = 'cloth', belt = CORD, knees, bump, rows, cuff, seed = 1 }) => s => {
    const [main, second] = colours, tops = [], shade = (c, x, z, q) => mix(tone(c, .72), c, .55 + .30 * sin(z * 11 + x * 5 + seed) + .25 * (1 - q));
    for (const e of [-1, 1]) s.at([e * .15, 0, 0], [0, e * .10, 0], 1, m => {
        const end = e > 0 ? .62 : .555;
        const top = padded(m, uneven(smooth([[-.17, -.42], [.17, -.42], [.18, -.10], [.15, .30], [.145, end], [-.135, end], [-.14, .30], [-.17, -.10]], 36, true), .010, seed + e), .15, (x, z, q) => shade(z > (e > 0 ? .36 : .12) + x * .2 ? second : main, x, z, q), kind, { bump, rows });
        tops.push(top);
        seam(m, top, [[e * .115, -.36], [e * .125, 0], [e * .105, .30], [e * .10, end - .05]], { n: 12, w: .024, colour: e > 0 ? CORD : SINEW });
        const j = e > 0 ? .36 : .12; seam(m, top, [[-.13, j - .02], [0, j], [.12, j + .025]], { n: 6, w: .026 });
        for (const [side, x, z, w, d, c, k, t] of knees) if (side === e) scrap(m, top, [x, z], [w, d], t, c, k);
        if (cuff) m.tube([[-.145, .03, end], [-.10, .12, end + .005], [0, .15, end], [.10, .12, end - .004], [.15, .03, end]], .042, cuff, 'fur', { sides: 7, steps: 14, bump: (t, a) => 1 + .16 * sin(t * 60) * sin(a * 3) });
        else fray(m, top, [[-.13, end], [0, end + .005], [.14, end - .005]], 13, [0, 1], tone(main, 1.12));
    });
    // A rope through hand-cut loops holds it up.
    s.tube(smooth([[-.33, .06, -.395], [-.20, .165, -.405], [0, .185, -.41], [.20, .165, -.405], [.33, .06, -.395]], 9), .024, belt, 'straw', { sides: 7, steps: 20, bump: (t, a) => 1 + .12 * sin(t * 90 + a * 2) });
    for (const x of [-.24, -.10, .11, .25]) s.tube(smooth([[x, .14 - abs(x) * .28, -.455], [x + .006, .215 - abs(x) * .32, -.41], [x, .165 - abs(x) * .22, -.355]], 5), .017, tone(main, .8), kind === 'fur' ? 'leather' : 'cloth', { sides: 5, steps: 5, flat: .6 });
    knot(s, [.01, .212, -.385], belt, .034);
};
function loincloth(s) {
    const c = (x, z, v) => mix(0xa87a4e, 0xd9b484, .5 + .35 * sin(x * 11 + z * 4) + .2 * (1 - v));
    const top = padded(s, uneven(smooth([[-.40, -.32], [.40, -.32], [.47, -.03], [.33, .15], [.22, .43], [.03, .51], [-.15, .44], [-.36, .16], [-.45, -.07]], 40, true), .022, 3), .10, c, 'leather');
    seam(s, top, [[-.30, -.10], [-.10, 0], [.08, .16], [.12, .34]], { n: 9, cross: true });
    scrap(s, top, [.24, -.05], [.16, .15], .3, 0xe6d3a8);
    s.tube(smooth([[-.44, .05, -.30], [-.22, .13, -.33], [0, .15, -.34], [.22, .13, -.33], [.44, .05, -.30]], 9), .032, CORD, 'straw', { sides: 7, steps: 22, bump: (t, a) => 1 + .14 * sin(t * 80 + a * 2) });
    knot(s, [.16, .175, -.32], CORD, .040);
    for (let i = 0; i < 5; i++) { const x = -.32 + i * .095; s.tube([[x, .145, -.30], [x + .008 * sin(i * 3), top.y(x, -.22) + .016, -.225 - .02 * sin(i * 2)]], .006, CORD, 'straw', { sides: 4, steps: 1 }); s.ball([x, top.y(x, -.20) + .018, -.205 - .02 * sin(i * 2)], [.026, .016, .032], i % 2 ? 0xf5ead2 : 0xd98f6a, 'shell', { nu: 8, nv: 5 }); }
    for (let i = 0; i < 9; i++) { const x = -.14 + i * .045, z = .50 - .9 * (x - .04) ** 2; s.tube([[x, .05, z - .02], [x * 1.05, .010, z + .055 + .025 * sin(i * 3)]], [.012, .006], 0x8a5a36, 'leather', { sides: 4, steps: 1 }); }
}

// Footwear: hide or cloth gathered over a sole and bound on with cord.
const AROUND = (n, y, w, front, back, shift = -.015) => Array.from({ length: n }, (_, i) => { const a = i / n * TAU; return [sin(a) * w, typeof y === 'function' ? y(a) : y, shift + cos(a) * (cos(a) > 0 ? front : back)]; });
const footwear = ({ colours: [main, second], kind, sole, tall = .30, thong = SINEW, wraps = 3, pucker = 0, tuft, patch, ragged = .02 }) => s => {
    for (const e of [-1, 1]) s.at([e * .27, 0, e * .05], [0, e * -.13 + .04, 0], [e, 1, 1], b => {
        const high = tall * (e > 0 ? 1 : .93), rim = a => .06 + high + ragged * (sin(a * 3 + e) + .6 * sin(a * 5 + e * 2));
        const girth = z => .165 * (1 + .12 * z), outline = q => (u) => { const a = u % 1 * TAU, z = cos(a); return [sin(a) * girth(z) * q, .06 + z * (z > 0 ? .40 : .30) * q]; };
        if (sole === 'rope') { // plaited cord, wound flat and stitched
            for (let k = 0; k < 2; k++) b.tube(Array.from({ length: 18 }, (_, i) => { const [x, z] = outline(.95 - .03 * k)(i / 18); return [x, .024 + .036 * k, z]; }), .026, k ? 0xd9b670 : 0xb98f4c, 'straw', { sides: 6, steps: 40, closed: true, bump: (t, a) => 1 + .16 * sin(t * 150 + a * 2) });
            b.sheet((u, v) => { const [x, z] = outline(.95 * (1 - v))(u); return [x, .010, z]; }, 18, 1, 0xa9803f, 'straw');
        } else b.sheet((u, v) => { const k = Math.round(v * 4), [x, z] = outline([0, 1, 1.04, 1.0, 0][k])(u); return [x + .006 * sin(u * 40), [0, 0, .028, .055, .055][k], z]; }, 26, 4, sole, 'leather');
        const upper = (u, v) => {
            const a = u % 1 * TAU, x = sin(a), z = cos(a), t = v, k = t < .42 ? 1 - .10 * (t / .42) ** 2 : .90;
            const reach = z > 0 ? .37 * (1 - min(1, t / .5) ** 1.7 * .64) : .275 * (1 - .28 * min(1, t / .4));
            const fold = pucker * max(0, z) * sin(a * 15) * sin(PI * min(1, t / .5)), sag = .012 * sin(a * 2 + t * 9) * t;
            return [x * .155 * k * (z > 0 && t < .46 ? 1 : .92) * (1 + fold) + sag, .05 + (rim(a) - .05) * t, .055 - .07 * min(1, t / .5) + z * reach * (1 + fold)];
        };
        b.sheet(upper, pucker ? 46 : 28, 12, (x, y, z, u, v) => mix(tone(v > .62 ? second : main, .68), v > .62 ? second : main, .35 + .50 * v + .22 * sin(u * 19 + v * 8)), kind);
        b.sheet((u, v) => { const [x, y, z] = upper(u, 1); return [x * (1 - v), y - .05 * min(1, v * 8), -.015 + (z + .015) * (1 - v)]; }, 24, 4, 0x2f1d14, 'cloth');
        if (pucker) { // the toe piece, drawn in with a thick thong
            const U = Array.from({ length: 13 }, (_, i) => { const a = (i / 12 - .5) * 2.5, [x, y, z] = upper(a / TAU + (a < 0 ? 1 : 0), .30 + .16 * abs(a / 1.25) ** 3); return [x * .94, y + .004, z + .004]; });
            b.tube(U, .012, thong, 'straw', { sides: 5, steps: 26, bump: t => 1 + .3 * sin(t * 85) });
        }
        if (tuft) b.tube(AROUND(12, a => rim(a) - .012, .140, .135, .20), .050, tuft, 'fur', { sides: 8, steps: 26, closed: true, bump: (t, a) => 1 + .20 * sin(t * 95) * sin(a * 3) + .10 * sin(t * 41) });
        // Thongs cross up the instep, go round the ankle and hang loose.
        for (let i = 0; i < wraps; i++) { const y = .06 + high * (.52 + .38 * i / wraps), tilt = i % 2 ? 1 : -1; b.tube(AROUND(14, a => y + tilt * .022 * sin(a) + .012 * cos(a), .150, .150, .208, -.018), .0125, thong, 'straw', { sides: 5, steps: 26, closed: true }); }
        for (const d of [-1, 1]) for (let i = 0; i < 2; i++) b.tube(smooth([[-.085 * d, .10 + high * (.18 + .15 * i), .215 - .035 * i], [0, .135 + high * (.20 + .15 * i), .235 - .045 * i], [.085 * d, .10 + high * (.30 + .15 * i), .185 - .035 * i]], 5), .0125, thong, 'straw', { sides: 5, steps: 5 });
        knot(b, [.02, .06 + high * .62, .145], thong, .022);
        if (patch) { const on = (x, z, up = 0) => [x, .105 + high * (.40 - (z - .10) * .95) - x * x * 2.5 + up, z]; scrap(b, on, [e > 0 ? .035 : -.03, .20], [.10, .09], .3 * e, patch, 'leather'); }
    });
};
const strawShoes = s => {
    for (const e of [-1, 1]) s.at([e * .27, 0, e * .05], [0, e * -.13, 0], [e, 1, 1], b => {
        const ring = q => Array.from({ length: 18 }, (_, i) => { const a = i / 18 * TAU, z = cos(a); return [sin(a) * .155 * (1 + .12 * z) * q, .034 + .010 * (1 - q), .06 + z * (z > 0 ? .39 : .29) * q]; });
        b.sheet((u, v) => { const a = u % 1 * TAU, z = cos(a), q = 1 - v; return [sin(a) * .155 * (1 + .12 * z) * q, .040, .06 + z * (z > 0 ? .39 : .29) * q]; }, 20, 4, 0xb98f45, 'straw');
        for (let k = 0; k < 6; k++) b.tube(ring(1 - k * .165), .026, [0xd9b765, 0xc79f52, 0xe3c67a][k % 3], 'straw', { sides: 5, steps: 36 - k * 5, closed: true, bump: (t, a) => 1 + .12 * sin(t * (190 - k * 30) + a * 2) });
        for (const [z, h] of [[.24, .16], [.10, .19]]) b.tube(smooth([[-.16, .05, z], [-.09, h, z + .02], [.09, h - .01, z + .03], [.16, .05, z + .01]], 8), .034, 0xd9b765, 'straw', { sides: 7, steps: 18, flat: .5, bump: (t, a) => 1 + .16 * sin(t * 60 + a * 2) });
        b.tube(smooth([[-.13, .06, -.06], [-.12, .20, -.18], [0, .24, -.24], [.12, .20, -.18], [.13, .06, -.06]], 10), .022, CORD, 'straw', { sides: 6, steps: 18 });
        knot(b, [.01, .205, .16], CORD, .030);
        for (let i = 0; i < 11; i++) { const a = i * 2.4 + e, z = cos(a), x = sin(a) * .16 * (1 + .12 * z); b.tube([[x, .035, .06 + z * (z > 0 ? .39 : .29)], [x * 1.28, .03 + .02 * sin(i * 3), .06 + z * (z > 0 ? .39 : .29) * 1.13]], .005, 0xe9cd84, 'straw', { sides: 3, steps: 1, cap: false }); }
    });
};

const crownOf = (s, stops, colour, kind, { waves = 0, nu = 40, rough = 0 } = {}) => s.sheet((u, v) => {
    const a = u % 1 * TAU, q = v * (stops.length - 1), i = min(stops.length - 2, Math.floor(q)), f = q - i, r = stops[i][0] * (1 - f) + stops[i + 1][0] * f, y = stops[i][1] * (1 - f) + stops[i + 1][1] * f;
    const out = max(0, r - .32) / .28, k = 1 + rough * out * (sin(a * 3 + 1) + .7 * sin(a * 7));
    return [r * k * sin(a), y + waves * out ** 2 * (sin(a * 2 + .6) + .5 * sin(a * 3)), r * k * cos(a)];
}, nu, 20, colour, kind, { grain: (u, v, p) => [u * TAU * .35, hypot(p[0], p[2]) + p[1], 0] });
const feather = (s, [x, y, z], turn, colour = 0xf4efe2) => s.leaf([x, y, z], turn, .40, .050, colour, { droop: .25, steps: 7, kind: 'fur' });

// Leather hat: five gores of hide sewn up with thong, on a floppy brim.
function leatherHat(s) {
    const hides = [0xa3683c, 0x8a5532, 0xb47a48, 0x96603a, 0x7f4c2b];
    crownOf(s, [[.55, .055], [.565, .075], [.47, .075], [.33, .085], [.30, .13], [.295, .26], [.265, .38], [.19, .44], [.09, .455], [0, .445]], (x, y, z, u, v) => { const c = v < .32 ? 0x96603a : hides[Math.floor((u * 5) % 5)]; return mix(tone(c, .70), c, .55 + .25 * sin(u * 31 + v * 6) + .3 * (y - .1)); }, 'leather', { waves: .040, rough: .045 });
    for (let k = 0; k < 5; k++) { const a = k / 5 * TAU; s.tube(smooth([[.315, .12], [.312, .26], [.275, .385], [.19, .452], [.05, .465]].map(([r, y]) => [r * sin(a), y, r * cos(a)]), 9), .010, BARK, 'leather', { sides: 5, steps: 12 });
        for (let i = 0; i < 6; i++) { const y = [.15, .21, .27, .33, .385, .43][i], r = [.316, .315, .310, .295, .268, .222][i], d = .10; for (const e of [-1, 1]) stitch(s, [[r * sin(a - d * e), y - .012, r * cos(a - d * e)], [(r + .012) * sin(a), y + .006, (r + .012) * cos(a)], [r * sin(a + d * e), y + .018, r * cos(a + d * e)]], SINEW, .008); } }
    for (let i = 0; i < 30; i++) { const a = i / 30 * TAU, k = 1 + .045 * (sin(a * 3 + 1) + .7 * sin(a * 7)), w = .040 * .8 * (sin(a * 2 + .6) + .5 * sin(a * 3)); stitch(s, [[.50 * k * sin(a), .088 + w * .7, .50 * k * cos(a)], [.575 * k * sin(a + .05), .070 + w, .575 * k * cos(a + .05)]], SINEW, .008); }
    s.at([0, .135, 0], null, 1, r => r.coil(.318, .016, 2, CORD, 'straw', { wobble: .015 }));
    knot(s, [.24, .165, .225], CORD, .028); feather(s, [.23, .16, .23], [.3, 1.2, -.8]); feather(s, [.25, .16, .20], [.5, 1.0, -.9], 0x8a5a3c);
    for (const a of [-.35, -.12, .11]) s.tube([[.335 * sin(a), .165, .335 * cos(a)], [.350 * sin(a), .085, .355 * cos(a)]], t => .016 * (1 - t) + .003, BONE, 'shell', { sides: 6, steps: 3 });
}
function leafHat(s) {
    crownOf(s, [[.40, .055], [.41, .075], [.30, .085], [.27, .13], [.262, .25], [.243, .35], [.20, .385], [.10, .36], [0, .335]], (x, y, z, u) => mix(0x3f7a2c, 0x5f9f3e, .5 + .5 * sin(u * 40)), 'leaf');
    for (let k = 0; k < 3; k++) ring(11 - k * 2, (a, i) => s.leaf([(.27 - .06 * k) * sin(a), .10 + .10 * k, (.27 - .06 * k) * cos(a)], [sin(a + .12 * sin(i * 5)), .22 + .25 * k, cos(a + .12 * sin(i * 5))], (.36 - .06 * k) * (1 + .12 * sin(i * 4)), .085, i % 6 === 2 ? 0xa9953f : [0x3f8a33, 0x5aa53c, 0x7dbd4a][k], { droop: .50, steps: 5 }), k * .3);
    s.at([0, .13, 0], null, 1, r => r.coil(.285, .017, 2, CORD)); knot(s, [-.20, .165, .215], CORD, .026);
    ring(5, q => s.leaf([.24, .20, .20], [sin(q) + .5, cos(q) + .3, .6], .095, .040, 0xffffff, { droop: 0, steps: 2, kind: 'skin' }));
    s.ball([.25, .205, .215], .024, 0xf5bf2f, 'skin', { nu: 7, nv: 5 });
}
// Straw hat: one long plait, coiled and tacked, with ends left sticking out.
function strawHat(s) {
    const rings = [[.60, .070], [.548, .070], [.496, .071], [.444, .073], [.392, .077], [.340, .083], [.300, .110], [.292, .160], [.285, .210], [.274, .260], [.254, .305], [.214, .340], [.162, .358], [.108, .366], [.054, .370]];
    crownOf(s, [[.60, .055], [.61, .07], [.45, .07], [.31, .08], [.285, .12], [.275, .24], [.24, .315], [.15, .35], [0, .36]], (x, y, z, u, v) => mix(0xb98f45, 0xe6c678, .5 + .4 * sin(v * 60)), 'straw', { waves: .028, rough: .03 });
    rings.forEach(([r, y], i) => s.tube(Array.from({ length: 16 }, (_, k) => { const a = k / 16 * TAU, out = max(0, r - .32) / .28, q = 1 + .03 * out * (sin(a * 3 + 1) + .7 * sin(a * 7)); return [r * q * sin(a), y + .008 + .028 * out ** 2 * (sin(a * 2 + .6) + .5 * sin(a * 3)), r * q * cos(a)]; }), .029, [0xe9cb7c, 0xd6b05e, 0xf0d68e, 0xcaa452][i % 4], 'straw', { sides: 4, steps: max(14, Math.round(r * 52)), closed: true, flat: .5 }));
    for (let i = 0; i < 34; i++) { const a = i * 2.4, r = .60 * (1 + .03 * (sin(a * 3 + 1) + .7 * sin(a * 7))), y = .075 + .028 * (sin(a * 2 + .6) + .5 * sin(a * 3)), l = .045 + .04 * abs(sin(i * 3)); s.tube([[r * sin(a), y, r * cos(a)], [(r + l) * sin(a + .06), y + .02 * sin(i * 5), (r + l) * cos(a + .06)]], .0055, 0xf0dc9c, 'straw', { sides: 3, steps: 1, cap: false }); }
    s.at([0, .115, 0], null, 1, r => r.coil(.312, .017, 3, 0x8a5a34, 'straw', { wobble: .012 })); knot(s, [.22, .16, .235], 0x8a5a34, .028);
    s.ball([.12, .150, .315], [.045, .038, .020], 0xf3d9bc, 'shell', { nu: 12, nv: 8, bump: (x, y) => 1 + .08 * sin(Math.atan2(x, y) * 9) });
}
function furHat(s) {
    const pelts = [0x9a6a42, 0xb27a48, 0x7f5030, 0xa9764a];
    s.sheet((u, v) => { const a = u % 1 * TAU, b = v * PI / 2, r = .33 * cos(b) * (1 + .035 * sin(a * 9) * sin(v * 14) + .03 * sin(a * 2)); return v === 1 ? [0, .53, 0] : [r * sin(a), .16 + .37 * sin(b), r * cos(a)]; }, 32, 10, (x, y, z, u, v) => { const c = pelts[Math.floor((u * 4) % 4)]; return mix(tone(c, .75), c, .5 + .5 * sin(u * 25 + v * 6)); }, 'fur', { grain: (u, v) => [v * .55, u * TAU * .33, 0] });
    ring(4, a => { for (let i = 0; i < 7; i++) { const b = .12 + i * .185, d = .085; stitch(s, [-1, 0, 1].map(k => { const r = .335 * cos(b + .03 * k) + (k ? 0 : .014); return [r * sin(a + d * k / max(.3, cos(b))), .16 + .375 * sin(b + .03 * k) + (k ? 0 : .010), r * cos(a + d * k / max(.3, cos(b)))]; }), SINEW, .009); } });
    s.tube(Array.from({ length: 12 }, (_, i) => [.34 * sin(i / 12 * TAU), .12 + .015 * sin(i * 2), .34 * cos(i / 12 * TAU)]), .100, t => mix(0xa9794a, 0xe0b985, .5 + .5 * sin(t * 60)), 'fur', { sides: 10, steps: 32, closed: true, bump: (t, a) => 1 + .13 * sin(t * 110) * sin(a * 4) + .06 * sin(t * 37) });
    for (const e of [-1, 1]) { s.ball([e * .36, .10, .06], [.075, .17 + .015 * e, .15], 0xc89a64, 'fur', { nu: 14, nv: 10, bump: (x, y, z) => 1 + .09 * sin(y * 15) * sin(z * 13) }); s.tube([[e * .37, .03, .10], [e * .42, .02, .24], [e * .36, .015, .38]], .014, CORD, 'straw', { sides: 5, steps: 6 }); s.ball([e * .36, .018, .39], .022, BONE, 'shell', { nu: 7, nv: 5 }); }
}

export const cloth = {
    canvas, sail, fabric, fur, wool, rug, hide,
    woolYarn: yarn(0xf3e8d2, 0xc4b393), cottonYarn: yarn(0x4aa39b, 0x2a6f6b),
    top0: tee, top1: pirateCoat, top2: woolCoat, top3: leatherCoat,
    pants0: cutTrousers({ colours: [0xe9d8b2, 0xd2b886], knees: [[-1, -.02, .30, .17, .18, 0x7c9a8e, 'cloth', .15], [1, .03, .06, .14, .13, 0xb07a48, 'leather', -.2]], seed: 2 }),
    pants1: loincloth,
    pants2: cutTrousers({ colours: [0x9a6a40, 0x7a4f2e], kind: 'fur', cuff: 0xc49a68, belt: 0x8a5a34, knees: [[1, .02, .14, .18, .20, 0x8f5a34, 'leather', .1]], seed: 5 }),
    pants3: cutTrousers({ colours: [0x9a9488, 0x7f7a70], kind: 'straw', rows: 20, bump: (x, z) => .045 * sin(z * 95 + 1.5 * sin(x * 9)) + .08 * sin(z * 13 + x * 5), knees: [[-1, 0, .28, .18, .19, 0xa3683c, 'leather', -.12], [1, -.02, .30, .16, .15, 0xd9c6a0, 'cloth', .2]], seed: 3 }),
    shoes0: footwear({ colours: [0xa3633a, 0x8a5030], kind: 'leather', sole: 0x7a4a2c, tall: .24, pucker: .085, wraps: 4 }),
    shoes1: footwear({ colours: [0xe9dbb8, 0xd6c090], kind: 'cloth', sole: 'rope', tall: .26, thong: CORD, wraps: 3, patch: 0xb07a48, ragged: .028 }),
    shoes2: strawShoes,
    shoes3: footwear({ colours: [0x8a5a36, 0xa97a4c], kind: 'fur', sole: 0x5e3720, tall: .42, wraps: 6, tuft: 0xd6b483, patch: 0x9c6238 }),
    hat0: leatherHat, hat1: leafHat, hat2: strawHat, hat3: furHat,
};
