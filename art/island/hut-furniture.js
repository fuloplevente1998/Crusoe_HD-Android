import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { bed as bedOf } from './camp-homes.js';
import { chest as chestOf } from './camp-work.js';
import { board, both, BRASS, cord, cushion, DARK, IRON, lash, LINEN, log, OAK, PALE, RED, ROPE, row, TEAL, WOOD } from './carpentry.js';
import { crafted } from './craft.js';
import { mask } from './hut-decor.js';
import { CELL, hut, turned } from './hut-plan.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';
import { hanging, sleepingBag, wickerChest } from './tent-gear.js';

// What stands, hangs and lies in the hut and in the tent. Every piece is drawn with its back toward -z and
// the middle of its cell at the origin; the numbers are those of HutRoom.java.
export const BED = 0, TABLE = 1, SHELF = 2, LAMP = 3, TROPHIES = 4, RUG = 5, STOOL = 6, BOX = 7;
// The same numbers mean other things in the tent.
export const BAG = 8, WICKER = 9, HIGH = 10, LOW = 11;
export const pieceOf = (plan, thing, col) => !plan.tent ? thing : thing === BED ? BAG : thing === SHELF ? WICKER : col === 1 ? HIGH : LOW;
const TAU = Math.PI * 2, { sin, cos, PI, abs, min, max } = Math, BACK = -CELL / 2;
// Where the flame of the hanging lantern is, over the floor: lower below the slopes of the tent.
export const FLAME = 2.52, flameOf = (plan, col) => plan.tent && col !== 1 ? 2.26 : FLAME;

const bed = s => s.at([0, 0, CELL / 2], null, [1.05, 1, 1.22], bedOf(1.11));
const box = s => s.at([0, 0, -.19], null, 1, chestOf({ w: 1.04, d: .66, h: .50, colour: 0x9a5c36, metal: BRASS, kind: 'brass', arch: .24 }));

function table(s) {
    row(4, i => board(s, [0, .86, -.33 + i * .22], [1.16, .055, .210], [OAK, 0xb97a42, 0xd29a5c, 0xc08448][i], [0, .006 * (i - 1.5), 0]));
    both(e => {
        both(d => { log(s, [e * .50, 0, d * .34], [e * .44, .84, d * .28], .044, WOOD, { sides: 8, steps: 2 }); lash(s, [e * .447, .75, d * .287], [0, 1, 0], .046, 3, .014); });
        log(s, [e * .455, .78, -.36], [e * .455, .78, .36], .030, DARK, { sides: 6, steps: 1 });
        log(s, [e * .485, .24, -.30], [e * .485, .24, .30], .026, DARK, { sides: 6, steps: 1 });
    });
    log(s, [-.48, .27, 0], [.48, .27, 0], .026, DARK, { sides: 6, steps: 1 });
    // A chart held down by a shell, a cup, a candle end and a bowl of fruit.
    s.at([-.16, .891, .05], [0, .22, 0], 1, m => {
        m.sheet((u, v) => { const x = (u - .5) * .56, z = (.5 - v) * .40; return [x, .002 + .055 * max(0, abs(x) - .20) ** 2 * 60 * .5, z]; }, 12, 8, (x, y, z) => { const land = sin(x * 11 + 1) + cos(z * 15 + x * 6); return abs(x) > .262 || abs(z) > .186 ? 0xb58a4c : land > .75 ? 0x9caf62 : land > .60 ? 0x7a5a34 : 0xf0dcaa; }, 'leather');
        cord(m, smooth([[-.16, .008, .10], [-.05, .008, .02], [.02, .008, .07], [.12, .008, -.06]], 9), .0045, RED);
        m.tube(smooth([[.17, .02, .12], [.20, .028, .07], [.17, .03, .02]], 5), t => .034 * (1 - t) + .004, 0xf3cdb2, 'shell', { sides: 8, steps: 6 });
    });
    s.at([.40, .888, .20], null, 1, c => c.lathe([[0, 0], [.044, .002], [.052, .10], [.045, .10], [.040, .02], [0, .016]], 0x9a6238, 'wood', { sides: 12 }));
    s.at([.36, .888, -.18], null, 1, c => {
        c.lathe([[0, 0], [.07, .004], [.142, .070], [.134, .070], [.06, .018], [0, .014]], 0x7d4c2c, 'wood', { sides: 16 });
        for (const [x, y, z, r, k] of [[-.05, .07, .02, .050, 0xf0a63a], [.05, .07, -.03, .048, 0xd9572f], [.02, .065, .06, .046, 0xf3c14a], [0, .115, 0, .046, 0xe8862e]]) c.ball([x, y, z], [r, r * .94, r], k, 'skin', { nu: 10, nv: 7 });
    });
    s.at([-.46, .888, -.24], null, 1, c => { c.lathe([[0, 0], [.070, .002], [.076, .018], [.030, .020]], BRASS, 'brass', { sides: 12 }); c.lathe([[.026, .018], [.024, .11], [.010, .118], [0, .114]], 0xf4e8c6, 'cloth', { sides: 9 }); c.tube([[0, .11, 0], [.004, .135, 0]], .004, 0x2a1a12, 'cloth', { sides: 4, steps: 1 }); });
}
export function stool(s) {
    s.lathe([[.205, 0], [.215, .02], [.205, .25], [.215, .46], [.20, .485]], (x, y, z) => mix(0x8a5a36, 0x6a4228, .5 + .5 * sin(Math.atan2(x, z) * 9 + y * 5)), 'wood', { sides: 16, bump: a => 1 + .04 * sin(a * 3) });
    s.lathe([[.20, .485], [.14, .490], [.07, .490], [0, .490]], (x, y, z, u, v) => Math.round(v * 3) % 2 ? tone(PALE, .82) : PALE, 'skin', { sides: 16 });
}

const BOARDS = [.12, .62, 1.12, 1.62], LETTERS = [1.12, 1.62];
function shelf(s) {
    const z = BACK + .30;
    both(e => {
        both(d => { log(s, [e * .55, 0, z + d * .17], [e * .54, 2.08, z + d * .16], .034, WOOD, { sides: 7, steps: 2 }); });
        for (const y of BOARDS) lash(s, [e * .545, y + .01, z + .168], [0, 1, 0], .036, 3, .012);
    });
    for (const y of BOARDS) both(d => board(s, [0, y, z + d * .098], [1.16, .038, .188], y > 1 ? OAK : 0xb97a42, [0, 0, 0]));
    board(s, [0, 2.05, z], [1.18, .034, .42], OAK, [0, 0, 0]);
    // Earthenware, sacks, books from the wreck, rope and a coconut.
    s.at([-.32, .14, z], null, 1, j => { j.lathe([[0, 0], [.08, .002], [.135, .10], [.140, .17], [.085, .28], [.070, .31], [.088, .34], [.070, .335], [0, .29]], (x, y) => abs(y - .17) < .024 ? 0x3f7f78 : mix(0xb5633a, 0xd68a58, y * 3), 'shell', { sides: 16 }); });
    cushion(s, [.05, .265, z], [.30, .26, .27], (x, y, w) => mix(0xd9c090, 0xb79a66, .5 + .3 * sin(x * 60)), 'cloth', { power: 3, nu: 16, nv: 9 });
    s.at([.05, .39, z], null, 1, c => { c.lathe([[.030, 0], [.060, .05], [0, .04]], 0xd9c090, 'cloth', { sides: 10 }); c.coil(.034, .009, 2, ROPE); });
    s.at([.38, .150, z], null, 1, c => c.coil(.115, .024, 4, ROPE));
    row(5, i => { const h = [.27, .24, .29, .25, .28][i]; s.at([-.42 + i * .072, .64, z - .02], [0, 0, i === 4 ? -.14 : 0], 1, b => { b.box([0, h / 2, 0], [.060, h, .21], [0x8a3528, 0x2d6a66, 0xb98a3e, 0x5a3a5c, 0x7a4a2a][i], 'leather', { worn: .14 }); b.box([0, h / 2, .002], [.044, h - .02, .214], LINEN, 'cloth'); for (const y of [.05, h - .05]) b.box([0, y, .104], [.064, .012, .006], BRASS, 'brass'); }); });
    s.ball([.14, .715, z + .02], [.080, .078, .080], (x, y, w) => mix(0x6a4326, 0x8d6238, .5 + .5 * sin(x * 23 + y * 31)), 'straw', { nu: 14, nv: 9 });
    s.at([.38, .64, z], null, 1, j => { j.lathe([[0, 0], [.075, .002], [.095, .07], [.090, .15], [.060, .19], [.066, .215], [.052, .21], [0, .18]], mix(0xe8d6b0, 0xc9a56c, .3), 'shell', { sides: 14 }); j.lathe([[.070, .20], [.030, .235], [0, .236]], 0xb98a5a, 'straw', { sides: 10 }); });
}
// One of the letters from the sea in its bottle: five on each of the two upper boards.
function letter(s, i) {
    s.at([-.42 + (i % 5) * .21, LETTERS[i < 5 ? 0 : 1] + .020, BACK + .31 + .03 * sin(i * 4)], [0, i * 1.3, 0], 1, b => {
        const glass = [0x3f9068, 0x4f8fa0, 0x7aa04c, 0x3f7f78, 0x8a9a52][i % 5];
        b.lathe([[0, 0], [.060, .002], [.066, .02], [.064, .17], [.048, .215], [.024, .245], [.021, .305], [.028, .312], [.027, .328], [0, .328]], (x, y, z) => abs(x) < .036 && y > .02 && y < .19 && z > 0 ? (abs(y - .10) < .014 ? RED : 0xf4e6b8) : mix(glass, tone(glass, 1.6), max(0, sin(Math.atan2(x, z) * 2 + 1))), 'glass', { sides: 14 });
        b.lathe([[.020, .325], [.022, .352], [0, .355]], 0xb98a5a, 'straw', { sides: 8 });
    });
}
function lamp(s) {
    hanging(s, FLAME, 3.30);
    s.tube(smooth([[0, FLAME + .36, 0], [.035, FLAME + .33, 0], [.01, FLAME + .30, 0], [-.03, FLAME + .33, 0]], 7), .010, IRON, 'iron', { sides: 5, steps: 7 });
}
function trophies(s) {
    const z = BACK + .13;
    s.at([0, 1.62, z], null, 1, b => {
        // Driftwood boards, hung up with a cord.
        row(3, i => board(b, [.01 * sin(i * 3), -.29 + i * .29, 0], [1.16 - .05 * (i % 2), .275, .05], [0x8a6a4c, 0x9b7a58, 0x7f6044][i], [0, 0, .012 * (i - 1)]));
        both(e => b.box([e * .40, 0, -.03], [.07, .84, .03], DARK, 'wood'));
        cord(b, smooth([[-.34, .42, .02], [0, .60, .0], [.34, .42, .02]], 9), .014);
        b.at([-.29, .02, .045], null, 1.26, mask);
        // A jawbone below the medals to come, and the first nail for each of them.
        both(e => b.tube(smooth([[.25, -.37, .05], [.25 + e * .13, -.35, .07], [.25 + e * .22, -.26, .06]], 7), t => .016 * (1 - .6 * t), 0xf0e4c8, 'shell', { sides: 6, steps: 7 }));
        row(7, i => { const t = -.9 + i * .3; b.at([.25 + .20 * t, -.345 + .07 * t * t, .075], null, 1, q => q.plate([[-.017, 0], [.017, 0], [0, .055]], .010, 0xfaf4e4, 'shell')); });
    });
}
// Twenty medals: four in a row, on ribbons.
function medal(s, i) {
    s.at([.06 + (i % 4) * .125, 1.62 + .335 - Math.floor(i / 4) * .118, BACK + .165], [0, 0, .08 * sin(i * 5)], 1, m => {
        m.box([0, .020, 0], [.034, .052, .008], [RED, TEAL, 0xe0a437, 0x4a4f8a][(i + Math.floor(i / 4)) % 4], 'cloth');
        m.at([0, -.030, .004], [PI / 2, 0, 0], 1, c => c.lathe([[0, -.006], [.036, -.006], [.040, 0], [.036, .007], [.022, .005], [.014, .010], [0, .010]], i % 3 === 2 ? 0xd8dde0 : i % 3 ? 0xc98448 : BRASS, 'brass', { sides: 12 }));
    });
}
function rug(s) {
    // Woven on the loom: over two by two cells, from the cell at its north-west corner.
    s.at([0, .010, 0], null, 1, r => {
        const wide = 1.10, long = 1.13, N = 24, M = 30;
        r.sheet((u, v) => { const x = (2 * u - 1) * wide, z = (1 - 2 * v) * long; return [x + .012 * sin(z * 6), .012 + .006 * sin(x * 5 + 1) * sin(z * 4), z + .012 * sin(x * 5)]; }, N, M, (x, y, z) => {
            const a = abs(x) / wide, b = abs(z) / long;
            if (max(a, b) > .93) return RED;
            if (max(a, b) > .84) return LINEN;
            const d = a * 1.05 + b, ring = d * 5.2;
            return b > .70 ? [TEAL, 0xe0a437][Math.floor(abs(x) * 7) % 2] : d < .18 ? RED : [LINEN, TEAL, 0xe0a437, RED, 0x8a4f2c, LINEN][Math.floor(ring) % 6];
        }, 'cloth');
        both(e => row(34, i => { const x = -wide + 2 * wide * (i + .5) / 34; r.tube([[x, .012, e * long], [x + .02 * sin(i * 5), .008, e * (long + .10)]], .009, 0xe8d3a0, 'straw', { sides: 3, steps: 1, cap: false }); }));
    });
}

const draw = [bed, table, shelf, lamp, trophies, rug, stool, box, sleepingBag, wickerChest, s => hanging(s, FLAME, 3.88), s => hanging(s, 2.26, 2.74)], shapes = new Map();
const parts = { letter, medal };
function shape(key, seed, make, rough = 0) {
    if (!shapes.has(key)) { const s = new Sculpt(seed, rough); make(s); shapes.set(key, crafted(s.geometry(), 'hut ' + key)); }
    return shapes.get(key);
}
// A piece in the middle of its cell. The shelf and the board come with what belongs to them.
export function pieceShape(thing, { letters = 0, medals = 0 } = {}) {
    const own = shape(thing, 60 + thing, draw[thing]), more = thing === SHELF ? min(10, letters) : thing === TROPHIES ? min(20, medals) : 0;
    if (!more) return own;
    const name = thing === SHELF ? 'letter' : 'medal', key = `${name}s ${more}`;
    if (!shapes.has(key)) shapes.set(key, mergeGeometries([own, ...Array.from({ length: more }, (_, i) => shape(`${name} ${i}`, 80 + i, s => parts[name](s, i)))]));
    return shapes.get(key);
}
// Where it stands in the room, as a matrix.
const at = new T.Vector3(), turn = new T.Quaternion(), one = new T.Vector3(1, 1, 1), Y = new T.Vector3(0, 1, 0);
export function placed(out, thing, col, row, way, plan = hut) {
    const [x, z] = plan.middle(col, row), more = thing === RUG ? CELL / 2 : 0;
    return out.compose(at.set(x + more, 0, z + more), turn.setFromAxisAngle(Y, thing === LAMP || thing >= HIGH ? 0 : turned(way)), one);
}
// How much of the floor it darkens: the half sizes of its foot and how far it lies toward the front.
const feet = { [BED]: [.52, 1.08, CELL / 2], [TABLE]: [.48, .32, 0], [SHELF]: [.52, .17, -.34], [STOOL]: [.17, .17, 0], [BOX]: [.50, .30, -.19], [BAG]: [.40, 1.06, CELL / 2 - .02], [WICKER]: [.42, .25, -.16] };

// All of it in one piece, in the frame of the room, and the shade below it in another.
export function furnish(these, counts, plan = hut) {
    const things = these.map(([thing, ...at]) => [thing > RUG ? thing : pieceOf(plan, thing, at[0]), ...at]);
    if (plan.chest) things.unshift([BOX, ...plan.chest]);
    const matrix = new T.Matrix4(), spots = [], corners = [], p = new T.Vector3();
    const all = things.map(([thing, col, row, way]) => {
        placed(matrix, thing, col, row, way, plan);
        const foot = feet[thing];
        if (foot) for (const [u, v] of [[-1, 1], [1, 1], [-1, -1], [1, 1], [1, -1], [-1, -1]]) {
            const x = u * (foot[0] + .30), z = v * (foot[1] + .30);
            corners.push(...p.set(x, .028, z + foot[2]).applyMatrix4(matrix));
            spots.push(x, z, foot[0], foot[1]);
        }
        return pieceShape(thing, counts).clone().applyMatrix4(matrix);
    });
    // The sun gets a rougher one behind it.
    const full = all.reduce((n, g) => n + g.index.count, 0);
    for (const [thing, col, row, way] of things) if (thing !== RUG) all.push(shape(`rough ${thing}`, 60 + thing, draw[thing], 2).clone().applyMatrix4(placed(matrix, thing, col, row, way, plan)));
    const geometry = all.length ? mergeGeometries(all) : new T.BufferGeometry().setIndex([]), shade = new T.BufferGeometry();
    geometry.userData.shade = geometry.index.count - full;
    geometry.setDrawRange(0, full);
    for (const g of all) g.dispose();
    shade.setAttribute('position', new T.Float32BufferAttribute(corners, 3));
    shade.setAttribute('spot', new T.Float32BufferAttribute(spots, 4));
    return { geometry, shade };
}
