import { prepared, shapeOf } from './ahead.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';
import { ball, limb, skin } from './organic.js';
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
const cone = (s, from, to, r, colour, kind = 'shell', sides = 6, steps = 2) => s.tube([from, to], t => r * (1 - t) + .001, colour, kind, { sides, steps, cap: false });

function goat(s) {
    const coat = 0xd2a068, light = 0xf0d6a8;
    skin(s, [
        ball([0, .73, -.04], [.235, .235, .47]), ball([0, .70, .27], [.20, .25, .20], .12), ball([.05, .76, -.36], [.17, .21, .19], .12),
        limb([0, .80, .33], [0, 1.09, .58], .170, .120, .14), ball([0, 1.16, .66], [.125, .130, .160], .08), limb([0, 1.12, .74], [0, 1.045, .93], .098, .066, .07),
        limb([.115, .62, .31], [.145, .35, .325], .105, .062, .10), limb([.145, .35, .325], [.147, .075, .325], .058, .046, .04), ball([.148, .045, .345], [.060, .050, .078], .03),
        limb([.115, .66, -.34], [.150, .42, -.285], .135, .080, .10), limb([.150, .42, -.285], [.150, .29, -.375], .070, .052, .05), limb([.150, .29, -.375], [.150, .075, -.335], .050, .045, .04), ball([.150, .045, -.318], [.058, .050, .076], .03),
        limb([0, .88, -.48], [0, 1.00, -.66], .060, .022, .06), ball([.045, 1.06, .90], [.045, .042, .05], .04),
    ], (x, y, z, n) => {
        if (y < .095) return 0x3a2c28;
        let c = mix(coat, light, step(-n.y, .1, .8) * .8 + step(z, .80, .95) * .5).getHex();
        c = mix(c, 0x8a5c38, step(y, .84, .98) * step(-z, -.18, .1) * .6 + step(.36 - y, 0, .2) * .5).getHex();
        return c;
    }, 'fur', .043);
    eye(s, [.096, 1.185, .735], .036, 0xe0a03a, [.9, .12, .42], [.72, .44]);
    both(e => {
        s.at([0, 0, 0], null, [e, 1, 1], h => {
            h.tube(smooth([[.060, 1.25, .62], [.095, 1.44, .56], [.135, 1.55, .40], [.165, 1.52, .22], [.180, 1.40, .13]], 12), t => .052 * (1 - t) ** .8 + .006, t => mix(0x6b5a4a, 0x2c2622, t), 'shell', { sides: 9, steps: 26, bump: t => 1 + .13 * sin(t * 95) });
            h.leaf([.10, 1.20, .60], [1, .02, -.35], .25, .062, 0xb98352, { droop: .35, fold: .6, steps: 5, kind: 'fur' });
            h.ball([.030, 1.055, .985], [.014, .010, .008], INK, 'skin', { nu: 6, nv: 4 });
        });
    });
    const lock = (from, to, r, colour) => s.tube(smooth([from, from.map((v, k) => (v + to[k]) / 2 + (k === 2 ? .012 : 0)), to], 5), t => r * (1 - t) ** .6 + .002, t => mix(colour, 0xf0dcb4, t * .6), 'fur', { sides: 5, steps: 5 });
    for (let i = 0; i < 9; i++) { const a = i / 9 * TAU, q = .024 * (i % 3) / 2 + .008; lock([q * sin(a), .985, .885 + q * cos(a)], [q * 1.3 * sin(a), .80 - .035 * (i % 3), .845 + q * cos(a)], .024, 0xe0bd88); }
    for (let i = 0; i < 26; i++) { const a = ((i * .618) % 1 - .5) * 2.0, y = .70 - .13 * (i % 4) / 3; lock([.165 * sin(a), y, .27 + .185 * cos(a)], [.175 * sin(a), y - .16, .27 + .195 * cos(a)], .026, 0xddb27a); }
}

function jaguar(s) {
    const coat = 0xf0a23a;
    skin(s, [
        ball([0, .555, -.02], [.195, .190, .48]), ball([.055, .580, .28], [.155, .195, .190], .12), ball([.055, .570, -.34], [.155, .185, .190], .12),
        limb([0, .60, .38], [0, .685, .56], .175, .150, .12), ball([0, .725, .665], [.178, .158, .165], .08), ball([.052, .655, .815], [.074, .062, .070], .06), ball([0, .690, .790], [.066, .062, .088], .06), ball([0, .600, .775], [.080, .042, .072], .05),
        ball([.128, .865, .615], [.058, .066, .030], .045),
        limb([.115, .50, .31], [.146, .26, .325], .115, .076, .10), limb([.146, .26, .325], [.150, .075, .330], .070, .062, .05), ball([.150, .052, .378], [.080, .050, .102], .05),
        limb([.105, .52, -.32], [.150, .33, -.250], .145, .088, .10), limb([.150, .33, -.250], [.150, .20, -.370], .076, .058, .06), limb([.150, .20, -.370], [.150, .070, -.335], .056, .056, .04), ball([.150, .050, -.290], [.076, .048, .098], .05),
    ], (x, y, z, n) => {
        let c = mix(coat, 0xd97f1e, step(n.y, .35, 1) * .55).getHex();
        c = mix(c, 0xfff1d2, step(-n.y, .05, .7) * (y > .36 ? .9 : .35) + step(.60 - abs(x) * 1.6 - y, .0, .18) * step(y, .30, .40) * .55 + step(z, .77, .83) * step(.70 - y, -.02, .05)).getHex();
        if (hypot(abs(x) - .128, (y - .875)) < .038 && z > .625) return 0xf6cfa0;
        return y > .86 && z < .62 && abs(x) > .08 ? 0x3a2a20 : c;
    }, 'fur', .040);
    s.tube(smooth([[0, .600, -.46], [.02, .500, -.68], [.12, .340, -.92], [.27, .330, -1.12], [.34, .480, -1.22]], 14), t => .056 - .010 * t, t => t > .93 || (t > .28 && sin(t * 46) > .15) ? INK : t > .5 ? 0xf6d59c : coat, 'fur', { sides: 10, steps: 30 });
    eye(s, [.098, .752, .783], .034, 0xd9d94a, [.55, .10, .85], [.50, .72]);
    s.ball([0, .706, .872], [.040, .028, .024], 0x8a3f3c, 'skin', { nu: 10, nv: 7 });
    s.tube([[0, .690, .882], [0, .655, .884]], .007, 0x5a3524, 'skin', { sides: 4, steps: 1 });
    both(e => {
        s.tube([[0, .650, .882], [e * .045, .632, .872], [e * .090, .645, .835]], .007, 0x5a3524, 'skin', { sides: 4, steps: 4 });
        for (let i = 0; i < 4; i++) s.tube([[e * .070, .672 - i * .014, .862], [e * .19, .690 - i * .030, .885], [e * .30, .680 - i * .050, .855]], [.0045, .002], CREAM, 'straw', { sides: 3, steps: 3, cap: false });
        for (const z of [.46, -.215]) for (const q of [-.036, 0, .036]) cone(s, [e * .150 + q, .040, z], [e * .150 + q, .014, z + .040], .012, IVORY, 'shell', 5, 1);
        // Solid spots on brow and legs; the coat shader adds the rosettes.
        for (const [x, y, z, r] of [[.05, .872, .70, .022], [.09, .850, .735, .020], [.145, .790, .735, .018], [.030, .835, .775, .016], [.170, .730, .700, .020], [.160, .660, .660, .024]]) s.ball([e * x, y, z], [r, r * .7, r], INK, 'skin', { nu: 10, nv: 6 });
    });
}

function boar(s) {
    const coat = 0x5e3f34;
    skin(s, [
        ball([0, .560, -.06], [.235, .225, .47]), ball([0, .610, .20], [.205, .245, .230], .12), ball([.05, .555, -.34], [.175, .195, .185], .10),
        limb([0, .600, .36], [0, .575, .62], .200, .145, .12), limb([0, .560, .64], [0, .500, .925], .125, .070, .08), ball([.062, .520, .700], [.072, .070, .100], .06),
        limb([.115, .44, .31], [.146, .24, .325], .098, .058, .09), limb([.146, .24, .325], [.150, .070, .328], .054, .043, .04), ball([.150, .042, .345], [.054, .046, .070], .03),
        limb([.110, .46, -.33], [.150, .28, -.285], .125, .068, .09), limb([.150, .28, -.285], [.150, .18, -.355], .056, .045, .04), limb([.150, .18, -.355], [.150, .070, -.330], .044, .042, .03), ball([.150, .042, -.315], [.052, .046, .068], .03),
        limb([0, .66, -.50], [0, .60, -.62], .030, .016, .04),
    ], (x, y, z, n) => y < .088 ? 0x241c1c : mix(mix(mix(coat, 0x35241f, step(n.y, .2, 1) * .7), 0x9a7460, step(-n.y, .1, .8) * .6 + step(z, .74, .92) * .5), 0xeed9b0, (1 - step(abs(z - .30 + .42 * (y - .52)), .030, .085)) * step(y, .30, .46) * .75), 'fur', .043);
    s.at([0, .500, .945], [PI / 2 + .16, 0, 0], 1, n => n.lathe([[.070, -.02], [.080, .005], [.072, .025], [0, .030]], 0xc98a78, 'skin', { sides: 18 }));
    eye(s, [.108, .635, .690], .026, 0x6b3d1f, [.85, .22, .45]);
    both(e => {
        s.ball([e * .030, .503, .980], [.014, .022, .008], INK, 'skin', { nu: 7, nv: 5 });
        s.tube([[e * .070, .465, .860], [e * .120, .480, .895], [e * .135, .565, .890]], t => .020 * (1 - t) + .003, IVORY, 'shell', { sides: 7, steps: 7 });
        s.at([0, 0, 0], null, [e, 1, 1], h => h.leaf([.105, .720, .520], [.50, 1.1, -.10], .19, .072, 0x7a5446, { droop: .10, fold: .7, steps: 5, kind: 'fur', shape: t => min(1, .8 + t) * (1 - t ** 2.4) ** .6 }));
    });
    for (let i = 0; i < 90; i++) {
        const t = i / 90, z = .50 - .98 * ((i * .618) % 1), x = (s.random() - .5) * .22, y = .60 + .225 * Math.sqrt(max(.1, 1 - ((z + .0) / .60) ** 2)) - x * x * 2 + (z > .1 ? .02 : -.02), l = .14 + .11 * step(z, -.3, .25) * (1 - step(z, .38, .5));
        s.tube([[x, y - .04, z], [x * 1.25, y + l * .62, z - l * .36], [x * 1.4, y + l * .85, z - l]], [.016, .002], t % .2 < .1 ? 0x2c1e1a : 0x8a6a58, 'fur', { sides: 3, steps: 2, cap: false });
    }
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
    const flesh = 0x7fae48;
    skin(s, [
        ball([0, .200, 0], [.320, .105, .400]), limb([0, .235, .36], [0, .285, .535], .095, .090, .07), ball([0, .300, .600], [.110, .098, .120], .07), ball([0, .278, .690], [.062, .052, .055], .05),
        limb([.215, .195, .215], [.375, .130, .285], .092, .076, .06), limb([.375, .130, .285], [.455, .045, .285], .070, .050, .04), ball([.480, .030, .300], [.074, .030, .080], .04),
        limb([.215, .195, -.215], [.370, .130, -.270], .092, .078, .06), limb([.370, .130, -.270], [.450, .045, -.270], .070, .052, .04), ball([.474, .030, -.262], [.070, .030, .078], .04),
        limb([0, .165, -.42], [0, .105, -.600], .045, .008, .04),
    ], (x, y, z, n) => mix(mix(flesh, 0x4f7d34, step(n.y, .2, 1) * .5), 0xf0e3a4, step(-n.y, .05, .7) * .9), 'scales', .040);
    // Shell: thirteen plates with a flared rim.
    const seam = [[0, 0]]; for (let i = 0; i < 6; i++) seam.push([.62 * sin(i / 6 * TAU), .62 * cos(i / 6 * TAU)]); for (let i = 0; i < 12; i++) seam.push([1.12 * sin((i + .5) / 12 * TAU), 1.12 * cos((i + .5) / 12 * TAU)]);
    const plate = (px, pz) => { let a = 9, b = 9; for (const [q, w] of seam) { const d = hypot(px - q, pz - w); if (d < a) { b = a; a = d; } else if (d < b) b = d; } return [a, step(b - a, .0, .16)]; };
    s.sheet((u, v) => {
        const a = u % 1 * TAU, dome = min(1, v / .86), r = v < .86 ? sin(dome * PI / 2) : 1 + (v - .86) * .85, q = plate(r * sin(a), r * cos(a))[1];
        return v === 0 ? [0, .530, 0] : [.400 * r * sin(a), (v < .86 ? .255 + .275 * cos(dome * PI / 2) ** .85 : .255 - (v - .86) * .42) + .018 * q, .470 * r * cos(a)];
    }, 48, 22, (x, y, z) => { const [d, q] = plate(x / .40, z / .47); return mix(0x4a3016, mix(0xe8ab4c, 0x96602c, step(d, .04, .34)), q); }, 'shell', { flip: true });
    s.lathe([[0, .175], [.27, .175], [.39, .200], [.445, .215]].map(([r, y]) => [r, y]), 0xe3c98c, 'shell', { sides: 30 });
    eye(s, [.078, .335, .662], .025, 0x5a3a1c, [.8, .25, .5]);
    both(e => { s.tube([[e * .086, .292, .650], [e * .050, .272, .722], [0, .270, .742]], .006, 0x3f5a26, 'scales', { sides: 4, steps: 5 }); s.ball([e * .018, .305, .738], [.006, .006, .006], INK, 'skin', { nu: 5, nv: 4 }); });
    claws(s, .480, .300, 0xe9dcb4, .012); claws(s, .474, -.262, 0xe9dcb4, .012);
}

function crab(s) {
    const red = 0xe8502c, deep = 0xb5321f, pale = 0xffd9a8;
    s.sheet((u, v) => {
        const a = u % 1 * TAU, b = v * PI, x = sin(b) * sin(a), y = cos(b), z = sin(b) * cos(a), k = (abs(x) ** 2.6 + abs(z) ** 2.6 + 1e-9) ** (-1 / 2.6) * hypot(x, z) || 1;
        const teeth = abs(y) < .35 && z > .1 ? .018 * abs(sin(a * 9)) : 0;
        return v === 0 || v === 1 ? [0, .222 + .135 * y, 0] : [x * k * (.285 + teeth) * (1 + .12 * z), .222 + y * (y > 0 ? .135 : .110), z * k * (.205 + teeth)];
    }, 40, 16, (x, y, z) => y < .195 ? pale : mix(mix(red, deep, step(.30 - y, 0, .1) * .4), 0xff8a4a, step(sin(x * 24) * sin(z * 26 + 1), .3, .8) * .65), 'shell', { flip: true });
    for (const [x, z] of [[-.10, .04], [.10, .04], [-.06, -.09], [.06, -.09], [0, .10]]) s.ball([x, .338 - x * x - z * z, z], [.030, .016, .030], 0xff9a5a, 'shell', { nu: 9, nv: 5 });
    both(e => s.at([0, 0, 0], null, [e, 1, 1], c => {
        for (let j = 0; j < 4; j++) {
            const z = .085 - j * .078, out = .43 - .022 * abs(j - 1.2);
            c.tube(smooth([[.20, .205, z * .9], [.315, .275, z * 1.35], [.395, .185, z * 1.65], [out, .010, z * 1.95 - .01]], 9), t => .036 * (1 - t) ** .6 + .005, t => abs(t - .40) < .06 || abs(t - .70) < .05 ? pale : t > .88 ? 0x5a2a20 : mix(red, deep, t * .5), 'shell', { sides: 7, steps: 15 });
        }
        c.tube(smooth([[.200, .215, .120], [.315, .235, .205], [.330, .320, .270]], 7), t => .046 + .010 * sin(t * PI), t => abs(t - .55) < .08 ? pale : red, 'shell', { sides: 9, steps: 10 });
        c.at([.330, .380, .290], [.55, -.30, -.12], 1, k => {
            k.ball([0, 0, 0], [.098, .115, .074], (x, y) => mix(red, 0xff8a4a, .5 + .5 * y), 'shell', { nu: 16, nv: 11 });
            for (const d of [-1, 1]) k.tube(smooth([[d * .040, .070, 0], [d * .082, .155, .006], [d * .050, .240, .010], [d * .008, .272, .010]], 9), t => (d > 0 ? .036 : .046) * (1 - t) ** .7 + .004, t => t > .70 ? 0x3a211e : mix(red, 0xff9a5a, t), 'shell', { sides: 8, steps: 12, flat: .8 });
            for (let i = 0; i < 4; i++) for (const d of [-1, 1]) k.ball([d * (.046 - .003 * i), .120 + i * .034, .008], [.011, .012, .011], IVORY, 'shell', { nu: 6, nv: 4 });
        });
        c.tube([[.072, .285, .160], [.082, .400, .180]], [.018, .021], red, 'shell', { sides: 8, steps: 3 });
        c.ball([.082, .420, .186], .040, INK, 'glass', { nu: 14, nv: 9 }); c.ball([.092, .438, .216], .011, 0xffffff, 'glass', { nu: 6, nv: 4 });
        c.tube(smooth([[.030, .255, .190], [.060, .300, .290], [.120, .310, .360]], 6), [.007, .002], deep, 'shell', { sides: 4, steps: 7 });
        c.ball([.030, .188, .196], [.028, .036, .018], 0xe8885c, 'shell', { nu: 9, nv: 6 });
    }));
}

// Birds share a teardrop body, folded wings of layered feathers and a fan tail.
const bird = o => s => {
    const { tall, body, wing, tip = wing, chest, bill, leg = 0xe8973c, iris = 0x2a1c18, long, size = 1 } = o;
    const h = tall ? .46 : .29, top = h + (tall ? .455 : .240), hz = tall ? .235 : .175;
    skin(s, [
        ball([0, h + .025, -.015], [.158, .160, .245]), ball([0, h + .010, .110], [.138, .155, .135], .08), limb([0, h + .020, -.16], [0, h - .010, -.340], .095, .036, .08),
        limb([0, h + .060, .130], [0, top - .060, hz - (tall ? .015 : .02)], tall ? .100 : .130, tall ? .070 : .112, .10), ball([0, top, hz], [.118 * size, .114 * size, .128 * size], .07),
        limb([.070, h - .040, .015], [.074, h - (tall ? .19 : .13), .0], .062, .026, .06),
    ], (x, y, z, n) => o.paint?.(x, y - top, z - hz, n, y - h) ?? mix(mix(body, chest, step(z - (y - h) * .1, .06, .16) * step(n.z, -.1, .5)), chest, step(-n.y, .2, .8) * .7), 'fur', .034);
    both(e => s.at([0, 0, 0], null, [e, 1, 1], w => {
        w.tube([[.074, h - (tall ? .15 : .09), .0], [.071, .030, .0]], [.021, .016], (t) => sin(t * 60) > .6 ? tone(leg, .75) : leg, 'leather', { sides: 7, steps: tall ? 14 : 7 });
        for (const a of [-.55, 0, .55, PI]) w.tube([[.071, .026, 0], [.071 + .055 * sin(a), .020, .055 * cos(a)], [.071 + .100 * sin(a) * (a === PI ? .7 : 1), .008, .100 * cos(a) * (a === PI ? .7 : 1)]], t => .014 * (1 - t) + .004, t => t > .85 ? 0x3a2a20 : leg, 'leather', { sides: 5, steps: 4 });
        if (o.webbed) w.plate([[-.055, .085], [.0, .098], [.055, .085], [0, 0]].map(([x, z]) => [x, z]), .008, tone(leg, 1.1), 'leather');
        // The folded wing: a cupped shield, then coverts and flight feathers.
        w.sheet((u, v) => { const a = u * PI, q = sin(PI * min(1, .10 + v * .86)) ** .65; return [.138 + .046 * sin(a) * q - .050 * v * v, h + .060 + .118 * cos(a) * q - .060 * v, .165 - .40 * v]; }, 10, 10, (x, y, z, u, v) => mix(tone(wing, 1.12), wing, v), 'fur');
        const feather = (row, i, n, l, r, c) => { const t = i / (n - 1); w.leaf([.172 - .012 * t + row * .006, h + .135 - .190 * t - row * .020, .050 - row * .090 + .04 * sin(t * PI)], [-.16, -.16 - .14 * t, -1], l * (1 - .22 * t), r, (x, y, z, u, v) => mix(tone(c, u === .5 ? .70 : .95), tone(c, 1.22), v * .7), { droop: .05, fold: -.35, steps: 4, twist: 1.25, kind: 'fur', shape: q => min(1, .55 + q * 2) * (1 - q ** 5) ** .5 }); };
        for (let i = 0; i < 5; i++) feather(0, i, 5, .20, .040, tone(wing, 1.18));
        for (let i = 0; i < 5; i++) feather(1, i, 5, .25, .040, wing);
        for (let i = 0; i < 5; i++) feather(2, i, 5, .32, .036, tip);
    }));
    for (let i = 0; i < 7; i++) { const a = (i - 3) * .13, c = o.tail?.[abs(i - 3)] ?? tone(tip, .85 + .1 * (i % 2)); s.leaf([a * .22, h + .010 - abs(a) * .02, -.250], [a, -.20 - (long ? .10 : 0), -1], (long ?? .36) * (1 - abs(a) * .55), .044, (x, y, z, u, v) => mix(tone(c, u === .5 ? .72 : .95), tone(c, 1.2), v), { droop: .04, fold: .25, steps: 4, kind: 'fur', shape: q => min(1, .5 + q) * (1 - q ** 6) ** .5 }); }
    o.head(s, top, hz);
    eye(s, [.098 * size, top + .028, hz + .052], .026, iris, [.93, .12, .36], [.66, .66]);
};
// A bill of two halves: [z, height, half width, half depth] from base to tip.
export const beak = (s, y0, z0, upper, lower, colour, ridge = 1) => {
    for (const [row, sign] of [[upper, 1], [lower, -1]]) if (row) s.sheet((u, v) => {
        const q = v * (row.length - 1), i = min(row.length - 2, Math.floor(q)), f = q - i, [z, y, w, d] = row[i].map((a, k) => a + (row[i + 1][k] - a) * f), a = u * PI;
        return [w * cos(a), y0 + y + sign * d * sin(a) ** ridge, z0 + z];
    }, 10, (row.length - 1) * 4, (x, y, z, u, v) => typeof colour === 'function' ? colour(v, u, sign) : sign < 0 ? tone(colour, .82) : mix(tone(colour, .88), tone(colour, 1.12), sin(u * PI)), 'shell', { flip: sign > 0 });
};

const parrot = bird({ body: 0x2fb84e, chest: 0x9adf4a, wing: 0x1f9e55, tip: 0x1f6fc0, bill: 0x2c2a30, iris: 0xf5a92c, long: .56, tail: [0xe0402c, 0x2fb84e, 0x1f6fc0, 0x1f9e55],
    paint: (x, y, z, n, b) => z > .02 && y > -.075 && abs(x) > .040 && y < .062 ? 0xfdf2d6 : y > .060 && z > -.05 ? 0xe8432c : undefined,
    head: (s, y, z) => {
        beak(s, y - .012, z + .085, [[0, .015, .050, .062], [.050, .010, .044, .056], [.092, -.020, .030, .042], [.106, -.070, .012, .020], [.098, -.098, .002, .004]], [[0, -.030, .038, .035], [.045, -.034, .030, .030], [.066, -.040, .006, .008]], 0x3a3238);
        for (let i = 0; i < 5; i++) s.leaf([(i - 2) * .018, y + .100, z - .02 - .01 * i], [(i - 2) * .20, 1.0 + .1 * sin(i * 3), -.75], .15 - .012 * abs(i - 2), .026, 0xe8432c, { droop: -.15, steps: 4, kind: 'fur' });
    } });
const toucan = bird({ body: 0x20222e, chest: 0xfff0c4, wing: 0x23283a, tip: 0x171a26, bill: 0xffa52a, leg: 0x5a7f9a, iris: 0x2a1c18, tail: [0x20222e, 0x20222e, 0x2a3044, 0x2a3044],
    paint: (x, y, z, n, b) => hypot(abs(x) - .105, y - .025, z - .048) < .060 ? 0x4fb8d8 : z > -.02 + max(0, -y - .10) * .3 && y < .035 && y > -.200 && n.z > -.25 ? 0xfff0c4 : y < -.20 && y > -.255 && n.z > .2 ? 0xe8432c : 0x20222e,
    head: (s, y, z) => beak(s, y - .010, z + .080, [[0, .025, .062, .070], [.10, .040, .058, .074], [.22, .030, .046, .062], [.32, .000, .028, .040], [.375, -.045, .008, .014]], [[0, -.020, .056, .045], [.12, -.012, .050, .042], [.24, -.012, .038, .032], [.33, -.025, .018, .016], [.36, -.045, .004, .004]],
        (v, u, up) => v < .06 ? INK : v > .84 ? 0x2a1a1c : up > 0 ? mix(0xffc63a, 0xf56a1f, step(v, .15, .75)) : mix(0xf58a26, 0xc9371f, v)) });
const gull = bird({ body: 0xfbfaf3, chest: 0xffffff, wing: 0x9fb0be, tip: 0x3a4350, bill: 0xf8b52c, leg: 0xf0a040, iris: 0xf5d24a, webbed: true, tail: [0xffffff, 0xf4f4ee, 0xffffff, 0xf4f4ee],
    head: (s, y, z) => { beak(s, y - .018, z + .095, [[0, .012, .034, .034], [.080, .012, .026, .028], [.130, .000, .016, .022], [.158, -.028, .003, .005]], [[0, -.010, .028, .022], [.080, -.012, .022, .020], [.135, -.016, .004, .005]], 0xf8b52c); s.ball([0, y - .048, z + .195], [.016, .012, .018], 0xe03a26, 'shell', { nu: 7, nv: 5 }); } });
const pelican = bird({ tall: true, body: 0xfbf1e4, chest: 0xfff8ec, wing: 0xb9c0c8, tip: 0x4a5058, bill: 0xffa03a, leg: 0xe8873a, iris: 0xf5d24a, webbed: true,
    paint: (x, y, z, n) => z > .035 && abs(x) > .05 && abs(y - .02) < .05 ? 0xffc07a : undefined,
    head: (s, y, z) => {
        beak(s, y - .005, z + .080, [[0, .010, .056, .040], [.16, .000, .048, .026], [.34, -.022, .042, .018], [.45, -.045, .026, .014], [.485, -.075, .004, .010]], null, 0xffa03a);
        s.sheet((u, v) => { const a = u * PI, w = .054 * (1 - .35 * v) * (v > .94 ? .3 : 1), d = .120 * sin(PI * min(1, .10 + v * .90)) ** .8; return [w * cos(a), y + .002 - .055 * v - d * sin(a), z + .075 + .42 * v]; }, 12, 12, (x, q, r, u, v) => mix(0xffc46a, 0xf08a32, .5 + .5 * sin(u * 25)), 'leather');
        for (let i = 0; i < 6; i++) s.leaf([(i - 2.5) * .014, y + .085, z - .050], [(i - 2.5) * .16, .45, -1], .17, .018, 0xfff3dc, { droop: .15, steps: 4, kind: 'fur' });
    } });
const ibis = bird({ tall: true, body: 0xf0452f, chest: 0xff6a48, wing: 0xe23526, tip: 0xc02425, bill: 0x4a2c2a, leg: 0xd98a7a, iris: 0x2a1c18, size: .92,
    paint: (x, y, z) => z > .045 && y < .05 && y > -.06 ? 0xf5a28a : undefined,
    head: (s, y, z) => s.tube(smooth([[0, y - .010, z + .085], [0, y - .015, z + .22], [0, y - .070, z + .36], [0, y - .165, z + .44]], 10), t => .034 * (1 - t) ** .7 + .007, t => mix(0x8a4a42, 0x2c1c1e, t * 1.6), 'shell', { sides: 9, steps: 18 }) });

// Skin around the rings of `coil`, marked so that wildlife.js can unroll them.
const snake = (radius, light, dark, belly) => s => {
    const rings = coil(), n = rings.length - 1, axes = ['x', 'y', 'z'];
    s.sheet((u, v) => {
        const j = Math.round(v * n), { center, up, side } = rings[j], a = u % 1 * TAU, r = radius * min(1, .10 + (j / 27) ** .8 * .9);
        return axes.map(k => center[k] + r * (sin(a) * side[k] + cos(a) * up[k]) - (k === 'y' ? radius - r : 0));
    }, 14, n, (x, y, z, u, v) => {
        const q = abs((u + .5) % 1 - .5) * 2, saddle = abs((v * n / 10.5) % 1 - .5) * 2;
        return q > .76 ? belly : q * 1.5 + saddle * .9 < .95 ? dark : mix(light, tone(light, .7), q);
    }, 'scales', { grain: (u, v) => [v * 5, (u - .5) * .4, RING + v * n] });
    skin(s, [limb([0, .600, .150], [0, .622, .205], radius * .92, .070, .05), ball([0, .628, .235], [.102, .066, .110], .05), ball([0, .612, .325], [.066, .044, .062], .05), ball([.048, .668, .262], [.032, .022, .042], .03)],
        (x, y, z, n) => n.y < -.25 ? belly : abs(x) > .035 && abs(x) < .062 && z < .27 && y > .64 ? dark : light, 'scales', .026);
    eye(s, [.070, .660, .278], .022, 0xf5c83c, [.8, .3, .5], [.30, .85]);
    both(e => { s.ball([e * .022, .628, .384], [.006, .005, .005], INK, 'skin', { nu: 5, nv: 4 }); s.tube([[0, .600, .375], [0, .598, .440], [e * .026, .592, .495]], [.007, .002], 0xd9303a, 'skin', { sides: 4, steps: 4 }); s.tube([[e * .092, .612, .250], [e * .062, .600, .345], [0, .598, .388]], .005, dark, 'scales', { sides: 4, steps: 5 }); });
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
    snake: snake(.058, 0x63b936, 0x2c5a24, 0xe9efa2), boa: snake(.088, 0xb9793f, 0x54301c, 0xeed9a6),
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
