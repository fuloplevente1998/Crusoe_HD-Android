import { fridayReady } from './friday-figure.js';
import { darkness } from './friday-place.js';
import { decor, decorShape, shownOf } from './hut-decor.js';
import { shine, shoreShape, washedUp } from './canoe.js';
import { raftMate } from './raft-mate.js';
import { seaLife } from './sea-life.js';
import { nest, night, turtle, turtleShape } from './sea-turtle.js';

// The living sea and the shore: the turtle and her nest, what the tide leaves, Friday's
// canoe and Friday on the raft, what shows of the furnished hut, and what swims around the
// raft. homestead.js builds and drops them, one new thing in a frame.
export const TURTLE = 8, NEST = 9, BOTTLE = 10, PADDLE = 11, CANOE = 12, DECOR = 13, FLOTSAM = 14;
// Tiles from Robinson at which they show; small things go out of sight sooner.
export const reach = { [TURTLE]: 30, [NEST]: 22, [BOTTLE]: 20, [PADDLE]: 20, [DECOR]: 30, [FLOTSAM]: 24 };

export function livingSea(map, world, hero, tools) {
    const { root, levels } = tools, swimming = seaLife(world, root), built = new Set();
    const aboard = { x: 0, z: 0, face: 0, raftArt: 0 };
    let mate = null;
    // The model in one frame, its place in the world in the next.
    const ready = (key, make) => { if (built.has(key)) return true; built.add(key); make(); return false; };
    return {
        build: {
            [TURTLE]: ([, tile, way]) => ready('turtle', turtleShape) && turtle(world, tools, tile, way),
            [NEST]: ([, tile, stage, way]) => nest(world, tools, tile, stage, way),
            [BOTTLE]: ([, tile]) => washedUp(tools, 'bottle', tile),
            [PADDLE]: ([, tile]) => washedUp(tools, 'paddle', tile),
            [FLOTSAM]: ([, tile, kind]) => { const name = 'flotsam' + kind; return ready(name, () => shoreShape(name)) && washedUp(tools, name, tile); },
            [CANOE]: ([, tile, fixed, way]) => { const name = 'canoe' + (fixed ? 1 : 0); return ready(name, () => shoreShape(name)) && washedUp(tools, name, tile, way); },
            [DECOR]: ([, tile, bits, look]) => ready('decor' + shownOf(bits, look), () => shownOf(bits, look) && decorShape(shownOf(bits, look))) && decor(world, map, tools, tile, bits, night, look),
        },
        // Tiles without wild plants.
        bare(kind, tile, a, b, clear) {
            // Around his hut the ground is trodden, as far as nothing grows there that is in the way (HutWalls.java).
            if (kind === DECOR) {
                for (let z = -1; z <= 1; z++) for (let x = -1; x <= 1; x++) { const cell = map.cell(tile % 180 + x, Math.floor(tile / 180) + z); if (cell && !cell[1] && !cell[2]) clear(tile + x + 180 * z); }
                return;
            }
            if (!(kind >= TURTLE && kind <= CANOE || kind === FLOTSAM)) return;
            clear(tile);
            if (kind !== NEST && kind !== CANOE) return;
            const x = Math.round(Math.cos(b * Math.PI / 4)), z = Math.round(Math.sin(b * Math.PI / 4));
            clear(tile + x + 180 * z);
            clear(kind === CANOE ? tile - x - 180 * z : tile + 2 * x + 360 * z);
        },
        update(next) {
            night.value = darkness(next.hour ?? 12);
            swimming.update(next);
            const sits = !!(next.afloat && next.mate);
            if (sits) { aboard.x = next.x; aboard.z = next.z; aboard.face = next.face ?? 0; aboard.raftArt = next.raftArt; }
            if (sits && !mate && fridayReady()) {
                mate = raftMate(world, hero);
                mate.finer = levels(mate.mesh);
                root.add(mate.model);
            } else if (!sits && mate) {
                root.remove(mate.model);
                mate.dispose();
                mate = null;
            }
        },
        animate(dt) {
            shine(dt, night.value);
            swimming.animate(dt);
            mate?.animate(dt, aboard);
        },
    };
}
