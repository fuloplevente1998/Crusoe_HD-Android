import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { beastShape } from './beasts.js';
import { aim, ROPE } from './carpentry.js';
import { layOn, slopeAt } from './relief.js';
import { Sculpt, tone } from './sculpt.js';
import { TILE } from './landscape.js';
import { wildlifeGeometry } from './wildlife.js';

// The goats of the pen: the wild one of beasts.js with a rope round its neck, and
// two bones more, so that it can put its head down to the grass. The legs step
// with the poses of wildlife.js.
const { sin, cos, PI, min, max, abs, hypot, atan2 } = Math;
const { damp, clamp, smoothstep } = T.MathUtils;
const NECK = [0, .86, .30], POLL = [0, 1.09, .56];
const STRIDE = .83, LIFT = .085;

function collar() {
    const s = new Sculpt(5), low = [0, .80, .33], high = [0, 1.09, .58], at = low.map((v, k) => v + (high[k] - v) * .40);
    s.at(at, aim(low, high).turn, 1, c => {
        c.coil(.168, .022, 2.1, ROPE, 'straw', { steps: 12, wobble: .015 });
        // The knot, a loose end and a wooden tag under the throat.
        c.ball([0, .03, .185], [.040, .034, .030], tone(ROPE, .9), 'straw', { nu: 8, nv: 6 });
        c.tube([[.01, .03, .19], [.05, -.03, .225], [.045, -.11, .215]], [.017, .012], ROPE, 'straw', { sides: 5, steps: 4 });
    });
    s.at([0, .725, .560], [-.25, 0, 0], 1, c => {
        c.lathe([[0, -.012], [.050, -.012], [.056, 0], [.050, .012], [0, .012]].map(([r, y]) => [r, y]), 0xc98a4c, 'wood', { sides: 12 });
        c.tube([[0, .0, -.05], [0, .06, -.06]], .010, ROPE, 'straw', { sides: 4, steps: 1 });
    });
    return s.geometry();
}

const shapes = [], coatings = [null, [1.22, 1.24, 1.30], [.62, .52, .50]];
// Three coats: tan, pale and brown. `rough` 1 for the distance.
function goatShape(kind, rough) {
    const key = kind * 2 + rough;
    if (shapes[key]) return shapes[key];
    if (kind) {
        const plain = goatShape(0, rough), geometry = plain.clone(), paint = coatings[kind];
        geometry.morphAttributes.position = plain.morphAttributes.position;
        geometry.morphTargetsRelative = true;
        const { color, grain } = geometry.attributes;
        for (let i = 0; i < color.count; i++) if (grain.getW(i) > 11.5) color.setXYZ(i, ...paint.map((v, k) => min(1, v * color.getComponent(i, k) + (kind === 1 ? .06 : 0))));
        return shapes[key] = geometry;
    }
    const geometry = wildlifeGeometry('goat', mergeGeometries([beastShape('goat', rough), collar()]));
    const { position } = geometry.attributes, n = position.count, bones = new Uint16Array(4 * n), shares = new Float32Array(4 * n);
    for (let i = 0; i < n; i++) {
        const y = position.getY(i) - .80, z = position.getZ(i) - .33, along = .757 * y + .653 * z;
        const neck = smoothstep(along, -.05, .17), head = max(smoothstep(along, .22, .37), smoothstep(y, .40, .48));
        bones.set([0, 1, 2, 0], 4 * i);
        shares.set([1 - neck, neck * (1 - head), neck * head, 0], 4 * i);
    }
    geometry.setAttribute('skinIndex', new T.BufferAttribute(bones, 4));
    geometry.setAttribute('skinWeight', new T.BufferAttribute(shares, 4));
    return shapes[key] = geometry;
}

function goat(world, kind) {
    const material = world.coat?.get(world.prowling ?? world.stillMat, 'goat') ?? world.weathered;
    const mesh = new T.SkinnedMesh(goatShape(kind, 0), material), [body, neck, head] = [new T.Bone(), new T.Bone(), new T.Bone()];
    neck.position.set(...NECK);
    head.position.set(POLL[0] - NECK[0], POLL[1] - NECK[1], POLL[2] - NECK[2]);
    mesh.add(body.add(neck.add(head)));
    mesh.updateMatrixWorld(true);
    mesh.bind(new T.Skeleton([body, neck, head]));
    mesh.boundingSphere = new T.Sphere(new T.Vector3(0, .75, .1), 1.35);
    mesh.castShadow = mesh.receiveShadow = true;
    mesh.updateMorphTargets();
    return { mesh, neck, head };
}

// One paw: on the ground it goes back as fast as the goat goes on.
function pace(weights, index, cycle, amount) {
    const t = cycle - Math.floor(cycle), swing = max(0, (t - .56) / .44);
    weights[index] = (.28 - t + swing * swing * (3 - 2 * swing)) * STRIDE * amount;
    weights[index + 1] = 16 * swing * swing * (1 - swing) * (1 - swing) * LIFT * amount;
}

// Where they may stand, from the middle of the pen, and what they stand at.
const WIDE = 2.45, NORTH = -.78, SOUTH = 1.22;
const starts = [[-1.9, .55, 1.9], [1.75, -.35, -1.2], [.25, 1.05, 2.5]];
const sizes = [1.02, .95, .86];
// Three circles stand for a goat: head, middle and rump.
const parts = [.72, .05, -.48];
const meets = (x, z, a, other, bx, bz, b) => {
    for (const p of parts) for (const q of parts) if (hypot(x + p * sin(a) - bx - q * sin(b), z + p * cos(a) - bz - q * cos(b)) < .74) return true;
    return false;
};

// The goats of one pen. `ground` is the height at a place of the pen.
export function herd(world, tile, seat) {
    const root = new T.Group(), goats = [];
    const cx = tile % 180 + 1, cz = Math.floor(tile / 180) + .5;
    let seed = tile % 97 / 97;
    const chance = () => (seed = (seed * 9301 + .49297) % 1);
    const fits = (me, x, z, a) => goats.every(g => g === me || !g.mesh.visible || !meets(x, z, a, g, g.x, g.z, g.heading) && !(g.to && meets(x, z, a, g, g.to[0], g.to[1], g.to[2])));

    function wander(g) {
        for (let i = 0; i < 10; i++) {
            // Sometimes to the trough at the north fence, else anywhere.
            const thirsty = chance() < .22, x = thirsty ? -1.45 + .55 * chance() : (2 * chance() - 1) * WIDE, z = thirsty ? NORTH - .16 : NORTH + (SOUTH - NORTH) * chance();
            const dx = x - g.x, dz = z - g.z, far = hypot(dx, dz), way = atan2(dx, dz), end = thirsty ? PI : way;
            if (far < .7) continue;
            const nose = [x + 1.0 * sin(end), z + 1.0 * cos(end)];
            if (!thirsty && (abs(nose[0]) > 3.35 || nose[1] < -1.55 || nose[1] > 2.02)) continue;
            if ([.25, .5, .75, 1].some(t => !fits(g, g.x + dx * t, g.z + dz * t, way)) || !fits(g, x, z, end)) continue;
            Object.assign(g, { from: [g.x, g.z], to: [x, z, end], way, far, gone: 0, act: 'walk', thirsty });
            return true;
        }
        return false;
    }
    function next(g) {
        g.to = null;
        const dice = chance();
        if (g.act !== 'walk' && dice < .42 && wander(g)) return;
        g.act = g.act === 'walk' && g.thirsty ? 'drink' : g.act === 'graze' && dice > .72 ? 'look' : 'graze';
        g.left = g.act === 'look' ? 2 + 3 * chance() : g.act === 'drink' ? 4 + 3 * chance() : 5 + 7 * chance();
        g.side = chance() * 2 - 1;
    }
    return {
        root,
        set(count) {
            for (let i = 0; i < 3; i++) {
                if (i < count && !goats[i]) {
                    const [x, z, heading] = starts[i], g = goats[i] = { ...goat(world, i), x, z, heading, kind: i, act: i === 1 ? 'look' : 'graze', left: 1.5 + 2.1 * i, down: 0, turn: 0, cycle: i * .37, walk: 0, side: 0, rough: 0 };
                    g.mesh.scale.setScalar(sizes[i]);
                    root.add(g.mesh);
                }
                if (goats[i]) goats[i].mesh.visible = i < count;
            }
        },
        // `hero` is where Robinson is, from the middle of the pen, in world units.
        update(dt, seconds, hero, far) {
            for (const g of goats) {
                if (!g.mesh.visible) continue;
                const { mesh } = g, size = mesh.scale.x, rough = far ? 1 : 0;
                if (g.rough !== rough) mesh.geometry = goatShape(g.kind, g.rough = rough);
                let step = 0, bend = 0, down = 0, look = 0;
                if (g.act === 'walk') {
                    // Turn first, then go; at the end turn to what it wants.
                    const there = g.gone >= g.far, wanted = there ? g.to[2] : g.way, off = atan2(sin(wanted - g.heading), cos(wanted - g.heading));
                    bend = clamp(off * 3, -1.1, 1.1) * dt;
                    if (abs(off) < .02) { g.heading = wanted; if (there) next(g); } else g.heading += bend;
                    if (!there && abs(off) < .5) {
                        step = dt * min(.62, .12 + 1.6 * min(g.gone, g.far - g.gone + .03)) * (1 - abs(off));
                        g.gone = min(g.far, g.gone + step);
                        const t = g.gone / g.far;
                        g.x = g.from[0] + (g.to[0] - g.from[0]) * t;
                        g.z = g.from[1] + (g.to[1] - g.from[1]) * t;
                    }
                    down = .12;
                } else {
                    if ((g.left -= dt) < 0) next(g);
                    if (g.act === 'graze') { down = 1; look = .30 * sin(seconds * .55 + g.kind * 2); }
                    else if (g.act === 'drink') down = .74;
                    else {
                        // It looks up at Robinson when he is near.
                        const to = atan2(hero.x - g.x, hero.z - g.z) - g.heading, seen = atan2(sin(to), cos(to));
                        look = hypot(hero.x - g.x, hero.z - g.z) < 9 && abs(seen) < 2 ? clamp(seen, -.95, .95) : g.side * .8;
                    }
                }
                // Turning on the spot takes small steps too.
                const pacing = step / max(dt, 1e-4) / .62, stirs = min(1, pacing + abs(bend) / max(dt, 1e-4) * .45);
                g.walk = damp(g.walk, stirs, 9, dt);
                g.cycle += (step + abs(bend) * .32) / (STRIDE * size);
                g.down = damp(g.down, down, down > g.down ? 2.2 : 3, dt);
                g.turn = damp(g.turn, look, 3.4, dt);
                const w = mesh.morphTargetInfluences, chew = seconds * 8.5 + g.kind * 2;
                pace(w, 0, g.cycle, g.walk); pace(w, 2, g.cycle + .5, g.walk); pace(w, 4, g.cycle + .08, g.walk); pace(w, 6, g.cycle + .58, g.walk);
                w[8] = .40 * sin(seconds * 2.2 + g.kind) + .3 * g.walk * sin(4 * PI * g.cycle);
                w[9] = (sin(seconds * .9 + g.kind * 2) > .35 ? .8 * sin(seconds * 13) : .25 * sin(seconds * 1.3)) * (1 - .5 * g.walk);
                // Head down between two bites, small tugs at the grass; chewing when it is up.
                const tug = g.down * .05 * max(0, sin(seconds * 3.1 + g.kind * 1.7)) ** 3;
                g.neck.rotation.set(1.74 * g.down - 2.2 * tug + .035 * g.walk * sin(4 * PI * g.cycle), g.turn * .55 * (1 - .4 * g.down), 0, 'YXZ');
                g.head.rotation.set(-.62 * g.down + .5 * tug + .025 * sin(chew) * (1 - g.walk), g.turn * .55 * (1 - .5 * g.down), .05 * sin(chew * .5) * (1 - g.down), 'YXZ');
                const tx = cx + g.x / TILE, tz = cz + g.z / TILE;
                mesh.position.set(tx * TILE, seat(tx, tz), tz * TILE);
                mesh.rotation.y = g.heading;
                layOn(mesh, slopeAt(world.height, tx, tz, TILE));
            }
        },
    };
}
