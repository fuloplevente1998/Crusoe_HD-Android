import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { bed as bedOf } from './camp-homes.js';
import { works } from './camp-work.js';
import { board, both, branch, BRASS, cord, cushion, DARK, IRON, lash, LINEN, log, OAK, PALE, RED, ROPE, row, TEAL, WOOD } from './carpentry.js';
import { crafted } from './craft.js';
import { mask } from './hut-decor.js';
import { RUG as RUG_SIZE, rugColour } from './hut-paint.js';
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
// The big chest of the camp.
const box = s => s.at([0, 0, -.19], null, .69, works.bigChest);

function table(s) {
    row(4, i => board(s, [0, .86, -.33 + i * .22], [[1.18, 1.10, 1.14, 1.20][i], .055, .206], [0xa9794a, 0x8d6a48, 0xb0875a, 0x967050][i], [.006 * (i - 1.5), .010 * (i - 1.5), .008 * (i % 2 ? 1 : -1)]));
    both(e => {
        both(d => { branch(s, [e * .50, 0, d * .34], [e * .44, .84, d * .28], .044, 0x86684a, { sides: 7, steps: 5, bend: .012 }); lash(s, [e * .447, .75, d * .287], [0, 1, 0], .046, 3, .014); });
        branch(s, [e * .455, .78, -.36], [e * .455, .78, .36], .030, 0x6f5640, { sides: 6, steps: 4, bend: .010 });
        branch(s, [e * .485, .24, -.30], [e * .485, .24, .30], .026, 0x6f5640, { sides: 6, steps: 4, bend: .010 });
    });
    branch(s, [-.48, .27, 0], [.48, .27, 0], .026, 0x6f5640, { sides: 6, steps: 4, bend: .010 });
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
        both(d => { branch(s, [e * .55, 0, z + d * .17], [e * .54, 2.08, z + d * .16], .034, 0x7d6248, { sides: 7, steps: 7, bend: .012 }); });
        for (const y of BOARDS) lash(s, [e * .545, y + .01, z + .168], [0, 1, 0], .036, 3, .012);
    });
    for (const y of BOARDS) both(d => board(s, [0, y, z + d * .098], [1.16 + .03 * d * sin(y * 9), .038, .186], [0xa07650, 0x8a6a4a][(d > 0) ^ (y > 1)], [0, .006 * d, .005 * sin(y * 7 + d)]));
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
    s.tube(smooth([[0, FLAME + .45, 0], [.035, FLAME + .42, 0], [.01, FLAME + .38, 0], [-.03, FLAME + .42, 0]], 7), .010, IRON, 'iron', { sides: 5, steps: 7 });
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
        const [wide, long] = RUG_SIZE;
        r.sheet((u, v) => { const x = (2 * u - 1) * wide, z = (1 - 2 * v) * long; return [x + .012 * sin(z * 6), .012 + .006 * sin(x * 5 + 1) * sin(z * 4), z + .012 * sin(x * 5)]; }, 24, 30, (x, y, z) => rugColour(x, z), 'rug', { grain: (u, v) => [(2 * u - 1) * wide, (1 - 2 * v) * long, 0, 1] });
        both(e => row(34, i => { const x = -wide + 2 * wide * (i + .5) / 34; r.tube([[x, .012, e * long], [x + .02 * sin(i * 5), .008, e * (long + .10)]], .009, 0xe8d3a0, 'straw', { sides: 3, steps: 1, cap: false }); }));
    });
}

// What the hut remembers (Keepsakes.java): the first four on top of the shelf, the rest by the trophies.
function keepsake(s, i) {
    const top = 2.09, x = [-.42, -.14, .14, .42][i], z = BACK + .30;
    if (i === 0) {
        // The captain's chest: the lid leans open behind the gold that was in it.
        s.at([x, top, z], [0, .18, 0], 1, c => {
            c.box([0, .060, 0], [.23, .12, .15], 0x9a5c2c, 'wood');
            c.at([0, .118, -.076], [-.32, 0, 0], 1, l => l.plate([[-.115, 0], [.115, 0], [.115, .075], [.075, .118], [0, .132], [-.075, .118], [-.115, .075]], .035, 0x7a4622, 'wood'));
            both(e => c.box([e * .075, .060, .003], [.022, .125, .154], BRASS, 'brass'));
            c.ball([0, .118, 0], [.098, .034, .060], 0xe8b83c, 'brass', { nu: 12, nv: 5 });
            row(4, k => c.ball([-.066 + k * .044, .142 - .008 * (k % 3), .030 - .022 * (k % 2)], [.024, .010, .024], 0xffdc6a, 'brass', { nu: 7, nv: 4 }));
            c.box([0, .082, .078], [.040, .048, .012], 0xf0cc68, 'brass');
        });
    } else if (i === 1) {
        // The lens from the lighthouse in its ring.
        s.at([x, top, z], null, 1, c => {
            c.lathe([[0, 0], [.075, .002], [.070, .02], [.022, .03], [.018, .05], [0, .052]], BRASS, 'brass', { sides: 12 });
            c.ball([0, .145, 0], [.085, .090, .040], 0x8fd8ec, 'shell', { nu: 14, nv: 10 });
            c.at([0, .145, 0], [PI / 2, 0, 0], 1, q => q.coil(.092, .012, 1, BRASS));
        });
    } else if (i === 2) {
        s.at([x, top, z], null, 1, c => row(3, k => {
            const h = [.15, .24, .12][k];
            c.at([(k - 1) * .055, 0, .01 * (k % 2)], [0, k, (1 - k) * .22], 1, q => q.lathe([[0, 0], [.036, .002], [.038, h * .70], [0, h]], [0x9a86d8, 0xb9a2f0, 0x8a78c8][k], 'shell', { sides: 6 }));
        }));
    } else if (i === 3) {
        // The turtle's shell on its rim, a plate in the middle and the others around it.
        s.at([x, top, z], [.30, 0, 0], 1, c => {
            c.ball([0, .036, 0], [.150, .024, .130], 0xc2ae6c, 'shell', { nu: 14, nv: 4 });
            c.ball([0, .040, 0], [.132, .098, .114], 0x4f6a30, 'shell', { nu: 14, nv: 6 });
            c.ball([0, .122, .010], [.050, .021, .046], 0xa0b05e, 'shell', { nu: 6, nv: 4 });
            row(6, k => { const a = k * PI / 3; c.at([sin(a) * .090, .098, cos(a) * .078], [cos(a) * .72, 0, -sin(a) * .72], 1, q => q.ball([0, 0, 0], [.037, .014, .034], 0x8a9e4c, 'shell', { nu: 6, nv: 3 })); });
        });
    } else if (i === 4) {
        // His first catch, dried, below the board.
        s.at([0, 1.03, BACK + .16], null, 1, f => {
            f.ball([-.05, 0, 0], [.30, .105, .045], (a, b) => mix(0x56737c, 0xd8cfae, smooth01(.5 - b * 6)), 'skin', { nu: 18, nv: 8 });
            f.plate([[.20, .018], [.40, .12], [.35, 0], [.40, -.12], [.20, -.018]], .016, 0x5c7472, 'skin');
            f.plate([[-.16, .085], [-.06, .155], [.10, .075]], .014, 0x5c7472, 'skin');
            f.plate([[-.12, -.010], [.00, -.052], [-.02, .012]], .014, 0x4a6268, 'skin', { bevel: .1 });
            f.ball([-.27, .022, .036], [.020, .020, .012], DARK, 'skin', { nu: 7, nv: 5 });
            // A cord around it at each end, up to the board.
            both(e => f.tube([[e * .15 - .05, -.090, .034], [e * .15 - .05, 0, .056], [e * .15 - .05, .09, .026], [e * .19 - .03, .20, -.02]], .009, ROPE, 'straw', { sides: 4, steps: 6 }));
        });
    } else if (i === 5) {
        // The oar of the canoe, above it.
        s.at([0, 2.22, BACK + .14], [0, 0, .09], 1, o => {
            branch(o, [-.58, 0, 0], [.34, 0, 0], .022, 0xb98a52, { sides: 8, steps: 6, bend: .004 });
            o.plate([[.28, .022], [.36, .068], [.56, .078], [.64, .045], [.65, 0], [.64, -.045], [.56, -.078], [.36, -.068], [.28, -.022]], .026, 0xc0905a, 'wood');
            both(e => lash(o, [e * .30, 0, 0], [1, 0, 0], .027, 3, .010));
        });
    } else {
        // A feather of the parrot, stuck behind the board.
        s.at([.58, 1.62, BACK + .15], [0, 0, -.25], 1, f => {
            f.plate([[0, -.02], [.055, .12], [.040, .26], [0, .33], [-.035, .22], [-.045, .10]], .008, 0xd8382a, 'cloth');
            f.tube([[0, -.10, .006], [.004, .30, .006]], .006, 0xf0e4c8, 'shell', { sides: 4, steps: 3 });
        });
    }
}
const smooth01 = v => max(0, min(1, v));

const draw = [bed, table, shelf, lamp, trophies, rug, stool, box, sleepingBag, wickerChest, s => hanging(s, FLAME, 3.88), s => hanging(s, 2.26, 2.74)], shapes = new Map();
const parts = { letter, medal, keepsake };
function shape(key, seed, make, rough = 0) {
    if (!shapes.has(key)) { const s = new Sculpt(seed, rough); make(s); shapes.set(key, crafted(s.geometry(), 'hut ' + key)); }
    return shapes.get(key);
}
// A piece in the middle of its cell. The shelf and the board come with what belongs to them.
export function pieceShape(thing, { letters = 0, medals = 0, keeps = 0 } = {}) {
    const own = shape(thing, 60 + thing, draw[thing]), more = thing === SHELF ? min(10, letters) : thing === TROPHIES ? min(20, medals) : 0;
    const kept = thing === SHELF ? keeps & 15 : thing === TROPHIES ? keeps & 112 : 0;
    if (!more && !kept) return own;
    const name = thing === SHELF ? 'letter' : 'medal', key = `${name}s ${more} ${kept}`;
    if (!shapes.has(key)) shapes.set(key, mergeGeometries([own, ...Array.from({ length: more }, (_, i) => shape(`${name} ${i}`, 80 + i, s => parts[name](s, i))),
        ...[0, 1, 2, 3, 4, 5, 6].filter(i => kept >> i & 1).map(i => shape(`keepsake ${i}`, 110 + i, s => parts.keepsake(s, i)))]));
    return shapes.get(key);
}
// Every piece and its shadow made once ahead: the first of a kind takes a while (hut-room.js).
export function makeAll() {
    draw.forEach((make, thing) => {
        pieceShape(thing);
        if (thing !== RUG) shape(`rough ${thing}`, 60 + thing, make, 2);
    });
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
