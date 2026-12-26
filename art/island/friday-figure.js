import * as T from 'three';
import { aim } from './carpentry.js';
import { withShade } from './draw-order.js';
import { ball, carve, field, limb, skin } from './organic.js';
import { quality } from './quality.js';
import { bind, join, pick } from './robinson.js';
import { Sculpt, mix, tone } from './sculpt.js';

// Friday's own body: a young islander, slimmer than Robinson, with short black
// curls and a wrap of painted bark cloth. The joints lie where Robinson's do, so
// gait.js can plant his feet, but nothing of Robinson's model is touched. All of
// him is one mesh. Forward is +z; bones with L are on -x, his right side.
const TAU = Math.PI * 2, { sin, cos, abs, max, min, PI, hypot, exp, sqrt } = Math;
const { smoothstep, lerp } = T.MathUtils;
const few = quality.name === 'low';
const SKIN = 0x965c36, WARM = 0xa8643a, PALE = 0xb2784c, DEEP = 0x5a3120, PALM = 0xc48c62;
const EYE = [.093, 1.950, .172];
// What craft.js does not know: painted bark cloth and curls (friday.js).
export const TAPA = 13, CURLS = 14;

// [name, parent, place]. Hands, eyes, lids, brows and the corners of the mouth can move as well.
export const joints = [['Hips', null, [0, .886, 0]], ['Chest', 'Hips', [0, 1.027, 0]], ['Head', 'Chest', [0, 1.627, 0]],
    ['Lids', 'Head', [0, EYE[1], EYE[2]]], ['Brows', 'Head', [0, 2.040, .20]], ['Smile', 'Head', [0, 1.805, .20]],
    ...[['L', -1], ['R', 1]].flatMap(([side, e]) => [
        ['Eye' + side, 'Head', [e * EYE[0], EYE[1], EYE[2]]],
        ['Arm' + side, 'Chest', [e * .280, 1.472, 0]], ['Forearm' + side, 'Arm' + side, [e * .422, 1.133, .040]], ['Hand' + side, 'Forearm' + side, [e * .437, .948, .090]],
        ['Thigh' + side, 'Hips', [e * .114, .900, 0]], ['Shin' + side, 'Thigh' + side, [e * .168, .538, .017]], ['Foot' + side, 'Shin' + side, [e * .190, .132, 0]],
    ])];
const index = name => joints.findIndex(joint => joint[0] === name);

// ---- the volumes --------------------------------------------------------
const on = (bone, ...parts) => parts.map(part => ({ ...part, bone }));
const trunk = [
    ...on('Hips', ball([0, .95, -.005], [.200, .12, .146], .08)),
    ...on('Chest',
        ball([0, 1.09, 0], [.184, .17, .130], .10),
        ball([0, 1.33, -.015], [.212, .20, .138], .10),
        ball([0, 1.465, -.025], [.228, .098, .114], .09),
        ball([.090, 1.412, .066], [.106, .070, .058], .045), // chest
        ball([.156, 1.30, -.035], [.068, .15, .082], .06),
        ball([.038, 1.225, .098], [.038, .042, .026], .034),
        ball([.038, 1.140, .098], [.036, .042, .026], .034),
        limb([.045, 1.590, -.050], [.196, 1.522, -.030], .046, .050, .07),
        limb([.028, 1.540, .066], [.172, 1.546, .046], .010, .012, .030), // collarbones
        limb([0, 1.50, -.030], [0, 1.76, -.004], .092, .080, .05),
        limb([.068, 1.70, -.01], [.016, 1.545, .066], .016, .012, .035)),
    ...on('Arm',
        ball([.284, 1.452, -.005], [.096, .108, .100], .07),
        limb([.288, 1.44, 0], [.418, 1.140, .032], .079, .062, .05),
        ball([.351, 1.300, .046], [.052, .095, .044], .04),
        ball([.357, 1.320, -.040], [.050, .095, .042], .04)),
    ...on('Forearm',
        limb([.420, 1.135, .034], [.436, .950, .087], .064, .044, .035),
        ball([.436, 1.085, .054], [.062, .082, .060], .04)),
];
const wristAt = [.437, .948, .090], larger = 1.16, shift = ([x, y, z]) => [x - .016, y, z];
const grow = p => shift(p).map((v, k) => wristAt[k] + (v - wristAt[k]) * larger);
const bigger = p => p.centre ? { ...p, centre: grow(p.centre), radii: p.radii.map(r => r * larger) } : { ...p, from: grow(p.from), to: grow(p.to), start: p.start * larger, end: p.end * larger };
// Open, easy hands: the fingers a little apart, the thumb away from them.
const hands = [
    ...on('Forearm', limb(...[[.452, .985, .080], [.453, .945, .090]].map(grow), .043, .043, .03)),
    ...on('Hand',
        limb([.453, .950, .090], [.455, .905, .100], .037, .040, .03),
        ball([.458, .872, .112], [.033, .062, .062], .03),
        ...[0, 1, 2, 3].flatMap(i => {
            const z = .066 + i * .0325, long = [.84, 1, 1.03, .94][i], y = .826 - .004 * abs(i - 1.6), wide = (i - 1.5) * .0075;
            return [limb([.462, y + .02, z], [.467, y - .046 * long, z + .003 + wide], .0180, .0160, .009), limb([.467, y - .046 * long, z + .003 + wide], [.455, y - .092 * long, z + .006 + 1.8 * wide], .0158, .0126, .009)];
        }),
        limb([.446, .900, .156], [.432, .866, .200], .024, .020, .020), limb([.432, .866, .200], [.430, .822, .220], .0190, .0150, .012)).map(bigger),
];
const legs = [
    ...on('Thigh', limb([.122, .885, 0], [.168, .560, .012], .114, .076, .05)),
    ...on('Shin',
        ball([.172, .540, .032], [.060, .063, .060], .035),
        limb([.171, .530, .012], [.187, .180, -.004], .070, .046, .035),
        ball([.184, .390, -.036], [.056, .115, .055], .05)),
    ...on('Foot',
        ball([.189, .130, -.006], [.049, .052, .055], .03),
        ball([.189, .057, -.062], [.047, .046, .048], .04),
        limb([.189, .084, -.02], [.193, .052, .110], .054, .040, .05),
        ball([.195, .047, .135], [.069, .035, .062], .03),
        ...[[.151, .040, .212, .027], [.183, .036, .219, .021], [.209, .034, .211, .0195], [.232, .033, .197, .018], [.252, .031, .178, .017]]
            .map(([x, y, z, r]) => limb([.193 + (x - .193) * .85, .044, .155], [.193 + (x - .193) * 1.12, y + .003, z + .006], r * 1.05, r * 1.10, .014))),
];
const skull = [
    ball([0, 2.035, -.030], [.230, .222, .246], .05),
    ball([0, 1.925, .038], [.192, .196, .178], .08),
    ball([0, 1.784, .062], [.146, .100, .136], .09),
    ball([0, 1.712, .132], [.066, .042, .050], .06), // chin
    ball([.126, 1.876, .124], [.064, .046, .066], .06), // cheekbones
    ball([.082, 1.826, .160], [.046, .040, .038], .05), // cheeks, lifted by a smile
    limb([0, 2.018, .198], [.150, 2.022, .148], .021, .022, .05), // brow
    carve(ball([.093, 1.954, .260], [.058, .036, .050], .028)),
    limb([0, 1.985, .204], [0, 1.908, .244], .018, .027, .030), // nose
    ball([0, 1.893, .258], [.032, .027, .031], .025),
    ball([.032, 1.886, .238], [.021, .018, .023], .014),
    carve(ball([.017, 1.867, .258], [.009, .009, .010], .006)),
    ball([0, 1.806, .186], [.052, .034, .034], .035), // the mouth lies on this
    ball([.240, 1.922, -.012], [.024, .058, .042], .018), // ears
    carve(ball([.270, 1.927, .006], [.015, .030, .020], .016)),
];

// ---- paint --------------------------------------------------------------
const blotch = (x, y, z) => .5 + .25 * sin(x * 19 + y * 7) + .25 * sin(y * 23 - z * 17 + 1);
const body = (x, y, z, n) => {
    const side = abs(x);
    let c = mix(SKIN, PALE, .22 * blotch(x, y, z));
    // A warm sheen on what the sun reaches, depth in the folds, lighter palms and soles.
    c = mix(c, WARM, .45 * smoothstep(n.y, .2, .9) + .30 * exp(-(((y - .55) / .05) ** 2)) * max(0, n.z));
    c = mix(c, DEEP, max(0, -n.y) * .34 + .34 * exp(-((side / .012) ** 2)) * (y > 1.0 && y < 1.46 && n.z > .3)
        + .22 * exp(-(((y - 1.335) / .016) ** 2)) * (n.z > .4) * (side < .15) * (side > .03) + .7 * exp(-((x / .015) ** 2 + ((y - 1.09) / .015) ** 2)) * (n.z > 0)
        + .8 * exp(-(((side - .112) / .015) ** 2 + ((y - 1.385) / .013) ** 2)) * (n.z > .3) + .3 * exp(-(((y - 1.13) / .03) ** 2)) * (side > .3) * max(0, -n.z));
    if (y < .93 && y > .60 && side > .33) c = mix(mix(c, DEEP, .16 * (y < .86)), PALM, .85 * smoothstep(-n.x * Math.sign(x), .15, .7));
    return y < .10 ? mix(c, PALM, .55 * (1 - y / .10)) : c;
};
const face = (x, y, z, n) => {
    const side = abs(x);
    let c = mix(SKIN, PALE, .24 * blotch(x, y, z) + .30 * smoothstep(n.y, .2, .9) * (z > .1));
    const nose = exp(-((x / .040) ** 2 + ((y - 1.900) / .040) ** 2)) * (z > .22), cheek = exp(-(((side - .138) / .055) ** 2 + ((y - 1.872) / .042) ** 2)) * (z > .08);
    c = mix(c, 0xb06a42, .42 * nose + .50 * cheek + .25 * (side > .238));
    c = mix(c, DEEP, .42 * exp(-(((side - .093) / .062) ** 2 + ((y - 1.955) / .036) ** 2)) * (z > .1) + max(0, -n.y) * .34);
    // The fold from the nose to the corner of the mouth, and the hair that thins out at its edge.
    c = mix(c, DEEP, .26 * exp(-(((side - .060 - .5 * (1.880 - y)) / .012) ** 2)) * (y < 1.875 && y > 1.815 && z > .12));
    c = mix(c, 0x1d100b, .75 * smoothstep(y + .35 * max(0, -z), 2.075, 2.130));
    if (hypot(side - .017, y - 1.867) < .012 && z > .24) c = mix(c, 0x2a140c, .8);
    return c;
};

// ---- pieces -------------------------------------------------------------
const cell = (size, rough) => size * ({ low: 1.22, medium: 1.10, high: 1.10, ultra: 1 }[quality.name] ?? 1) * (rough && few ? .82 : 1);
// Every piece carries how it shines: [gloss, metal].
const shining = (piece, gloss = 0, metal = 0) => { piece.finish = Array.from({ length: piece.position.length / 3 }, () => [gloss, metal]).flat(); return piece; };
function flesh(parts, colour, size, rough) {
    const s = new Sculpt(3, rough);
    skin(s, parts, colour, 'skin', cell(size, rough));
    for (let i = 3; i < s.grain.length; i += 4) s.grain[i] = 0;
    return Object.assign(s, bind(s, parts, 0, index));
}
// What `draw` models hangs on one bone, or on two: `share` is that of the second.
function hung(rough, gloss, first, draw, second = first, share = () => 0) {
    const s = new Sculpt(11, rough);
    draw(s);
    s.skinIndex = []; s.skinWeight = [];
    for (let i = 0; i < s.position.length; i += 3) {
        const [x, y, z] = s.position.slice(i, i + 3), w = share(x, y, z), of = bone => index(typeof bone === 'function' ? bone(x) : bone);
        s.skinIndex.push(of(first), of(second), 0, 0);
        s.skinWeight.push(1 - w, w, 0, 0);
    }
    return shining(s, gloss);
}
const sided = name => x => name + (x < 0 ? 'L' : 'R');
// The surface seen from the front.
const front = distance => (x, y) => { let z = .40; for (let i = 0; i < 60; i++) { const d = distance(x, y, z); if (d < 4e-4) break; z -= d * .8; } return z; };

function eyes(rough) {
    const r = .057, look = new T.Vector3(0, -.02, 1).normalize(), side = new T.Vector3(0, 1, 0).cross(look).normalize(), up = new T.Vector3().crossVectors(look, side);
    const balls = s => { for (const e of [-1, 1]) {
        const eye = [e * EYE[0], EYE[1], EYE[2]];
        s.ball(eye, r, (x, y) => mix(0xf6eee0, 0xb99a84, max(0, .9 * y)), 'skin', { nu: 14, nv: 9 });
        const inward = look.clone().applyAxisAngle(up, -e * .045);
        const disc = (angle, lift, colour, rings = 4) => s.sheet((u, v) => {
            const a = u % 1 * TAU, b = v * angle, p = inward.clone().multiplyScalar(cos(b)).addScaledVector(side, sin(b) * cos(a)).addScaledVector(up, sin(b) * sin(a)).multiplyScalar(r + lift);
            return [eye[0] + p.x, eye[1] + p.y, eye[2] + p.z];
        }, 16, rings, colour, 'skin', { flip: true });
        disc(.57, .0010, (x, y, z, u, v) => v > .86 ? 0x160a06 : mix(0x6b3a1a, 0x2a140a, .15 + .6 * v + .2 * sin(u * 75) - .3 * smoothstep(1.955 - y, 0, .03)), 5);
        disc(.28, .0018, 0x070302, 2);
        const glint = look.clone().multiplyScalar(cos(.34)).addScaledVector(up, .28).addScaledVector(side, -.20).normalize().multiplyScalar(r + .002);
        s.ball([eye[0] + glint.x, eye[1] + glint.y, eye[2] + glint.z], [.0095, .0095, .005], 0xffffff, 'skin', { nu: 8, nv: 6 });
    } };
    // Around the ball from ear to nose (a) and over it (b), so that a closing lid slides on it.
    const on = (a, b, lift, e) => [e * EYE[0] + (r + lift) * sin(a), EYE[1] + (r + lift) * cos(a) * sin(b), EYE[2] + (r + lift) * cos(a) * cos(b)];
    const lid = (s, e, from, open, over, colour) => s.sheet((u, v) => {
        const a = -1.42 + 2.84 * u, edge = open(a, e), b = from + (edge - from) * v;
        return on(a, b, .0065 + .003 * sin(v * PI), e);
    }, 14, 6, colour, 'skin', { flip: over });
    const line = (s, e, open, lift, size, colour, wide = 1.25) => s.tube(Array.from({ length: 9 }, (_, i) => { const a = wide * (i / 4 - 1); return on(a, open(a, e), lift, e); }), size, colour, 'skin', { sides: 4, steps: 12 });
    const upper = (a, e) => .55 - .30 * abs(a / 1.42) ** 2.4 + .10 * a * e, lower = a => -.52 + .20 * abs(a / 1.42) ** 2.4;
    return [
        hung(rough, 1, sided('Eye'), balls),
        // The upper lids reach far back, so that they can close.
        hung(rough, .2, 'Lids', s => { for (const e of [-1, 1]) {
            lid(s, e, 2.5, upper, true, (x, y, z, u, v) => mix(0x7d4a2a, 0x5e3520, .1 + .7 * v));
            line(s, e, upper, .0085, t => .0066 * (1 - .6 * abs(2 * t - 1)), 0x120805);
        } }),
        hung(rough, .2, 'Head', s => { for (const e of [-1, 1]) { lid(s, e, -1.5, lower, false, 0x85502e); line(s, e, lower, .0065, .0020, 0x5a301d, 1.02); } }),
    ];
}
function mouthAndBrows(rough) {
    const at = front(field(skull)), middle = t => 1.8045 + .0125 * abs(t) ** 2.2, half = .066;
    const open = (t, p) => max(0, 1 - t * t) ** p;
    // The corners of the mouth lift on their own bone.
    const smile = x => smoothstep(abs(x), .018, half);
    const lips = hung(rough, .55, 'Head', s => {
        const lip = (way, high, out, colour) => s.sheet((u, v) => {
            const t = 2 * u - 1, x = half * t, y = middle(t) + way * v * high(t);
            return [x, y, at(x, y) + .001 + out * sin(PI * min(1, .12 + v * .88)) * open(t, .5)];
        }, 14, 5, colour, 'skin', { flip: way < 0 });
        lip(1, t => .0165 * open(t, .75) * (1 - .24 * exp(-((t / .16) ** 2))), .0085, (x, y, z, u, v) => mix(0x7c3f30, 0x8a5038, v));
        lip(-1, t => .0215 * open(t, .60), .0120, (x, y, z, u, v) => mix(0x8c4a3c, 0xa8624c, sin(PI * v)));
        s.tube(Array.from({ length: 9 }, (_, i) => { const t = 1.04 * (i / 4 - 1), x = half * t; return [x, middle(t), at(x, middle(t)) + .0045]; }), t => .0036 * (1 - .5 * abs(2 * t - 1)), 0x33160f, 'skin', { sides: 4, steps: 12 });
    }, 'Smile', smile);
    const brows = hung(rough, 0, 'Brows', s => { for (const e of [-1, 1]) {
        const p = (x, y) => [e * x, y, at(e * x, y) + .002];
        s.tube([p(.040, 2.034), p(.072, 2.043), p(.108, 2.043), p(.148, 2.024)], t => .0118 * (1 - .80 * abs(1.75 * t - .75) ** 2), (t, u) => mix(0x140b08, 0x2e1a12, .3 + .4 * sin(u * 25)), 'fur', { sides: 7, steps: 11, flat: .6 });
    } });
    return [lips, brows];
}

// Short curls: a close cap with a hairline, and curls that stand out of it.
function hair(rough) {
    const inside = field(skull), cap = [0, 2.060, -.046], size = [.246, .212, .254], a = new T.Vector3();
    const place = ([x, y, z], k = 1) => [cap[0] + x * size[0] * k, cap[1] + y * size[1] * k, cap[2] + z * size[2] * k];
    const shade = (y, k) => mix(mix(0x0e0806, 0x2b1912, k), 0x4a2c1c, .5 * k * smoothstep(y, 2.15, 2.30));
    const s = hung(rough, 0, 'Head', m => {
        m.ball(cap, size, (x, y, z) => shade(cap[1] + y * size[1], .35 + .3 * sin(x * 23 + z * 9) * sin(y * 19)), 'fur', { nu: 28, nv: 16, bump: (x, y, z) => 1 + .018 * sin(x * 21 + 3 * y) * sin(y * 19) * sin(z * 20 + x * 4) });
        // Cropped at the nape.
        m.ball([0, 1.985, -.088], [.219, .150, .200], (x, y, z) => shade(2.0, .3 + .3 * sin(x * 23 + z * 9) * sin(y * 19)), 'fur', { nu: 20, nv: 10 });
        const n = rough ? 60 : few ? 100 : 160;
        for (let i = 0; i < n; i++) {
            const y = 1 - 1.62 * (i + .5) / n, q = sqrt(1 - y * y), b = i * 2.39996 + .5 * sin(i * 3.1), d = [q * sin(b), y, q * cos(b)], p = place(d, .985 + .03 * abs(sin(i * 4.7)));
            // Not on the face or over the ears.
            if (p[2] > .06 && p[1] < 2.105 + .05 * (abs(p[0]) > .12) || p[1] < 1.985 && p[2] > -.075 || inside(...p) < .004) continue;
            const r = (.022 + .013 * abs(sin(i * 7.3))) * (rough ? 1.5 : 1) * (p[1] < 2.0 ? .8 : 1);
            a.set(...d);
            m.at(p, [a.y * .4, b, sin(i) * .9], 1, c => c.ball([0, 0, .004], [r, r * .86, r * .74], (u, v, w) => shade(p[1], .25 + .45 * (v * .5 + .5) + .25 * sin(i * 5.1)), 'fur', { nu: 6, nv: 4 }));
        }
    });
    for (let i = 0; i < s.grain.length; i += 4) {
        const [x, y, z] = s.position.slice(.75 * i, .75 * i + 3);
        s.grain[i] = .26 * Math.atan2(x, z + .04); s.grain[i + 1] = y + .45 * hypot(x, z); s.grain[i + 2] = 0; s.grain[i + 3] = CURLS;
    }
    return pick(s, (x, y, z) => inside(x, y, z) > -.012);
}

// The wrap: bark cloth once around the hips and over itself in front, held by a woven sash.
const TOP = 1.035, HEM = .465, START = .42, TURNS = TAU + .95;
function wrap(rough) {
    const wide = v => lerp(.222, .262, smoothstep(v, 0, .36)) + .012 * v, deep = v => lerp(.166, .180, smoothstep(v, 0, .30)) - .006 * v;
    const point = (u, v, off = 0) => {
        const a = START + TURNS * u, over = smoothstep(u, .80, .86), loose = .35 + .65 * v;
        const fold = loose * (.0085 * sin(a * 9 + 1.3 * v) + .0065 * sin(a * 14 - v * 2 + 1)) + .012 * v * v * sin(a * 5 + .6), r = 1 + off;
        const y = TOP - (TOP - HEM - .060 * exp(-(((u - 1) / .09) ** 2)) + .020 * cos(a) - .018 * exp(-((u / .1) ** 2))) * v;
        return [(wide(v) + fold + .016 * over + off) * sin(a), y, -.008 + (deep(v) + fold * .9 + .016 * over + off) * cos(a) + .010 * v * max(0, cos(a))];
    };
    // The cloth follows the hips above and the thighs below.
    const legs = (x, y) => .94 * smoothstep(TOP - y, .06, .40) * smoothstep(abs(x), -.03, .09);
    const cloth = hung(rough, 0, 'Hips', s => {
        s.sheet((u, v) => point(u, v), few ? 46 : 64, few ? 9 : 13, (x, y, z, u, v) => tone(0xd9b076, .86 + .16 * sin((START + TURNS * u) * 9 + 1.3 * v + .6) * (.3 + .7 * v) + .06 * v), 'cloth', { grain: (u, v) => [u * TURNS * .262, v, 0] });
        // A rolled hem.
        s.tube(Array.from({ length: few ? 22 : 34 }, (_, i, n = few ? 21 : 33) => point(i / n, 1)), .0065, 0x4a2a18, 'cloth', { sides: 4, steps: few ? 30 : 60 });
        s.tube(Array.from({ length: 7 }, (_, i) => point(1, i / 6)), .0065, 0x4a2a18, 'cloth', { sides: 4, steps: 10 });
    }, sided('Thigh'), legs);
    // Painted in the shader: x runs around him, y up from the hem.
    const [first] = cloth.grain;
    for (let i = 0, n = 0; i < cloth.grain.length; i += 4, n += 3) if (cloth.color[n] > .10) {
        cloth.grain[i] += START * .262 - first; cloth.grain[i + 1] = cloth.position[n + 1] - HEM; cloth.grain[i + 2] = 0; cloth.grain[i + 3] = TAPA;
    }
    const sash = hung(rough, 0, 'Hips', s => {
        const ring = (y, off, a) => [(.222 + off) * sin(a), y + .012 * cos(a), -.008 + (.166 + off) * cos(a)];
        s.sheet((u, v) => { const t = 2 * v - 1; return ring(TOP - .004 + .040 * t + .004 * sin(u * 31), .014 + .014 * sqrt(max(0, 1 - t * t)), u % 1 * TAU); }, few ? 28 : 40, 5,
            (x, y, z, u, v) => { const b = v * 5 % 2 < 1; return mix(b ? 0xb8431f : 0xe39a2c, 0x7d2a14, .22 + .22 * sin(u * 230)); }, 'straw', { grain: (u, v) => [u * 1.25, v * .08, 0] });
        // The knot on his left, two ends hanging from it.
        s.at(ring(TOP - .004, .030, .82), [0, .82, 0], 1, k => {
            k.ball([0, 0, .008], [.034, .036, .024], (x, y) => mix(0xb8431f, 0xe39a2c, .5 + .5 * sin(y * 7 + x * 3)), 'straw', { nu: 11, nv: 7 });
            for (const [e, long] of [[-1, .27], [1, .21]]) k.sheet((u, v) => { const w = .017 + .013 * v, q = (u - .5) * 2 * w; return [e * (.010 + .040 * v) + q, -.010 - long * v, .016 + .020 * sin(v * 3.4) + .006 * sin(u * 4 + v * 5)]; }, 4, 7,
                (x, y, z, u, v) => v > .82 ? mix(0xe39a2c, 0x7d2a14, .5 + .5 * sin(u * 30)) : mix(0xb8431f, 0xe39a2c, abs(2 * u - 1) > .55 ? 1 : .1), 'straw', { flip: true, grain: (u, v) => [v * long, u * .06, 0] });
        });
    });
    return [cloth, sash];
}
// Shells on a cord, a plaited band on his left arm and cords around the wrists.
function jewels(rough) {
    const at = field(trunk), before = front(at), n = rough ? 11 : 19, path = [];
    // Around the neck behind, low on the chest in front.
    for (let i = 0; i < n; i++) {
        const a = PI * (1.9 * i / (n - 1) - .95), x = .122 * sin(a) * (1 + .10 * cos(a)), y = 1.606 - .150 * max(0, cos(a)) ** .9;
        let z = cos(a) < 0 ? -.5 : before(x, y);
        if (cos(a) < 0) for (let k = 0; k < 60 && at(x, y, z) > 4e-4; k++) z += at(x, y, z) * .7;
        path.push([x, y, z + (cos(a) < 0 ? -.007 : .007)]);
    }
    const chain = hung(rough, .5, 'Chest', s => {
        s.tube(path, .0050, 0x5a3a22, 'straw', { sides: 4, steps: 2 * n });
        path.forEach((p, i) => {
            if (abs(i - (n - 1) / 2) > n * .37) return;
            const middle = i === (n - 1) / 2, a = Math.atan2(p[0], p[2]);
            s.at(p, [0, a, 0], 1, q => middle ? q.at([0, -.030, .008], [PI / 2 - .2, 0, 0], 1, d => {
                d.lathe([[0, -.006], [.030, -.004], [.034, 0], [.026, .006], [0, .009]], (x, y, z) => mix(0xfff3e2, 0xf0b9a4, .5 + .5 * sin(hypot(x, z) * 190)), 'shell', { sides: 14 });
            }) : q.ball([0, -.010, .006], [.0135, .0195, .0110], (x, y) => mix(0xfff6e4, 0xd9b48c, abs(x) < .18 ? .8 : .1 + .2 * y), 'shell', { nu: 7, nv: 5 }));
        });
    });
    const along = (from, to, t) => from.map((v, k) => v + (to[k] - v) * t), [shoulder, elbow] = ['ArmR', 'ForearmR'].map(name => joints[index(name)][2]);
    const band = hung(rough, 0, 'ArmR', s => s.at(along(shoulder, elbow, .46), aim(shoulder, elbow).turn, 1, b =>
        b.lathe([[.066, -.034], [.0815, -.032], [.085, -.018], [.084, 0], [.085, .018], [.0815, .032], [.066, .034]], (x, y, z) => { const a = Math.atan2(x, z); return abs(y) > .027 ? 0x5a3320 : abs(y) < .016 && sin(a * 9 + 60 * y) > .1 ? 0xa03a1c : 0xe0ad58; }, 'straw', { sides: 22, along: 'x' })));
    const cords = hung(rough, 0, sided('Forearm'), s => { for (const e of [-1, 1]) for (const [t, r, colour] of [[.86, .0545, 0xe0ad58], [.96, .0530, 0x8a3a1e], [1.05, .0525, 0xe0ad58]])
        s.at([e * (.424 + .0135 * t), 1.133 - .185 * t, .038 + .052 * t], [-.27, 0, e * .07], 1, c => c.lathe([[r - .010, -.0085], [r + .003, -.0055], [r + .003, .0055], [r - .010, .0085]], (x, y, z) => tone(colour, .86 + .2 * sin(Math.atan2(x, z) * 17)), 'straw', { sides: 14, along: 'x' })); });
    return [chain, band, cords];
}

// `rough` 2 is the figure from afar, which also throws the shadow (sculpt.js).
function* figure(rough = 0) {
    const upper = flesh(trunk, body, .034, rough);
    yield;
    const lower = flesh(legs, body, .032, rough);
    yield;
    const palms = flesh(hands, body, .0205, rough), s = new Sculpt(4, rough);
    yield;
    for (let i = 0; i < lower.position.length; i += 3) lower.position[i + 1] = max(.012, lower.position[i + 1]);
    // The neck bends with the head.
    const chest = index('Chest'), head = index('Head');
    for (let i = 0; i < upper.position.length / 3; i++) {
        const [x, y] = upper.position.slice(3 * i, 3 * i + 2), w = smoothstep(y, 1.57, 1.74);
        if (w <= 0 || abs(x) > .14) continue;
        upper.skinIndex.splice(4 * i, 4, chest, head, 0, 0);
        upper.skinWeight.splice(4 * i, 4, 1 - w, w, 0, 0);
    }
    skin(s, skull, face, 'skin', min(.0245, cell(.0232, rough)));
    yield;
    for (let i = 3; i < s.grain.length; i += 4) s.grain[i] = 0;
    const n = s.position.length / 3;
    s.skinIndex = Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : head);
    s.skinWeight = Array.from({ length: 4 * n }, (_, i) => i % 4 ? 0 : 1);
    // What the wrap hides is left out.
    const pieces = [shining(pick(upper, (x, y) => y > .97 || abs(x) > .30), .20), shining(pick(lower, (x, y) => y < .57), .20), shining(palms, .20), shining(s, .24)];
    yield;
    pieces.push(...eyes(rough), ...mouthAndBrows(rough), shining(hair(rough)));
    yield;
    pieces.push(...wrap(rough), ...jewels(rough));
    yield;
    const geometry = join(pieces);
    geometry.setAttribute('finish', new T.Float32BufferAttribute(pieces.flatMap(p => p.finish), 2));
    return geometry;
}
let shape, work;
function* both() {
    const full = yield* figure(), far = yield* figure(2);
    yield;
    shape = withShade(full, far);
    shape.userData.sculpted = true;
}
// He is modelled a piece at a time, one in a frame: all at once would be felt.
export function fridayReady() {
    if (!shape) (work ??= both()).next();
    return !!shape;
}
export function fridayShape() {
    while (!fridayReady());
    return shape;
}

// A new skeleton around the shared shape.
export function fridayBody(material) {
    const mesh = new T.SkinnedMesh(fridayShape(), material), root = new T.Group(), bone = {};
    for (const [name, parent, [x, y, z]] of joints) {
        const b = bone[name] = new T.Bone(), from = joints.find(j => j[0] === parent)?.[2] ?? [0, 0, 0];
        b.name = name;
        b.position.set(x - from[0], y - from[1], z - from[2]);
        b.userData.rest = b.position.clone();
        (bone[parent] ?? root).add(b);
    }
    root.add(mesh);
    root.updateMatrixWorld(true);
    mesh.bind(new T.Skeleton(joints.map(([name]) => bone[name])));
    mesh.boundingSphere = new T.Sphere(new T.Vector3(0, 1.2, 0), 1.6);
    mesh.castShadow = mesh.receiveShadow = true;
    return { root, mesh, bone };
}
