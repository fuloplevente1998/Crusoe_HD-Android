import * as T from 'three';
import { board, both, cord, DARK, IRON, lantern, lash, log, OAK, PALE, plain, ROPE, row, TEAL, WOOD } from './carpentry.js';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { warm } from './friday-place.js';
import { TILE } from './landscape.js';
import { layOn, slopeAt } from './relief.js';
import { Sculpt, mix, smooth, tone } from './sculpt.js';
import { HOUSE } from './camp-homes.js';
import { HUT, hutTurn, itemScale } from './world.js';

// What Robinson has furnished his own hut with, as far as it shows outside. In the frame of
// the hut (`cabin` in camp-homes.js): the door is in the south wall. OUT is from there to the wall's
// front face, which the pieces below are drawn for at z = 1.02.
export const TABLE = 2, LANTERN = 8, TROPHY = 16, MAT = 32, OUTSIDE = TABLE | LANTERN | TROPHY | MAT;
// His shutters, closed: not a thing of its own, `look` says so.
const CLOSED = 64;
export const shownOf = (bits, look = 0) => bits & OUTSIDE | (look & 1 ? CLOSED : 0);
const TAU = Math.PI * 2, { sin, cos, PI, abs, min, max, floor } = Math;
const OUT = HOUSE.front - 1.02, LIGHT = [.70, 1.185, 1.36 + OUT];

// A forked post beside the door, the lantern on its arm.
function post(s) {
    const [x, , z] = LIGHT;
    s.tube([[x + .02, -.10, z - .13], [x - .005, .70, z - .14], [x + .01, 1.40, z - .12], [x + .02, 1.56, z - .11]], t => .040 - .010 * t, (t, u) => mix(0xb79c78, 0x8a6b4c, .5 + .5 * sin(u * 19 + t * 11)), 'wood', { sides: 8, steps: 7 });
    s.tube(smooth([[x + .012, 1.30, z - .125], [x + .005, 1.44, z - .05], [x, 1.50, z + .02], [x, 1.52, z + .05]], 6), t => .024 - .008 * t, 0xa58763, 'wood', { sides: 6, steps: 5 });
    lash(s, [x + .010, 1.32, z - .125], [0, 1, 0], .040, 3, .012);
    cord(s, [[x, 1.51, z], [x, LIGHT[1] + .24, z]], .008);
    lantern(s, LIGHT, .82);
    for (const [a, r] of [[.3, .055], [2.4, .045], [4.4, .050]]) s.ball([x + .02 + .07 * sin(a), .02, z - .13 + .07 * cos(a)], [r, r * .7, r], 0x918b84, 'stone', { nu: 8, nv: 6 });
}
// A bench below the window, with a jug and a wooden bowl on it.
function bench(s) {
    s.at([1.06, 0, 1.24 + OUT], null, 1, b => {
        both(d => b.at([0, .335, d * .070], [0, 0, .004 * d], 1, q => q.box([0, 0, 0], [.62, .036, .132], tone(OAK, d > 0 ? 1.0 : .88), 'wood', { worn: .3 })));
        both(e => {
            both(d => log(b, [e * .255, -.03, d * .115], [e * .225, .33, d * .070], .024, WOOD, { sides: 7, steps: 1 }));
            b.box([e * .238, .285, 0], [.034, .044, .22], DARK, 'wood');
        });
        log(b, [-.24, .13, 0], [.24, .13, 0], .015, DARK, { sides: 5, steps: 1 });
        b.at([.17, .353, -.01], null, 1, j => {
            j.lathe([[0, 0], [.048, .002], [.075, .045], [.078, .085], [.050, .135], [.036, .165], [.046, .190], [.036, .186], [0, .15]], (x, y) => abs(y - .085) < .016 ? 0x3f7f78 : mix(0xc06b3e, 0xd98d57, y * 6), 'shell', { sides: 14 });
            j.tube(smooth([[.040, .175, 0], [.088, .165, 0], [.100, .115, 0], [.074, .070, 0]], 7), .010, 0xb5633a, 'shell', { sides: 5, steps: 7 });
        });
        b.at([-.13, .353, .01], null, 1, j => {
            j.lathe([[0, 0], [.045, .002], [.088, .045], [.094, .060], [.082, .058], [.040, .018], [0, .014]], 0x8a5631, 'wood', { sides: 14 });
            for (const [x, z, c] of [[-.03, .01, 0xf0a63a], [.03, -.02, 0xd9572f], [.012, .036, 0xf3c14a]]) j.ball([x, .056, z], [.034, .032, .034], c, 'skin', { nu: 8, nv: 6 });
        });
    });
}
// A mask that he carved, on a shield of driftwood, with tusks and feathers, high on the gable.
export function mask(t) {
    t.sheet((u, v) => { const a = u % 1 * TAU, w = v * (1 + .04 * sin(a * 5 + 1)); return [.185 * w * sin(a), .225 * w * cos(a) * (cos(a) < 0 ? 1.12 : 1), .030 * (1 - v ** 4)]; }, 18, 4, (x, y, z, u, v) => v > .8 ? DARK : mix(0xc49a66, 0x96693f, .5 + .5 * sin(x * 60 + 2 * sin(y * 15))), 'wood', { flip: false, grain: (u, v, p) => [p[1], p[0], 0] });
    // Feathers behind it.
    row(5, (i, q) => { const a = (q - .5) * 1.7; t.leaf([.09 * sin(a), .13, -.012], [sin(a), 1.2 * cos(a), -.05], .27 - .04 * abs(i - 2), .034, [0x2f8c84, 0xc2432c, 0xf0c050, 0xc2432c, 0x2f8c84][i], { droop: .04, fold: .3, steps: 4 }); });
    // The face: brow, long nose, hollow eyes, bared teeth.
    const pale = 0xe6bd84, cut = 0x3a2114;
    t.ball([0, .005, .040], [.105, .150, .055], (x, y, z) => mix(0xb9793f, 0xd99f60, .5 + .5 * z), 'wood', { nu: 14, nv: 10 });
    t.tube([[-.095, .058, .068], [0, .040, .100], [.095, .058, .068]], .019, 0xa3622f, 'wood', { sides: 6, steps: 6 });
    t.tube([[0, .050, .092], [0, -.045, .118]], [.013, .027], 0xc88a4c, 'wood', { sides: 7, steps: 3 });
    both(e => {
        t.ball([e * .048, .012, .082], [.026, .017, .014], cut, 'skin', { nu: 9, nv: 6 });
        t.ball([e * .048, .012, .094], [.009, .009, .007], 0xf6ead0, 'shell', { nu: 6, nv: 4 });
        row(2, i => t.tube([[e * (.070 + .012 * i), -.022 - .030 * i, .078 - .014 * i], [e * (.034 + .014 * i), -.040 - .030 * i, .098 - .010 * i]], .006, 0xc2432c, 'cloth', { sides: 4, steps: 1 }));
        t.tube(smooth([[e * .040, -.098, .082], [e * .105, -.120, .100], [e * .150, -.060, .100], [e * .155, .010, .085]], 7), u => .019 * (1 - u) + .003, 0xf6ead0, 'shell', { sides: 7, steps: 9 });
    });
    t.ball([0, -.092, .080], [.052, .024, .022], cut, 'skin', { nu: 10, nv: 6 });
    row(5, i => t.box([-.032 + .016 * i, -.086, .100], [.012, .018, .008], 0xf6ead0, 'shell'));
    cord(t, [[-.05, .22, .0], [0, .30, -.02], [.05, .22, .0]], .009);
    t.box([0, -.20, .030], [.09, .018, .012], pale, 'wood');
}
const trophy = s => s.at([0, 2.77, 1.115 + OUT], [-.10, 0, 0], .92, mask);
// A woven mat, rolled up and tied, leaning beside the door.
function mat(s) {
    s.at([-.70, .02, 1.235 + OUT], [-.20, .1, .055], 1, m => {
        const long = .74, stripe = y => { const k = (y / long * 9) % 1; return y < .05 || y > long - .05 ? 0xc2432c : k < .28 ? 0x2f8c84 : k < .40 ? 0xf3e6c8 : 0xd9b468; };
        m.lathe([[.050, 0], ...row12(i => [.074, .012 + (long - .024) * i / 11]), [.050, long]], (x, y) => stripe(y), 'straw', { sides: 14, bump: a => 1 + .035 * cos(a) });
        for (const y of [0, long]) m.lathe(y ? [[.066, y - .004], [.050, y + .004], [.036, y - .006], [.018, y + .004], [0, y - .004]] : [[0, .004], [.066, .004]], (x, h, z, u, v) => Math.round(v * 4) % 2 ? 0x8a6a34 : 0xe3c886, 'straw', { sides: 14 });
        // The free edge of the weave, and two cords.
        m.box([.030, long / 2, .070], [.016, long * .97, .010], 0xb08a45, 'straw');
        for (const y of [.18, .56]) m.at([0, y, 0], null, 1, c => c.coil(.080, .010, 2, ROPE));
        cord(m, smooth([[.05, .56, .065], [.10, .50, .09], [.07, .42, .10]], 6), .008);
    });
}
const row12 = draw => Array.from({ length: 12 }, (_, i) => draw(i));

// Closed shutters over the windows of `cabin` and over the open ones beside them.
function closed(s) {
    const { x: X, z: Z } = HOUSE, face = Z + .13;
    for (const [x, z, turn] of [[.95, face - .02, 0], [-.95, face - .02, 0], [-.38, .02 - face, PI], [X + .11, 0, PI / 2], [-X - .11, 0, -PI / 2]]) s.at([x, 1.20, z], [0, turn, 0], 1.14, q => plain(q, () => {
        q.box([0, 0, .072], [.70, .42, .044], tone(TEAL, .25), 'wood');
        both(e => {
            row(2, i => board(q, [e * (.092 + i * .172), 0, .108], [.164, .46, .030], TEAL, [0, 0, 0]));
            for (const y of [-.15, .15]) q.box([e * .178, y, .128], [.31, .038, .018], tone(TEAL, .70), 'wood');
            q.box([e * .33, .15, .134], [.05, .05, .016], IRON, 'iron');
        });
    }));
}
const shapes = new Map(), parts = [[CLOSED, closed], [LANTERN, post], [TABLE, bench], [TROPHY, trophy], [MAT, mat]];
export function decorShape(bits) {
    if (!shapes.has(bits)) shapes.set(bits, withShade(...[0, 1].map(rough => { const s = new Sculpt(31, rough); for (const [bit, draw] of parts) if (bits & bit) draw(s); return crafted(s.geometry(), 'hut decor'); })));
    return shapes.get(bits);
}

// `look` as in Hut.java: 1 the shutters are closed, 2 he has put the lantern out.
export function decor(world, map, { heightAt, levels, put }, tile, bits, night, look = 0) {
    const tx = tile % 180, tz = floor(tile / 180), model = new T.Group(), shown = shownOf(bits, look);
    if (!shown) return { model, tx, tz };
    const things = put(decorShape(shown)), finer = levels(things);
    // It opens up with the hut when he is behind it.
    things.material = world.standing ?? things.material;
    // Just as live.js puts up the hut itself.
    things.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
    things.rotation.y = hutTurn(tx, tz);
    layOn(things, slopeAt(world.height, tx, tz, TILE));
    things.scale.setScalar(itemScale(HUT));
    model.add(things);
    if (!(bits & LANTERN) || look & 2) return { model, tx, tz, animate: (dt, away) => finer(away) };
    things.updateMatrixWorld();
    const at = things.localToWorld(new T.Vector3(...LIGHT)), glow = warm(heightAt, at.x / TILE, at.z / TILE, 3.3, .55), ground = heightAt(at.x / TILE, at.z / TILE);
    glow.sand.position.set(at.x, ground, at.z);
    glow.air.position.copy(at);
    model.add(glow.sand, glow.air);
    let seconds = tile % 9;
    return {
        model, tx, tz, dispose: glow.dispose,
        animate(dt, away) {
            finer(away);
            seconds += dt;
            const power = night.value * (1 + .03 * sin(seconds * 5) + .02 * sin(seconds * 11.3));
            glow.sand.visible = glow.air.visible = power > .02;
            glow.sand.material.uniforms.power.value = .34 * power;
            glow.air.material.uniforms.power.value = .62 * power;
        },
    };
}
