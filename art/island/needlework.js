import { mix, smooth, tone } from './sculpt.js';

// Crusoe sews with what the island gives him: hand-spun cloth, hide, bark
// cord, bone and shell. So hems wander, seams are whipped with thick cord,
// panels do not quite match and worn places carry patches.
// Every tool works on a chart of the cloth: at(p, q, lift) is the point p
// across and q down the piece, lifted off its surface.
const { sin, cos, abs, max, hypot, PI } = Math;
export const BONE = 0xf0e4c8, CORD = 0xb98a50, SINEW = 0xe9d5a8, BARK = 0x7a5233;

export const uneven = (line, k = .016, seed = 1) => line.map(([x, z], i) => [x + k * sin(i * 2.7 + seed) + k * .7 * sin(i * 1.1 + seed * 3), z + k * cos(i * 2.1 + seed * 2)]);
export const flatPath = (path, n, closed) => smooth(path.map(([p, q]) => [p, 0, q]), n, closed).map(([p, , q]) => [p, q]);

export const stitch = (s, path, colour = SINEW, r = .009) => s.tube(path, r, colour, 'straw', { sides: 4, steps: path.length > 2 ? path.length : 1, cap: false });

// Whip stitches along a line on the cloth, each a little askew.
export const seam = (s, at, path, { n = 9, w = .030, r = .009, colour = SINEW, cross = false } = {}) => {
    const line = flatPath(path, n * 2 + 1);
    s.tube(line.map(([p, q]) => at(p, q, .002)), r * .67, 0x6a4a30, 'straw', { sides: 4, steps: n * 2, cap: false });
    for (let i = 0; i < n; i++) {
        const [p, q] = line[2 * i + 1], [a, b] = line[2 * i], l = hypot(p - a, q - b) || 1, tx = (p - a) / l, tz = (q - b) / l;
        for (const e of cross ? [-1, 1] : [1]) {
            const lean = (.45 + .25 * sin(i * 3)) * e, k = w * (.85 + .3 * abs(sin(i * 5))), dx = -tz + tx * lean, dz = tx + tz * lean;
            stitch(s, [at(p - dx * k, q - dz * k, .002), at(p, q, r * 1.3), at(p + dx * k, q + dz * k, .002)], colour, r);
        }
    }
};

// A scrap sewn over a worn place, with corners that miss each other.
export const scrap = (s, at, [x, z], [w, d], turn, colour, kind = 'cloth', { thread = SINEW, r = .008, thick = .013 } = {}) => {
    const spot = (p, q) => { const a = p * w / 2 * (1 + .10 * sin(q * 4 + x * 9)), b = q * d / 2 * (1 + .12 * sin(p * 3 + z * 7)); return [x + a * cos(turn) - b * sin(turn), z + a * sin(turn) + b * cos(turn)]; };
    s.sheet((u, v) => at(...spot(2 * u - 1, 1 - 2 * v), u % 1 === 0 || v % 1 === 0 ? .001 : thick), 6, 6,
        (p, h, q, u, v) => mix(colour, tone(colour, .72), .3 + .3 * sin(u * 9 + v * 5)), kind, { grain: (u, v) => [v * d, u * w, 0] });
    const m = max(3, Math.round(w / (r * 5.6))), n = max(3, Math.round(d / (r * 5.6)));
    const sew = (p, q, dp, dq) => stitch(s, [at(...spot(p - dp * .10, q - dq * .10), thick + .001), at(...spot(p + dp * .16, q + dq * .16), .004)], thread, r);
    for (let i = 0; i < m; i++) for (const e of [-1, 1]) sew(-1 + 2 * (i + .5) / m + .05 * sin(i * 7), e, .25 * sin(i * 5), e);
    for (let i = 0; i < n; i++) for (const e of [-1, 1]) sew(e, -1 + 2 * (i + .5) / n + .05 * sin(i * 4), e, .25 * sin(i * 6));
};

export const knot = (s, [x, y, z], colour = CORD, r = .026) => {
    s.ball([x, y, z], [r * 1.2, r * .9, r], colour, 'straw', { nu: 8, nv: 5 });
    for (const e of [-1, 1]) s.tube(smooth([[x, y, z], [x + e * .05, y - .01, z + .05], [x + e * .06, y - .04, z + .12 + .02 * e]], 5), r * .42, colour, 'straw', { sides: 4, steps: 5 });
};

// A driftwood or bone toggle through a cord loop.
export const toggle = (s, at, p, q, colour, reach = .085, k = 1) => {
    s.tube(smooth([at(p + reach, q, .012), at(p + .02 * k, q - .020 * k, .028 * k), at(p - .024 * k, q, .028 * k), at(p + .02 * k, q + .020 * k, .028 * k), at(p + reach, q, .012)], 11), .009 * k, CORD, 'straw', { sides: 5, steps: 12 });
    s.tube([at(p - .004, q - .052 * k, .022 * k), at(p + .004, q + .052 * k, .028 * k)], t => k * (.018 - .008 * abs(2 * t - 1) ** 2), colour, colour === BONE ? 'shell' : 'wood', { sides: 7, steps: 4 });
};

// Thongs crossed over an opening, tied at the top.
export const laced = (s, at, p, [from, to], n, colour = CORD, w = .062, r = .011) => {
    for (let i = 0; i < n; i++) {
        const q = from + i * (to - from) / n, k = w * (1 - .5 * i / n), down = min(.055, (to - from) / n);
        for (const e of [-1, 1]) stitch(s, [at(p - k * e, q, .008), at(p, q + down * .55, r * 1.8), at(p + k * e, q + down, .008)], colour, r);
    }
};
const { min } = Math;

// A plaited cord all the way round a chart whose girth is 2 PI r.
export const bound = (s, at, girth, q, r, colour, { lift = r * .6, tilt = 0, n = 16, steps = 30, kind = 'straw', bump } = {}) =>
    s.tube(Array.from({ length: n }, (_, i) => at(i / n * girth, typeof q === 'function' ? q(i / n * 2 * PI) : q + tilt * sin(i / n * 2 * PI), lift)), r, colour, kind, { sides: r > .03 ? 8 : 5, steps, closed: true, bump });
