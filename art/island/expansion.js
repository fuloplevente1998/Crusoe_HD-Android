import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { beastShape } from './beasts.js';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { BRIDGES, HIVES, POOLS } from './expansion-plan.js';
import { drawItem } from './items.js';
import { TILE } from './landscape.js';
import { banks, bridgeHeads, deckAt, HALF, ropeBridge } from './rope-bridge.js';
import { Sculpt } from './sculpt.js';
import { clam, RING, ringOf, snail, WATER } from './tide-pool.js';
import { HIGH, hive, LOW, swarm } from './wild-hive.js';

// The places of the second expansion on the map: rope bridges, wild hives and the pools of the ebb. What they are like now
// comes from the game as `more`, with a new area and whenever something in it changes:
//   { bridges: one bit for each bridge he has built, hives: one bit for each hive that is EMPTY,
//     tide: true while the ebb lasts on the Quiet Reef, pools: one bit for each pool searched today }
// The bits are in the order of expansion-plan.js. Without `more` nothing of it is shown.
const { sin, cos, min, max, atan2, hypot } = Math, TAU = 2 * Math.PI;
// Tiles from Robinson at which a thing is built and seen, at which the simple model does, and at which bees fly.
const SEEN = 44, CLOSE = 13, BEES = 11, NONE = { bridges: 0, hives: 0, tide: false, pools: 0 };

const shapes = new Map();
const shape = (key, draw, rough = 0) => {
    if (!shapes.has(key + rough)) { const s = new Sculpt(key.length * 13 + 5, rough); draw(s); shapes.set(key + rough, crafted(s.geometry(), 'expansion ' + key)); }
    return shapes.get(key + rough);
};
// Only what every piece has, so that they can be joined.
const plain = geometry => {
    const own = new T.BufferGeometry().setIndex(geometry.index);
    for (const name of ['position', 'normal', 'color', 'grain']) own.setAttribute(name, geometry.attributes[name].clone());
    return own;
};
const pools = new Map();
/** The pool with what lives in it: [model, x, z, turn, size, above the ground]. Without the crab and the snail once it is searched. */
export function poolShape(searched, rough = 0) {
    const key = `${searched} ${rough}`;
    if (!pools.has(key)) {
        const put = (geometry, x, z, turn, size, up) => { const own = plain(geometry); own.computeBoundingBox(); return own.translate(0, -own.boundingBox.min.y, 0).rotateY(turn).scale(size, size, size).translate(x, up, z); };
        const parts = [plain(shape('pool', ringOf, rough)), put(shape('clam', clam, rough ? 2 : 0), .16, -.50, .35, .88, WATER - .05)];
        if (!searched) parts.push(put(drawItem('star', rough ? 2 : 1), .34, .22, .5, .42, WATER + .004), put(shape('snail', snail, rough ? 2 : 0), .66, .56, 2.0, .46, RING - .03), put(crafted(beastShape('crab', rough ? 2 : 1).clone()), -.40, .02, .5, .46, WATER - .03));
        pools.set(key, mergeGeometries(parts));
    }
    return pools.get(key);
}

export function expansion(map, world) {
    const root = new T.Group(), places = [], height = (x, z) => max(.025, world.height(x, z));
    let now = NONE, told = false, here = [0, 0], seconds = 0, day = true;
    world.root.add(root);
    const put = geometry => {
        const mesh = new T.Mesh(geometry, world.weathered);
        mesh.castShadow = mesh.receiveShadow = true;
        return mesh;
    };
    // Two models in one buffer: the full one near him, the simple one from afar and for the sun.
    const levels = mesh => {
        const { geometry } = mesh, { shade } = geometry.userData, full = geometry.index.count - shade;
        let far = false;
        const range = simple => simple ? geometry.setDrawRange(full, shade) : geometry.setDrawRange(0, full);
        mesh.onBeforeShadow = () => range(true);
        mesh.onAfterShadow = () => range(far);
        return away => range(far = away > CLOSE);
    };

    const spans = map.area === 'island' ? BRIDGES.map(([x0, z0, x1, z1]) => {
        const x = (x0 + x1) / 2, z = (z0 + z1) / 2, ground = (a, b) => height(x + a / TILE, z + b / TILE);
        return { x, z, ground, ends: undefined };
    }) : [];
    spans.forEach((span, k) => {
        const { x, z, ground } = span;
        for (const built of [true, false]) places.push({ x, z, wanted: () => built === !!(now.bridges >> k & 1), make() {
            const place = built ? { ...(span.ends ??= banks(ground)), ground } : { ground }, name = (built ? 'bridge' : 'heads') + k, draw = (built ? ropeBridge : bridgeHeads)(place);
            const model = put(withShade(shape(name, draw), shape(name, draw, 2)));
            model.position.set(x * TILE, 0, z * TILE);
            return { model, finer: levels(model) };
        } });
    });
    if (map.area === 'island') HIVES.forEach(([x, z, px, pz], k) => {
        for (const empty of [false, true]) places.push({ x: px, z: pz, wanted: () => empty === !!(now.hives >> k & 1), make() {
            const heart = new T.Vector3();
            if (!world.crown(px, pz, heart)) return;
            // Beside the stem of the palm, its comb turned half towards where he stands to reach it.
            const model = new T.Group(), turn = atan2(x * TILE - heart.x, z * TILE - heart.z) - .7, floor = height(heart.x / TILE, heart.z / TILE), stem = heart.y - .42;
            const up = min(.75, max(.26, stem - floor - 1.95 - HIGH)), name = `hive ${empty} ${up.toFixed(2)}`, draw = hive({ empty, up });
            const body = put(withShade(shape(name, draw), shape(name, draw, 2)));
            model.position.set(heart.x + .52 * cos(turn), stem - LOW - HIGH - up, heart.z - .52 * sin(turn));
            model.rotation.y = turn;
            model.add(body);
            if (empty) return { model, finer: levels(body) };
            const bees = [1, -1].map(way => { const mesh = put(shape('swarm' + way, swarm(way), 1)); mesh.castShadow = false; mesh.position.y = LOW + HIGH * .5; model.add(mesh); return mesh; });
            return { model, finer: levels(body), animate(away) {
                bees.forEach((mesh, i) => {
                    mesh.visible = day && away < BEES;
                    mesh.rotation.y = (i ? -1 : 1) * (seconds * (i ? 1.25 : .95) + .5 * sin(seconds * 1.7 + i)) % TAU;
                    mesh.position.y = LOW + HIGH * .5 + .10 * sin(seconds * 2.3 + i * 2) + .03 * sin(seconds * 7.1);
                });
            } };
        } });
    });
    if (map.area === 'reef') POOLS.forEach(([x, z], k) => {
        for (const searched of [false, true]) places.push({ x, z, wanted: () => now.tide && searched === !!(now.pools >> k & 1), make() {
            const model = put(poolShape(searched));
            model.castShadow = false;
            // Its foot is a hand's breadth deep in the sand, which is not quite level.
            const around = [0, 1, 2, 3, 4, 5].map(i => height(x + .36 * sin(i * TAU / 6), z + .36 * cos(i * TAU / 6))), low = min(...around), high = max(...around);
            model.position.set(x * TILE, max(low + .10, high - .05) - .06, z * TILE);
            model.rotation.y = k * 1.9 + .3;
            return { model, finer: away => { model.geometry = poolShape(searched, away > CLOSE ? 1 : 0); } };
        } });
    });

    // No grass grows through the planks and over the stones at their ends. homestead.js says so for its own places.
    const { bare } = world, own = [...spans.flatMap(({ x, z }) => [-1, 0, 1].map(i => z * 180 + x + i)), ...map.area === 'reef' ? POOLS.map(([x, z]) => z * 180 + x) : []];
    let others = new Map();
    const clear = () => bare?.(new Map([...others, ...told ? own.map(tile => [tile, 1]) : []]));
    if (own.length) world.bare = tiles => { others = tiles; clear(); };

    return {
        root,
        /** @param {{x: number, z: number, hour: number, weather?: number, more?: {bridges: number, hives: number, tide: boolean, pools: number}}} state */
        update({ x, z, hour, weather = 0, more }) {
            if (more) { now = { ...NONE, ...more }; if (!told) { told = true; if (own.length) clear(); } }
            here = [x, z];
            day = hour > 6.2 && hour < 18.6 && weather < 2;
            // One new thing in a picture: all at once would be felt.
            let busy = false;
            for (const place of places) {
                const away = hypot(place.x - x, place.z - z), near = told && away < SEEN && place.wanted();
                if (near && !place.built && !busy) { busy = true; place.built = place.make() ?? {}; if (place.built.model) root.add(place.built.model); }
                if (!place.built?.model) continue;
                place.built.model.visible = near;
                if (near) { const far = away > CLOSE; if (far !== place.far) place.built.finer((place.far = far) ? Infinity : 0); }
            }
        },
        animate(dt) {
            seconds += dt;
            for (const { x, z, built } of places) if (built?.animate && built.model.visible) built.animate(hypot(x - here[0], z - here[1]));
        },
        /** The height he stands at, in world units: that of the deck on a bridge he has built, else `ground`. */
        floorAt(x, z, ground) {
            for (const [k, span] of spans.entries()) {
                const a = x - span.x * TILE;
                if (!(now.bridges >> k & 1) || Math.abs(a) > HALF + .3 || Math.abs(z - span.z * TILE) > TILE / 2) continue;
                const deck = deckAt(span.ends ??= banks(span.ground), max(-HALF, min(HALF, a)));
                return ground + (deck - ground) * min(1, (HALF + .3 - Math.abs(a)) / .3);
            }
            return ground;
        },
    };
}
