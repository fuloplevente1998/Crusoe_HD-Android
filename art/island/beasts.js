import { prepared, shapeOf } from './ahead.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';
import { ball, field, limb, skin } from './organic.js';
import { coil, RING } from './wildlife.js';

// Wildlife. Forward is +z, up is +y, feet stand at y = 0 and the legs keep
// the places that wildlife.js bends for a step (see `gait` there).
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot } = Math;
const INK = 0x1b1a22, CREAM = 0xfff0cc, IVORY = 0xf6ead0;
const both = draw => { for (const e of [-1, 1]) draw(e); };
const step = (x, a, b) => { const t = max(0, min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };

// Iris, pupil and a spark of light, set into the skin.
export function eye(s, [x, y, z], r, iris, out = [.85, .10, .5], pupil = [.62, .62]) {
    const l = hypot(...out), d = out.map(v => v / l);
    both(e => {
        const put = (k, size, colour, kind = 'glass', dy = 0, dz = 0) => s.ball([e * (x + d[0] * r * k), y + d[1] * r * k + dy, z + d[2] * r * k + dz], size, colour, kind, { nu: 10, nv: 7 });
        put(0, r, iris);
        put(.42, [r * pupil[0], r * pupil[1], r * pupil[0]], INK);
        put(.86, r * .24, 0xffffff, 'glass', r * .34, r * .20);
    });
}
// A large round eye in one piece: pupil, iris, white and the dark line of the lid lie as rings round the way it looks.
export function gaze(s, [x, y, z], r, iris, out, { white = 0xfff8ea, line = 0x2c1d17, slit = 1 } = {}) {
    const l = hypot(...out), d = out.map(v => v / l), q = hypot(d[0], d[2]), side = [d[2] / q, 0, -d[0] / q], up = [d[1] * side[2], d[2] * side[0] - d[0] * side[2], -d[1] * side[0]];
    const rings = [[0, INK], [-1, INK], [-1.06, tone(iris, .70)], [.84, iris], [.87, white], [1.06, white], [1.10, line], [1.75, line], [2.5, line]], n = rings.length - 1;
    both(e => {
        s.sheet((u, v) => {
            const a = u % 1 * TAU, k = rings[Math.round(v * n)][0], t = k < 0 ? -k * .56 / hypot(cos(a) / slit, sin(a)) : k;
            return [0, 1, 2].map(i => (i ? 1 : e) * ([x, y, z][i] + r * (cos(t) * d[i] + sin(t) * (cos(a) * side[i] + sin(a) * up[i]))));
        }, 16, n, (x, y, z, u, v) => rings[Math.round(v * n)][1], 'glass', { flip: e < 0 });
        s.ball([e * (x + r * (.90 * d[0] + .10 * side[0])), y + r * (.90 * d[1] + .36), z + r * .90 * d[2]], r * .21, 0xffffff, 'glass', { nu: 7, nv: 4 });
    });
}
// Where a ball of radius r sits `deep` of it under the skin, looking from a point inside along `out`.
const seat = (parts, from, out, r, deep = .42) => {
    const inside = field(parts), l = hypot(...out);
    let t = 0;
    while (t < .4 && inside(...from.map((v, k) => v + out[k] / l * t)) < 0) t += .004;
    return from.map((v, k) => v + out[k] / l * (t - deep * r));
};
// Half the width of the body at this height and place along it.
const flank = parts => { const inside = field(parts); return (y, z) => { let x = .30; while (x > .02 && inside(x, y, z) > 0) x -= .004; return x; }; };
const cone = (s, from, to, r, colour, kind = 'shell', sides = 6, steps = 2) => s.tube([from, to], t => r * (1 - t) + .001, colour, kind, { sides, steps, cap: false });

function goat(s) {
    const coat = 0xd49f6b, light = 0xf3d8af;
    const parts = [
        ball([0, .73, -.04], [.228, .228, .47]), ball([0, .70, .27], [.195, .245, .20], .12), ball([.05, .76, -.36], [.165, .205, .19], .12),
        limb([0, .80, .33], [0, 1.10, .58], .168, .122, .14), ball([0, 1.185, .655], [.146, .142, .160], .08), limb([0, 1.135, .74], [0, 1.065, .920], .108, .080, .07),
        limb([.115, .62, .31], [.145, .35, .325], .105, .064, .10), limb([.145, .35, .325], [.147, .075, .325], .060, .052, .04), ball([.148, .048, .345], [.064, .054, .080], .03),
        limb([.115, .66, -.34], [.150, .42, -.285], .135, .080, .10), limb([.150, .42, -.285], [.150, .29, -.375], .070, .056, .05), limb([.150, .29, -.375], [.150, .075, -.335], .054, .050, .04), ball([.150, .048, -.318], [.062, .054, .078], .03),
        limb([0, .90, -.46], [0, 1.03, -.60], .062, .052, .06), ball([0, 1.085, -.615], [.042, .062, .044], .04),
    ];
    skin(s, parts, (x, y, z, n) => {
        if (y < .10) return 0x54453e;
        let c = mix(coat, light, max(step(-n.y, .15, .9) * .75, step(z, .86, .97) * .45, step(n.z, .4, 1) * step(y, .45, .60) * step(.86 - y, 0, .2) * .5)).getHex();
        c = mix(c, 0xa57850, step(n.y, .55, 1) * .28 + step(.30 - y, 0, .2) * .35).getHex();
        return c;
    }, 'fur', .043);
    const look = [.86, .06, .50];
    gaze(s, seat(parts, [.02, 1.212, .715], look, .052), .052, 0x6b3f1c, look);
    both(e => {
        s.at([0, 0, 0], null, [e, 1, 1], h => {
            h.tube(smooth([[.058, 1.285, .645], [.086, 1.395, .625], [.126, 1.470, .545], [.162, 1.480, .435], [.186, 1.430, .345]], 12), t => .054 * (1 - t) ** .75 + .007, t => mix(0x6a5b4e, 0x3a322d, t), 'shell', { sides: 9, steps: 22, bump: t => 1 + .10 * sin(t * 70) });
            h.leaf([.105, 1.245, .620], [1, .04, -.22], .27, .084, (x, y, z, u) => u === .5 ? 0xe0a27a : coat, { droop: .30, fold: .55, steps: 6, kind: 'fur' });
            h.ball([.032, 1.082, .990], [.015, .012, .009], 0x5a3424, 'skin', { nu: 6, nv: 4 });
        });
        s.tube(smooth([[0, 1.030, .985], [e * .040, 1.022, .968], [e * .078, 1.045, .905]], 5), .0065, 0x8a5636, 'skin', { sides: 4, steps: 5 });
    });
}

function jaguar(s) {
    const coat = 0xf0a338;
    const parts = [
        ball([0, .555, -.02], [.195, .190, .48]), ball([.055, .580, .28], [.155, .195, .190], .12), ball([.055, .570, -.34], [.155, .185, .190], .12),
        limb([0, .60, .38], [0, .700, .56], .178, .158, .12), ball([0, .750, .665], [.198, .176, .172], .08), ball([.058, .668, .822], [.082, .068, .074], .06), ball([0, .708, .795], [.074, .066, .092], .06), ball([0, .608, .780], [.088, .046, .076], .05),
        ball([.142, .905, .612], [.066, .074, .034], .045),
        limb([.115, .50, .31], [.146, .26, .325], .115, .076, .10), limb([.146, .26, .325], [.150, .075, .330], .070, .062, .05), ball([.150, .052, .378], [.080, .050, .102], .05),
        limb([.105, .52, -.32], [.150, .33, -.250], .145, .088, .10), limb([.150, .33, -.250], [.150, .20, -.370], .076, .058, .06), limb([.150, .20, -.370], [.150, .070, -.335], .056, .056, .04), ball([.150, .050, -.290], [.076, .048, .098], .05),
    ];
    skin(s, parts, (x, y, z, n) => {
        let c = mix(coat, 0xe8921f, step(n.y, .35, 1) * .45).getHex();
        c = mix(c, 0xfff1d2, step(-n.y, .05, .7) * (y > .36 ? .9 : .35) + step(.60 - abs(x) * 1.6 - y, .0, .18) * step(y, .30, .40) * .55 + step(z, .77, .83) * step(.715 - y, -.02, .05)).getHex();
        if (hypot(abs(x) - .142, (y - .915)) < .044 && z > .622) return 0xf8d6ae;
        return y > .895 && z < .62 && abs(x) > .08 ? 0x2c211c : c;
    }, 'fur', .040);
    s.tube(smooth([[0, .600, -.46], [.02, .500, -.68], [.12, .340, -.92], [.27, .330, -1.12], [.34, .480, -1.22]], 14), t => .056 - .010 * t, t => t > .93 || (t > .28 && sin(t * 46) > .15) ? INK : t > .5 ? 0xf6d59c : coat, 'fur', { sides: 10, steps: 30 });
    const look = [.52, .04, .85], at = seat(parts, [.055, .792, .70], look, .046, .45);
    both(e => s.ball([e * at[0], at[1], at[2] - .004], [.054, .050, .046], INK, 'skin', { nu: 10, nv: 7 }));
    gaze(s, at, .046, 0xd09a2c, look);
    s.ball([0, .726, .884], [.046, .031, .026], 0xb0605a, 'skin', { nu: 10, nv: 7 });
    s.tube([[0, .706, .894], [0, .668, .896]], .007, 0x5a3524, 'skin', { sides: 4, steps: 1 });
    both(e => {
        s.tube([[0, .664, .894], [e * .048, .644, .886], [e * .098, .658, .846]], .007, 0x5a3524, 'skin', { sides: 4, steps: 4 });
        for (let i = 0; i < 4; i++) s.tube([[e * .078, .686 - i * .014, .872], [e * .20, .704 - i * .030, .892], [e * .31, .694 - i * .050, .860]], [.0045, .002], CREAM, 'straw', { sides: 3, steps: 3, cap: false });
        for (const z of [.46, -.215]) for (const q of [-.036, 0, .036]) cone(s, [e * .150 + q, .040, z], [e * .150 + q, .014, z + .040], .012, IVORY, 'shell', 5, 1);
        // Solid spots on brow and legs; the coat shader adds the rosettes.
        for (const [x, y, z, r] of [[.05, .910, .705, .020], [.095, .888, .735, .018], [.165, .800, .738, .015], [.032, .868, .785, .015], [.188, .740, .700, .018], [.176, .672, .670, .022]]) s.ball([e * x, y, z], [r, r * .7, r], INK, 'skin', { nu: 10, nv: 6 });
    });
}

function boar(s) {
    const coat = 0x7a4a31, dark = 0x3b241b, parts = [
        ball([0, .575, -.06], [.246, .236, .47]), ball([0, .635, .19], [.218, .255, .235], .12), ball([.05, .565, -.34], [.180, .200, .185], .10),
        limb([0, .625, .36], [0, .600, .62], .208, .165, .12), limb([0, .580, .64], [0, .525, .905], .140, .090, .08), ball([.070, .550, .690], [.082, .080, .105], .06),
        limb([.115, .44, .31], [.146, .24, .325], .104, .066, .09), limb([.146, .24, .325], [.150, .070, .328], .060, .052, .04), ball([.150, .046, .345], [.062, .052, .076], .03),
        limb([.110, .46, -.33], [.150, .28, -.285], .130, .074, .09), limb([.150, .28, -.285], [.150, .18, -.355], .062, .052, .04), limb([.150, .18, -.355], [.150, .070, -.330], .050, .050, .03), ball([.150, .046, -.315], [.060, .052, .074], .03),
    ];
    skin(s, parts, (x, y, z, n) => y < .094 ? 0x2c201d : mix(mix(coat, 0x57331f, step(n.y, .3, 1) * .55 + step(.34 - y, 0, .2) * .6), 0x9a6a4c, step(-n.y, .1, .8) * .4 + step(z, .70, .92) * .5), 'fur', .043);
    // A pale band curves up behind the shoulder and back over the ribs.
    const wide = flank(parts), arc = smooth([[.50, .150], [.62, .150], [.705, .085], [.745, -.020], [.755, -.140]], 13);
    both(e => s.sheet((u, v) => {
        const [y, z] = arc[Math.round(v * 12)], [a, b] = arc[Math.min(12, Math.round(v * 12) + 1)], [c, d] = arc[max(0, Math.round(v * 12) - 1)], l = hypot(a - c, b - d), w = (u - .5) * .062 * sin(PI * min(1, .06 + v * .92)) ** .6;
        const p = [y + w * (b - d) / l, z - w * (a - c) / l];
        return [e * (wide(...p) + .006), ...p];
    }, 2, 12, 0xf0d6ae, 'fur', { flip: e < 0 }));
    s.at([0, .527, .930], [PI / 2 + .16, 0, 0], 1, n => n.lathe([[.088, -.02], [.100, .006], [.090, .030], [0, .036]], 0xcf8b76, 'skin', { sides: 18 }));
    const look = [.84, .10, .54];
    gaze(s, seat(parts, [.02, .680, .665], look, .046), .046, 0x5e3318, look, { white: 0xf2e4d0 });
    both(e => {
        s.ball([e * .036, .532, .970], [.017, .025, .009], 0x5a2c24, 'skin', { nu: 7, nv: 5 });
        s.tube(smooth([[e * .080, .478, .850], [e * .138, .485, .905], [e * .152, .545, .925], [e * .140, .610, .905]], 7), t => .031 * (1 - t) ** .8 + .003, IVORY, 'shell', { sides: 8, steps: 9 });
        s.at([0, 0, 0], null, [e, 1, 1], h => h.leaf([.112, .765, .515], [.48, 1.05, .10], .22, .088, (x, y, z, u, v) => u === .5 ? 0xc98f78 : tone(coat, .80 + .2 * v), { droop: .06, fold: .6, steps: 5, kind: 'fur', shape: t => min(1, .8 + t) * (1 - t ** 2.4) ** .6 }));
        s.tube(smooth([[0, .452, .985], [e * .050, .452, .955], [e * .085, .490, .860]], 5), .007, 0x4a2a1f, 'skin', { sides: 4, steps: 5 });
    });
    // The mane: thick tufts from between the ears to the hips.
    const deep = field(parts), back = z => { let y = 1; while (y > .5 && deep(0, y, z) > 0) y -= .01; return y; };
    for (let i = 0; i < 17; i++) {
        const t = i / 16, z = .545 - .90 * t, y = back(z), l = .100 + .070 * sin(PI * min(1, .25 + t * .85)), x = .018 * (i % 2 ? 1 : -1);
        s.tube([[x, y - .035, z + .02], [x * 1.3, y + l * .55, z - l * .30], [x * .6, y + l, z - l * .95]], q => .064 * (1 - q) ** .85 + .002, q => mix(dark, 0x5a3a2a, q * .6), 'fur', { sides: 6, steps: 3, flat: .62, cap: false });
    }
    s.tube(smooth([[0, .680, -.505], [0, .745, -.615], [0, .860, -.660]], 6), [.026, .017], tone(coat, .8), 'fur', { sides: 7, steps: 6 });
    for (const a of [-.5, 0, .5]) s.tube([[0, .845, -.658], [.022 * a, .915, -.690 + .03 * a], [.05 * a, .965, -.735 + .09 * a]], t => .024 * (1 - t) + .002, dark, 'fur', { sides: 5, steps: 3, cap: false });
}

function porcupine(s) {
    const coat = 0x4a3a35;
    skin(s, [
        ball([0, .500, -.10], [.225, .230, .43]), ball([0, .510, .16], [.195, .215, .220], .10), limb([0, .510, .32], [0, .520, .58], .165, .130, .10), ball([0, .485, .715], [.095, .080, .095], .08), ball([.045, .465, .735], [.058, .050, .060], .05),
        ball([.115, .620, .545], [.034, .044, .022], .03),
        limb([.115, .38, .29], [.146, .20, .320], .095, .064, .08), limb([.146, .20, .320], [.150, .065, .325], .058, .050, .04), ball([.150, .040, .365], [.064, .040, .086], .04),
        limb([.110, .40, -.33], [.150, .23, -.290], .115, .070, .08), limb([.150, .23, -.290], [.150, .060, -.330], .060, .050, .04), ball([.150, .040, -.290], [.062, .040, .086], .04),
    ], (x, y, z, n) => mix(mix(coat, 0x2e2421, step(n.y, .1, .9) * .5), 0xb09a86, step(z, .66, .80) * .7 + step(-n.y, .3, .9) * .3), 'fur', .043);
    eye(s, [.088, .560, .655], .028, 0x3a2418, [.8, .2, .6]);
    s.ball([0, .515, .805], [.040, .030, .024], 0x2a1d1c, 'skin', { nu: 10, nv: 7 });
    both(e => {
        for (const d of [0, .016]) s.box([e * .011, .425, .795], [.018, .045, .012], 0xf0c978, 'shell');
        for (let i = 0; i < 4; i++) s.tube([[e * .060, .480, .790], [e * .21, .50 - i * .035, .82]], [.004, .002], CREAM, 'straw', { sides: 3, steps: 1, cap: false });
        for (const z of [.44, -.215]) for (const q of [-.032, 0, .032]) cone(s, [e * .150 + q, .030, z], [e * .150 + q, .010, z + .045], .011, 0xd9c9a8, 'shell', 4, 1);
    });
    // Quills: banded, longer toward the rump, lying back in a fan.
    for (let i = 0; i < 168; i++) {
        const t = (i + .5) / 168, z = .33 - .80 * t, a = ((i * .618034) % 1 - .5) * 2.5, q = Math.sqrt(max(.08, 1 - ((z + .08) / .50) ** 2));
        const d = [sin(a), cos(a)], p = [d[0] * .205 * q, .500 + d[1] * .215 * q, z], l = .24 + .34 * step(t, .05, .6) + .05 * sin(i * 7);
        const up = .95 - .45 * t, back = .45 + .60 * t;
        s.tube([p, [p[0] + d[0] * l * .42 * up, p[1] + d[1] * l * .55 * up, z - l * .42 * back], [p[0] + d[0] * l * .74 * up, p[1] + d[1] * l * up, z - l * back]],
            t => .0135 * sin(PI * min(1, .25 + t * .73)) + .0015, t => t > .86 ? IVORY : t > .55 ? 0x2a201e : t > .30 ? IVORY : 0x3a2c28, 'shell', { sides: 4, steps: 5, cap: false });
    }
}

const claws = (s, x, z, colour = IVORY, r = .013) => both(e => { for (const q of [-.045, -.015, .015, .045]) cone(s, [e * x + e * .018, .030, z + q], [e * x + e * .070, .010, z + q * 1.5 + .012], r, colour, 'shell', 4, 1); });
function gator(s) {
    const back = 0x4f7038, belly = 0xe6d69a;
    skin(s, [
        ball([0, .205, -.02], [.250, .130, .47]), ball([0, .215, .32], [.180, .115, .20], .10), ball([0, .235, .52], [.170, .100, .165], .08), limb([0, .222, .62], [0, .215, .98], .098, .070, .08), limb([.060, .205, .70], [.050, .205, .98], .070, .056, .06), ball([.040, .272, 1.005], [.034, .028, .040], .035),
        ball([.092, .330, .545], [.044, .050, .062], .045),
        limb([0, .205, -.36], [0, .150, -.86], .175, .092, .12), limb([0, .150, -.86], [0, .085, -1.47], .090, .014, .06),
        limb([.190, .215, .20], [.360, .165, .275], .090, .070, .08), limb([.360, .165, .275], [.455, .055, .275], .064, .046, .04), ball([.485, .030, .285], [.070, .030, .075], .04),
        limb([.190, .205, -.20], [.360, .165, -.255], .100, .074, .08), limb([.360, .165, -.255], [.455, .055, -.265], .066, .048, .04), ball([.485, .030, -.255], [.072, .030, .080], .04),
    ], (x, y, z, n) => mix(mix(back, 0x35502a, step(n.y, .3, 1) * .6 + .25 * sin(z * 19)), belly, step(-n.y, -.05, .55) + (z > .62 ? step(.205 - y, -.012, .006) : 0)), 'scales', .042);
    eye(s, [.108, .352, .575], .028, 0xf0c83c, [.75, .35, .5], [.34, .80]);
    both(e => {
        s.tube([[e * .155, .222, .56], [e * .152, .200, .72], [e * .118, .206, .90], [e * .070, .200, 1.040], [0, .200, 1.055]], .008, 0x24301c, 'scales', { sides: 4, steps: 12 });
        for (let i = 0; i < 8; i++) { const t = i / 7, z = .66 + .36 * t, x = .152 - .050 * t ** 2 - .012 * sin(i * 3); cone(s, [e * x, i % 2 ? .222 : .190, z], [e * (x + .008), i % 2 ? .172 : .240, z], .010, 0xfffaf0, 'shell', 5, 1); }
        s.ball([e * .040, .300, 1.018], [.013, .007, .015], INK, 'skin', { nu: 6, nv: 4 });
    });
    // Two rows of keeled plates that close into one along the tail.
    for (let i = 0; i < 21; i++) {
        const z = .30 - i * .078, far = step(-z, .55, 1.0), y = (z > -.36 ? .325 : .325 - (abs(z) - .36) * .235), spread = .085 * (1 - far), r = .044 * (1 - far * .45);
        for (const e of far > .95 ? [0] : [-1, 1]) s.at([e * spread, y - e * e * .012, z], null, 1, p => p.sheet((u, v) => { const a = u % 1 * TAU, q = r * (1 - v); return [q * sin(a) * .62, .055 * (1 + far * .3) * v ** .8, q * cos(a) - v * .022]; }, 8, 3, tone(back, .72), 'scales'));
        if (i % 2 && z > -.4) both(e => s.ball([e * .165, y - .055, z], [.030, .020, .036], tone(back, .82), 'scales', { nu: 7, nv: 4 }));
    }
    claws(s, .485, .285); claws(s, .485, -.255);
}

function iguana(s) {
    const back = 0x6fae34, belly = 0xe2e58a;
    skin(s, [
        ball([0, .215, -.02], [.185, .135, .36]), ball([0, .240, .26], [.140, .125, .17], .09), ball([0, .285, .470], [.118, .108, .140], .08), ball([0, .262, .590], [.082, .066, .085], .06), ball([.066, .250, .465], [.062, .062, .075], .05),
        limb([0, .215, -.28], [0, .125, -.72], .125, .062, .10), limb([0, .125, -.72], [0, .060, -1.10], .060, .036, .05), limb([0, .060, -1.10], [0, .045, -1.46], .036, .008, .03),
        limb([.145, .210, .19], [.330, .180, .270], .070, .054, .07), limb([.330, .180, .270], [.440, .050, .262], .050, .036, .03), ball([.470, .026, .272], [.056, .024, .060], .03),
        limb([.145, .205, -.20], [.335, .185, -.225], .085, .062, .07), limb([.335, .185, -.225], [.440, .050, -.260], .054, .038, .03), ball([.470, .026, -.250], [.058, .024, .066], .03),
    ], (x, y, z, n) => z < -.45 && sin(z * 27) > .25 ? 0x3f6a2a : mix(mix(back, 0x4a8a2c, step(n.y, .3, 1) * .5), belly, step(-n.y, .1, .8) * .8 + (z > .48 && y < .27 ? .5 : 0)), 'scales', .036);
    eye(s, [.088, .330, .520], .030, 0xf5a62c, [.85, .22, .42], [.55, .55]);
    s.at([0, 0, 0], [0, -PI / 2, 0], 1, d => d.plate([[.500, .235], [.330, .235], [.300, .140], [.395, .030], [.490, .110]], .018, 0xe39a52, 'leather'));
    both(e => {
        s.ball([e * .082, .236, .430], [.020, .030, .034], 0xd9efb0, 'shell', { nu: 9, nv: 6 });
        s.tube([[e * .100, .262, .520], [e * .070, .240, .628], [0, .238, .668]], .006, 0x3a5a22, 'scales', { sides: 4, steps: 6 });
        s.ball([e * .030, .292, .660], [.009, .007, .008], INK, 'skin', { nu: 6, nv: 4 });
    });
    for (let i = 0; i < 26; i++) { const z = .44 - i * .044, y = z > .30 ? .385 : z > -.24 ? .345 + .012 * sin(z * 9) : .335 - (abs(z) - .24) * .27, l = .105 * sin(PI * min(1, .28 + i / 26 * .74)); cone(s, [0, y - .025, z], [0, y + l, z - .045], .020, mix(0xf0a850, 0x8abf3f, i / 26).getHex(), 'shell', 5, 2); }
    claws(s, .465, .272, 0x4a4030, .010); claws(s, .465, -.250, 0x4a4030, .010);
}

function turtle(s) {
    const flesh = 0x8abb4c;
    const parts = [
        ball([0, .200, 0], [.325, .110, .405]), limb([0, .235, .36], [0, .300, .540], .100, .098, .07), ball([0, .325, .610], [.132, .118, .135], .07), ball([0, .298, .705], [.078, .062, .062], .05),
        limb([.215, .195, .215], [.375, .125, .285], .098, .082, .06), ball([.465, .066, .245], [.125, .040, .082], .07), ball([.530, .044, .190], [.075, .028, .066], .06),
        limb([.215, .195, -.215], [.350, .120, -.290], .092, .076, .06), ball([.425, .062, -.310], [.105, .038, .076], .06),
        limb([0, .165, -.42], [0, .115, -.590], .048, .010, .04),
    ];
    skin(s, parts, (x, y, z, n) => mix(mix(flesh, 0x5f9236, step(n.y, .25, 1) * .55), 0xf2e2a2, step(-n.y, .15, .8) * .8), 'scales', .040);
    // Shell: raised plates with a flared rim; coat.js draws the seams between them.
    const seam = [[0, 0]]; for (let i = 0; i < 6; i++) seam.push([.62 * sin(i / 6 * TAU), .62 * cos(i / 6 * TAU)]); for (let i = 0; i < 12; i++) seam.push([1.12 * sin((i + .5) / 12 * TAU), 1.12 * cos((i + .5) / 12 * TAU)]);
    const plate = (px, pz) => { let a = 9, b = 9; for (const [q, w] of seam) { const d = hypot(px - q, pz - w); if (d < a) { b = a; a = d; } else if (d < b) b = d; } return [a, step(b - a, .0, .16)]; };
    s.sheet((u, v) => {
        const a = u % 1 * TAU, dome = min(1, v / .86), r = v < .86 ? sin(dome * PI / 2) : 1 + (v - .86) * .85, q = plate(r * sin(a), r * cos(a))[1];
        return v === 0 ? [0, .530, 0] : [.400 * r * sin(a), (v < .86 ? .255 + .275 * cos(dome * PI / 2) ** .85 : .255 - (v - .86) * .42) + .018 * q, .470 * r * cos(a)];
    }, 48, 22, (x, y, z, u, v) => { return v > .90 ? 0xdcc873 : 0xa9b34a; }, 'shell', { flip: true });
    s.lathe([[0, .170], [.27, .170], [.39, .196], [.445, .215]].map(([r, y]) => [r, y]), 0xf0d290, 'shell', { sides: 30 });
    const look = [.76, .10, .64];
    gaze(s, seat(parts, [.02, .352, .640], look, .042), .042, 0x5d3f1a, look);
    both(e => { s.tube(smooth([[e * .096, .318, .690], [e * .056, .288, .752], [0, .284, .772]], 6), .0065, 0x47672a, 'scales', { sides: 4, steps: 6 }); s.ball([e * .020, .326, .764], [.007, .006, .006], 0x33481f, 'skin', { nu: 5, nv: 4 }); });
}

function crab(s) {
    const red = 0xf4482c, deep = 0xc92f1f, warm = 0xff7448;
    s.sheet((u, v) => {
        const a = u % 1 * TAU, b = v * PI, x = sin(b) * sin(a), y = cos(b), z = sin(b) * cos(a), k = (abs(x) ** 2.4 + abs(z) ** 2.4 + 1e-9) ** (-1 / 2.4) * hypot(x, z) || 1;
        // A brim runs around it at half its height.
        const brim = .018 * max(0, 1 - abs(y) / .3);
        return v === 0 || v === 1 ? [0, .245 + .150 * y, 0] : [x * k * (.290 + brim) * (1 + .10 * z), .245 + y * (y > 0 ? .150 : .125), z * k * (.215 + brim)];
    }, 36, 16, (x, y, z) => mix(mix(red, warm, step(y, .28, .39) * .8), deep, step(.215 - y, 0, .09) * .55), 'shell', { flip: true });
    gaze(s, [.092, .438, .165], .062, 0x6a3a1c, [.16, .04, 1], { white: 0xffffff, line: 0xffffff });
    s.tube(smooth([[-.050, .272, .213], [0, .256, .221], [.050, .272, .213]], 7), .0065, 0x7a1f16, 'skin', { sides: 4, steps: 6 });
    both(e => s.at([0, 0, 0], null, [e, 1, 1], c => {
        c.tube([[.080, .330, .125], [.090, .410, .155]], [.040, .034], red, 'shell', { sides: 8, steps: 2 });
        for (let j = 0; j < 4; j++) {
            const z = .070 - j * .080, out = .445 - .020 * abs(j - 1.4);
            c.tube(smooth([[.20, .205, z * .9], [.325, .255, z * 1.45], [.405, .160, z * 1.75], [out, .008, z * 2.0 - .01]], 9), t => (.043 - .012 * t) * (1 - max(0, t - .72) / .30) ** .8 + .003, t => mix(red, deep, step(abs(t - .38), .07, .0) * .8 + step(abs(t - .70), .06, .0) * .8 + t * .2), 'shell', { sides: 8, steps: 13 });
        }
        // The arms come round in front of it, with claws like mittens.
        c.tube(smooth([[.200, .215, .110], [.320, .235, .195], [.330, .195, .290]], 7), t => .048 + .010 * sin(t * PI), red, 'shell', { sides: 9, steps: 8 });
        c.at([.285, .170, .345], [PI / 2 + .20, 0, .62], 1.18, k => {
            k.ball([0, .030, 0], [.098, .112, .080], (x, y) => mix(red, warm, .35 + 3 * y), 'shell', { nu: 16, nv: 11 });
            for (const d of [-1, 1]) k.tube(smooth([[d * .044, .080, 0], [d * .080, .150, .004], [d * .058, .215, .006], [d * .012, .245, .006]], 9), t => (d > 0 ? .046 : .054) * (1 - t) ** .6 + .004, t => mix(red, warm, t * .8), 'shell', { sides: 9, steps: 10, flat: .85 });
        });
    }));
}

// Birds share a teardrop body, folded wings of layered feathers and a fan tail.
const bird = o => s => {
    const { tall, body, wing, tip = wing, rows = [tone(wing, 1.18), wing, tip], chest, bill, leg = 0xe8973c, iris = 0x2a1c18, long, size = 1, fat = 1, thick = 1, look = .026, white } = o;
    const h = tall ? .46 : .29, top = h + (tall ? .455 : .240), hz = tall ? .235 : .175;
    const parts = [
        ball([0, h + .025 - .05 * (fat - 1), -.015], [.158 * fat, .160 * fat, .245]), ball([0, h + .010, .110], [.138 * fat, .155 * fat, .135 * fat], .08), limb([0, h + .020, -.16], [0, h - .010, -.340], .095, .036, .08),
        limb([0, h + .060, .130], [0, top - .060, hz - (tall ? .015 : .02)], (tall ? .100 : .130) * fat, (tall ? .070 : .112) * (1 + (size - 1) * .8), .10), ball([0, top, hz], [.118 * size, .114 * size, .128 * size], .07),
        limb([.070, h - .040, .015], [.074, h - (tall ? .19 : .13), .0], .062 * thick, .026 * thick, .06),
    ], wide = flank(parts);
    skin(s, parts, (x, y, z, n) => o.paint?.(x, y - top, z - hz, n, y - h) ?? mix(mix(body, chest, step(z - (y - h) * .1, .06, .16) * step(n.z, -.1, .5)), chest, step(-n.y, .2, .8) * .7), 'fur', .034);
    both(e => s.at([0, 0, 0], null, [e, 1, 1], w => {
        w.tube([[.074, h - (tall ? .15 : .09), .0], [.071, .030, .0]], [.021 * thick, .016 * thick], (t) => sin(t * 60) > .6 ? tone(leg, .75) : leg, 'leather', { sides: 7, steps: tall ? 14 : 7 });
        for (const a of [-.55, 0, .55, PI]) w.tube([[.071, .026, 0], [.071 + .055 * sin(a), .020, .055 * cos(a)], [.071 + .100 * sin(a) * (a === PI ? .7 : 1), .008, .100 * cos(a) * (a === PI ? .7 : 1)]], t => (.014 * (1 - t) + .004) * thick, t => t > .85 ? 0x3a2a20 : leg, 'leather', { sides: 5, steps: 4 });
        if (o.webbed) w.plate([[-.055, .085], [.0, .098], [.055, .085], [0, 0]].map(([x, z]) => [x, z]), .008, tone(leg, 1.1), 'leather');
        // The folded wing lies on the body: a shield, then three rows of feathers under each other.
        w.sheet((u, v) => { const a = u * PI, q = sin(PI * min(1, .10 + v * .86)) ** .65, y = h + .060 + .118 * cos(a) * q - .060 * v, z = .165 - .40 * v; return [wide(y, z) + .010 + .012 * sin(a) * q, y, z]; }, 10, 10, (x, y, z, u, v) => mix(tone(rows[0], 1.05), rows[1], v), 'fur');
        const feather = (row, i, n, l, r, c) => {
            const t = i / (n - 1), y = h + .150 - .185 * t - row * .012, z = .075 - row * .085 + .04 * sin(t * PI), fall = -.16 - .20 * t, k = l * (1 - .20 * t) / hypot(1, fall), out = .026 - .007 * row;
            const from = [max(.05, wide(y, z)) + out, y, z], to = [max(.055 + .03 * t, wide(y + fall * k, z - k)) + out, y + fall * k, z - k], way = to.map((v, i) => v - from[i]);
            w.leaf(from, way, hypot(...way), r, (x, y, z, u, v) => mix(tone(c, u === .5 ? .74 : .95), tone(c, 1.18), v * .7), { droop: .03, fold: -.30, steps: 4, twist: 1.35, kind: 'fur', shape: q => min(1, .55 + q * 2) * (1 - q ** 5) ** .5 });
        };
        for (let i = 0; i < 5; i++) feather(0, i, 5, .19, .046, rows[0]);
        for (let i = 0; i < 5; i++) feather(1, i, 5, .25, .045, rows[1]);
        for (let i = 0; i < 5; i++) feather(2, i, 5, .33, .041, rows[2]);
    }));
    for (let i = 0; i < 7; i++) { const a = (i - 3) * .13, c = o.tail?.[abs(i - 3)] ?? tone(tip, .85 + .1 * (i % 2)); s.leaf([a * .22, h + .010 - abs(a) * .02, -.250], [a, -.20 - (long ? .10 : 0), -1], (long ?? .36) * (1 - abs(a) * .55), .044, (x, y, z, u, v) => mix(tone(c, u === .5 ? .72 : .95), tone(c, 1.2), v), { droop: .04, fold: .25, steps: 4, kind: 'fur', shape: q => min(1, .5 + q) * (1 - q ** 6) ** .5 }); }
    o.head(s, top, hz);
    const out = white === undefined ? [.93, .12, .36] : [.86, .05, .50];
    const at = seat(parts, [.02, top + .020, hz + (white === undefined ? .035 : .025)], out, look);
    if (white === undefined) eye(s, at, look, iris, out, [.66, .66]); else gaze(s, at, look, iris, out, { white });
};
// A bill of two halves: [z, height, half width, half depth] from base to tip.
export const beak = (s, y0, z0, upper, lower, colour, ridge = 1) => {
    for (const [row, sign] of [[upper, 1], [lower, -1]]) if (row) s.sheet((u, v) => {
        const q = v * (row.length - 1), i = min(row.length - 2, Math.floor(q)), f = q - i, [z, y, w, d] = row[i].map((a, k) => a + (row[i + 1][k] - a) * f), a = u * PI;
        return [w * cos(a), y0 + y + sign * d * sin(a) ** ridge, z0 + z];
    }, 10, (row.length - 1) * 4, (x, y, z, u, v) => typeof colour === 'function' ? colour(v, u, sign) : sign < 0 ? tone(colour, .82) : mix(tone(colour, .88), tone(colour, 1.12), sin(u * PI)), 'shell', { flip: sign > 0 });
};

const parrot = bird({ body: 0x23ad48, chest: 0xf9c31e, wing: 0x1fa04a, rows: [0xe93c26, 0x24ab4b, 0x1f74d2], tip: 0x1f74d2, iris: 0x5a3216, long: .56, leg: 0x8c8079, tail: [0xe0402c, 0x1f74d2, 0x1f9e4a, 0x1a5fb8],
    size: 1.14, fat: 1.06, thick: 1.25, look: .043, white: 0xffffff,
    paint: (x, y, z, n, b) => {
        const front = z - .5 * max(0, -y - .1) * .3;
        if (y > .036 && z > .030 && abs(x) < .085) return 0xe5371f;
        if (y > -.078 && y < .062 && z > -.005 && abs(x) > .025) return 0xfbe9cd;
        if (y > -.150 && z > -.040 && y < .02) return y < -.115 ? 0x23ad48 : 0xe8412a;
        if (y > -.150) return 0x23ad48;
        return front > -.30 + .12 * n.y || n.y < -.15 ? mix(0xfac71f, 0xf0a514, step(-n.y, .3, 1) * .7).getHex() : b < -.02 && z < -.42 ? 0x1f74d2 : 0x23ad48;
    },
    head: (s, y, z) => {
        beak(s, y - .012, z + .100, [[0, .020, .058, .070], [.055, .014, .051, .064], [.100, -.020, .036, .048], [.118, -.072, .015, .024], [.108, -.106, .002, .004]], [[0, -.036, .044, .038], [.050, -.040, .034, .032], [.074, -.046, .007, .009]], (v, u, up) => up > 0 ? mix(0xa39d97, 0x57514e, step(v, .35, 1)) : 0x4f4a48);
        for (let i = 0; i < 5; i++) s.leaf([(i - 2) * .018, y + .112, z - .02 - .012 * i], [(i - 2) * .20, .75 + .1 * sin(i * 3), -1], .125 - .012 * abs(i - 2), .030, 0x27b84e, { droop: -.15, steps: 4, kind: 'fur' });
    } });
const toucan = bird({ body: 0x20222e, chest: 0xfff0c4, wing: 0x23283a, tip: 0x171a26, bill: 0xffa52a, leg: 0x5a7f9a, iris: 0x2a1c18, tail: [0x20222e, 0x20222e, 0x2a3044, 0x2a3044],
    paint: (x, y, z, n, b) => hypot(abs(x) - .105, y - .025, z - .048) < .060 ? 0x4fb8d8 : z > -.02 + max(0, -y - .10) * .3 && y < .035 && y > -.200 && n.z > -.25 ? 0xfff0c4 : y < -.20 && y > -.255 && n.z > .2 ? 0xe8432c : 0x20222e,
    head: (s, y, z) => beak(s, y - .010, z + .080, [[0, .025, .062, .070], [.10, .040, .058, .074], [.22, .030, .046, .062], [.32, .000, .028, .040], [.375, -.045, .008, .014]], [[0, -.020, .056, .045], [.12, -.012, .050, .042], [.24, -.012, .038, .032], [.33, -.025, .018, .016], [.36, -.045, .004, .004]],
        (v, u, up) => v < .06 ? INK : v > .84 ? 0x2a1a1c : up > 0 ? mix(0xffc63a, 0xf56a1f, step(v, .15, .75)) : mix(0xf58a26, 0xc9371f, v)) });
const gull = bird({ body: 0xfbfaf3, chest: 0xffffff, wing: 0x9fb0be, tip: 0x3a4350, bill: 0xf8b52c, leg: 0xf0a040, iris: 0xf5d24a, webbed: true, tail: [0xffffff, 0xf4f4ee, 0xffffff, 0xf4f4ee],
    head: (s, y, z) => { beak(s, y - .018, z + .095, [[0, .012, .034, .034], [.080, .012, .026, .028], [.130, .000, .016, .022], [.158, -.028, .003, .005]], [[0, -.010, .028, .022], [.080, -.012, .022, .020], [.135, -.016, .004, .005]], 0xf8b52c); s.ball([0, y - .048, z + .195], [.016, .012, .018], 0xe03a26, 'shell', { nu: 7, nv: 5 }); } });
const pelican = bird({ tall: true, body: 0xf5f3f1, chest: 0xffffff, wing: 0xd9dbe4, rows: [0xf1f1f4, 0xd3d6e0, 0x8f93aa], tip: 0x8f93aa, leg: 0xf28a1c, iris: 0x4a2c18, webbed: true, fat: 1.20, thick: 1.65, size: 1.10, look: .036, white: 0xffffff,
    head: (s, y, z) => {
        beak(s, y - .005, z + .080, [[0, .010, .056, .040], [.16, .000, .048, .026], [.34, -.022, .042, .018], [.45, -.045, .026, .014], [.485, -.075, .004, .010]], null, 0xffa92e);
        s.sheet((u, v) => { const a = u * PI, w = .054 * (1 - .35 * v) * (v > .94 ? .3 : 1), d = .120 * sin(PI * min(1, .10 + v * .90)) ** .8; return [w * cos(a), y + .002 - .055 * v - d * sin(a), z + .075 + .42 * v]; }, 12, 12, (x, q, r, u, v) => mix(0xf9ae66, 0xf09a4e, .5 + .5 * sin(u * 9)), 'leather');
        for (let i = 0; i < 6; i++) s.leaf([(i - 2.5) * .014, y + .085, z - .050], [(i - 2.5) * .22, .60, -1], .13, .024, 0xffffff, { droop: .15, steps: 4, kind: 'fur' });
    } });
const ibis = bird({ tall: true, body: 0xf0452f, chest: 0xff6a48, wing: 0xe23526, tip: 0xc02425, bill: 0x4a2c2a, leg: 0xd98a7a, iris: 0x2a1c18, size: .92,
    paint: (x, y, z) => z > .045 && y < .05 && y > -.06 ? 0xf5a28a : undefined,
    head: (s, y, z) => s.tube(smooth([[0, y - .010, z + .085], [0, y - .015, z + .22], [0, y - .070, z + .36], [0, y - .165, z + .44]], 10), t => .034 * (1 - t) ** .7 + .007, t => mix(0x8a4a42, 0x2c1c1e, t * 1.6), 'shell', { sides: 9, steps: 18 }) });

// Skin around the rings of `coil`, marked so that wildlife.js can unroll them.
const snake = (radius, light, dark, belly, tongue) => s => {
    const rings = coil(), n = rings.length - 1, axes = ['x', 'y', 'z'];
    s.sheet((u, v) => {
        const j = Math.round(v * n), { center, up, side } = rings[j], a = u % 1 * TAU, r = radius * min(1, .10 + (j / 27) ** .8 * .9);
        return axes.map(k => center[k] + r * (sin(a) * side[k] + cos(a) * up[k]) - (k === 'y' ? radius - r : 0));
    }, 14, n, (x, y, z, u, v) => {
        const q = abs((u + .5) % 1 - .5) * 2;
        return q > .76 ? belly : mix(light, tone(light, .82), q);
    }, 'scales', { grain: (u, v) => [v * 5, (u - .5) * .4, RING + v * n, 1] });
    const head = [limb([0, .600, .150], [0, .628, .205], radius * .95, .082, .05), ball([0, .650, .240], [.128, .098, .128], .05), ball([0, .628, .340], [.090, .064, .072], .06), ball([.066, .702, .276], [.044, .034, .046], .04)];
    skin(s, head,
        (x, y, z, n) => n.y < -.25 || y < .606 ? belly : abs(x) < .052 && z < .27 && z > .12 && y > .70 ? mix(light, dark, .6) : light, 'scales', .028);
    const look = [.76, .10, .64];
    gaze(s, seat(head, [.03, .690, .270], look, .040), .040, tongue ? 0xd99a2b : 0x7a4c18, look, { slit: tongue ? .45 : 1 });
    both(e => {
        s.ball([e * .026, .652, .408], [.007, .006, .006], 0x24401f, 'skin', { nu: 5, nv: 4 });
        s.tube(smooth([[e * .118, .640, .262], [e * .086, .610, .356], [0, .600, .412]], 6), .0065, dark, 'scales', { sides: 4, steps: 7 });
        if (tongue) s.tube([[0, .606, .400], [0, .604, .455], [e * .026, .598, .505]], [.007, .002], 0xd9303a, 'skin', { sides: 4, steps: 4 });
    });
};

function shark(s) {
    const back = 0x4a7488, belly = 0xeef4ea;
    skin(s, [
        ball([0, .010, .10], [.235, .270, .62]), limb([0, .025, .35], [0, .030, .92], .215, .110, .16), ball([0, .035, 1.02], [.115, .070, .110], .10), ball([0, -.110, .72], [.135, .090, .20], .08),
        limb([0, .020, -.30], [0, .030, -.86], .200, .066, .16), limb([0, .030, -.86], [0, .045, -1.06], .064, .042, .06),
    ], (x, y, z, n) => mix(mix(back, 0x34586c, step(n.y, .3, 1) * .7), belly, step(-n.y - .15 * sin(z * 5), .02, .24)), 'fur', .050);
    // [z, y] outlines, thick at the leading edge.
    const fin = (line, thick, at, turn, c = back) => s.at(at, turn, 1, f => f.at([0, 0, 0], [0, -PI / 2, 0], 1, p => p.plate(smooth(line, line.length * 4, true), (x, y) => max(.006, thick * (1 - abs(y) * 1.5)), (x, y) => mix(c, tone(c, .70), abs(y) * 1.7), 'skin', { bevel: .3 })));
    fin([[.18, -.06], [-.02, .16], [-.24, .50], [-.33, .54], [-.30, .34], [-.27, .10], [-.30, -.06]], .070, [0, .255, .02], null);
    fin([[.08, -.03], [-.06, .10], [-.17, .16], [-.14, .02], [-.16, -.04]], .036, [0, .165, -.62], null);
    fin([[.08, -.03], [-.06, .10], [-.15, .14], [-.12, .02], [-.14, -.04]], .030, [0, -.080, -.66], [0, 0, PI]);
    fin([[.08, .0], [-.10, .20], [-.33, .50], [-.44, .56], [-.34, .28], [-.20, .06], [-.26, -.12], [-.34, -.32], [-.24, -.30], [-.04, -.10]], .050, [0, .040, -.98], null);
    both(e => {
        fin([[.18, -.05], [.04, .20], [-.16, .52], [-.27, .60], [-.24, .36], [-.16, .12], [-.18, -.05]], .060, [e * .185, -.075, .30], [0, 0, e * -1.78]);
        fin([[.07, -.03], [-.04, .10], [-.13, .15], [-.10, -.03]], .030, [e * .105, -.115, -.50], [0, 0, e * -2.1]);
        for (let k = 0; k < 5; k++) { const z = .52 - k * .055, r = .222 + .006 * k; s.tube([-.5, -.1, .35].map(a => [e * r * cos(a) * 1.02, .025 + r * sin(a) * 1.05, z - .02 * cos(a)]), .008, 0x24414f, 'skin', { sides: 4, steps: 6 }); }
        s.tube(smooth([[0, -.085, .985], [e * .080, -.095, .940], [e * .128, -.105, .800], [e * .150, -.085, .700]], 9), .010, 0x2a3a44, 'skin', { sides: 5, steps: 12 });
        for (let k = 0; k < 8; k++) { const t = (k + .3) / 8, x = .030 + .100 * sin(t * 1.5), z = .975 - .24 * t; cone(s, [e * x, -.092, z], [e * x * .96, -.135, z - .004], .013, 0xffffff, 'shell', 4, 1); }
        s.ball([e * .062, .010, 1.090], [.012, .009, .012], INK, 'skin', { nu: 6, nv: 4 });
        s.tube([[e * .205, .070, .40], [e * .232, .060, .05], [e * .155, .055, -.45], [e * .062, .045, -.92]], .005, 0x6f98a8, 'skin', { sides: 4, steps: 12 });
    });
    eye(s, [.118, .075, .855], .030, 0x20242a, [.95, .12, .25], [.60, .60]);
    s.tube([[.236, .080, .10], [.215, .130, -.02], [.200, .110, -.13]], .006, 0xc9d8d8, 'skin', { sides: 4, steps: 4 });
}

const beasts = {
    goat, jaguar, peccary: boar, porcupine, gator, iguana, turtle, crab, parrot, toucan, gull, pelican, ibis, shark,
    snake: snake(.062, 0x49b53a, 0x1f7431, 0xf3dd96), boa: snake(.088, 0xc4843f, 0x5e371f, 0xf1dcaa, true),
};
export const beastNames = Object.keys(beasts);
const ready = new Map();
export function drawBeast(name, rough = 0) {
    const model = new Sculpt(name.length + name.charCodeAt(1), rough);
    beasts[name](model);
    return model.geometry();
}
// `rough` 1 and 2 are the same animal from afar, with fewer triangles.
export function beastShape(name, rough = 0) {
    if (!beasts[name]) return;
    const key = rough ? name + rough : name;
    if (!ready.has(key)) {
        const made = !rough && prepared('beast-' + name);
        ready.set(key, made ? shapeOf(made) : drawBeast(name, rough));
    }
    return ready.get(key);
}
