import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { beastShape } from './beasts.js';
import { crafted } from './craft.js';
import { withShade } from './draw-order.js';
import { drawItem } from './items.js';
import { TILE } from './landscape.js';
import { layOn, slopeAt } from './relief.js';
import { banks, bridgeHeads, deckAt, HALF, ropeBridge } from './rope-bridge.js';
import { salt } from './salt-pan.js';
import { Sculpt } from './sculpt.js';
import { clam, RING, ringOf, snail, WATER } from './tide-pool.js';
import { HIGH, hive, LOW, swarm } from './wild-hive.js';

// The places of the second expansion on the map (NovaDeeds.places). They come from the game as `wave`, with a new area
// and whenever something in it changes: [kind, tile, a, b], the tile as z * 180 + x on every island.
//   1 a wild hive, on the palm north of the tile (a: full)
//   2 a gorge, the tile is its deck (a: the rope bridge is built, else the posts and the rope for it)
//   3 a pool of the ebb on the Quiet Reef, in the list only while it lasts (a: searched today)
//   4 a salt pan (a: with salt). The pan itself is a thing of the map like any other (live.js)
const { sin, cos, min, max, atan2, hypot } = Math, TAU = 2 * Math.PI;
// Tiles from Robinson at which a thing is built and seen, at which the simple model does, and at which bees fly.
const SEEN = 44, CLOSE = 13, BEES = 11, HIVE = 1, GORGE = 2, POOL = 3, PAN = 4;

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
    const root = new T.Group(), spans = new Map(), shown = new Map(), height = (x, z) => max(.025, world.height(x, z));
    let places = [], told, here = [0, 0], seconds = 0, day = true;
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
        return simple => range(far = simple);
    };

    const makers = {
        [GORGE](x, z, built) {
            const { ground, ends } = spans.get(z * 180 + x), place = { ...ends, ground }, name = `${built ? 'bridge' : 'heads'} ${x}`, draw = (built ? ropeBridge : bridgeHeads)(place);
            const model = put(withShade(shape(name, draw), shape(name, draw, 2)));
            model.position.set(x * TILE, 0, z * TILE);
            return { model, finer: levels(model) };
        },
        // Beside the stem of the palm, on the side where he stands to reach it, its comb turned to him.
        [HIVE](x, z, full) {
            const heart = new T.Vector3();
            world.crown(x, z - 1, heart);
            const model = new T.Group(), turn = atan2(x * TILE - heart.x, z * TILE - heart.z) - .3, floor = height(heart.x / TILE, heart.z / TILE), stem = heart.y - .42;
            const up = min(.75, max(.26, stem - floor - 1.8 - HIGH)), draw = hive({ empty: !full, up }), name = `hive ${full} ${up.toFixed(2)}`;
            const body = put(withShade(shape(name, draw), shape(name, draw, 2)));
            model.position.set(heart.x + .60 * sin(turn + .9), stem - LOW - HIGH - up, heart.z + .60 * cos(turn + .9));
            model.rotation.y = turn;
            model.add(body);
            if (!full) return { model, finer: levels(body) };
            const bees = [1, -1].map(way => { const mesh = put(shape('swarm' + way, swarm(way), 1)); mesh.castShadow = false; model.add(mesh); return mesh; });
            return { model, finer: levels(body), animate(away) {
                bees.forEach((mesh, i) => {
                    mesh.visible = day && away < BEES;
                    mesh.rotation.y = ((i ? -1 : 1) * (seconds * (i ? 1.25 : .95) + .5 * sin(seconds * 1.7 + i))) % TAU;
                    mesh.position.y = LOW + HIGH * .5 + .10 * sin(seconds * 2.3 + i * 2) + .03 * sin(seconds * 7.1);
                });
            } };
        },
        [POOL](x, z, searched) {
            const model = put(poolShape(searched));
            model.castShadow = false;
            // Its foot is a hand's breadth deep in the sand, which is not quite level.
            const around = [0, 1, 2, 3, 4, 5].map(i => height(x + .36 * sin(i * TAU / 6), z + .36 * cos(i * TAU / 6))), low = min(...around), high = max(...around);
            model.position.set(x * TILE, max(low + .10, high - .05) - .06, z * TILE);
            model.rotation.y = (x * 1.9 + z * .7) % TAU;
            return { model, finer: simple => { model.geometry = poolShape(searched, simple ? 1 : 0); } };
        },
        // Just as the pan below it stands (live.js).
        [PAN](x, z) {
            const model = put(withShade(shape('salt', salt), shape('salt', salt, 2)));
            model.castShadow = false;
            model.position.set(x * TILE, height(x, z), z * TILE);
            model.rotation.y = sin(z * map.size + x) * .64;
            layOn(model, slopeAt(world.height, x, z, TILE));
            return { model, finer: levels(model) };
        },
    };
    // No grass grows through planks, pools and the stones at the ends of a bridge. homestead.js says so for its own places.
    const { bare } = world, own = new Map();
    let others = new Map();
    const clear = () => bare?.(new Map([...others, ...own]));
    world.bare = tiles => { others = tiles; clear(); };

    function tell(wave) {
        const count = own.size;
        places = wave.map(([kind, tile, a]) => ({ kind, tile, a, x: tile % 180, z: Math.floor(tile / 180), key: `${kind} ${tile} ${a}` })).filter(({ kind, a }) => makers[kind] && (kind !== PAN || a));
        for (const { kind, tile, a, x, z } of places) {
            if (kind === GORGE) {
                const ground = (u, v) => height(x + u / TILE, z + v / TILE);
                if (!spans.has(tile)) spans.set(tile, { x, z, ground, ends: banks(ground) });
                spans.get(tile).built = !!a;
                for (const i of [-1, 0, 1]) own.set(tile + i, 1);
            } else if (kind === POOL) own.set(tile, 1);
        }
        const now = new Set(places.map(place => place.key));
        for (const [key, { model }] of shown) if (!now.has(key)) { root.remove(model); shown.delete(key); }
        if (own.size !== count) clear();
    }

    return {
        root,
        /** @param {{x: number, z: number, hour: number, weather?: number, wave?: number[][]}} state */
        update({ x, z, hour, weather = 0, wave }) {
            if (wave) { const text = String(wave); if (text !== told) { told = text; tell(wave); } }
            here = [x, z];
            day = hour > 6.2 && hour < 18.6 && weather < 2;
            // One new thing in a picture: all at once would be felt.
            let busy = false;
            for (const place of places) {
                const away = hypot(place.x - x, place.z - z), near = away < SEEN;
                let thing = shown.get(place.key);
                if (near && !thing && !busy) {
                    busy = true;
                    shown.set(place.key, thing = { ...makers[place.kind](place.x, place.z, !!place.a), x: place.x, z: place.z });
                    root.add(thing.model);
                }
                if (!thing) continue;
                thing.model.visible = near;
                const simple = away > CLOSE;
                if (near && simple !== thing.simple) thing.finer(thing.simple = simple);
            }
        },
        animate(dt) {
            seconds += dt;
            for (const { x, z, model, animate } of shown.values()) if (animate && model.visible) animate(hypot(x - here[0], z - here[1]));
        },
        /** The height he stands at, in world units: that of the deck on a bridge he has built, else `ground`. */
        floorAt(x, z, ground) {
            for (const span of spans.values()) {
                const a = x - span.x * TILE, off = Math.abs(a);
                if (!span.built || off > HALF + .3 || Math.abs(z - span.z * TILE) > TILE / 2) continue;
                return ground + (deckAt(span.ends, max(-HALF, min(HALF, a))) - ground) * min(1, (HALF + .3 - off) / .3);
            }
            return ground;
        },
    };
}
