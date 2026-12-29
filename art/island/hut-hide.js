import { Vector3 } from 'three';
import { outward } from './hut-plan.js';
import { TILE } from './landscape.js';
import { isTree } from './plant-shapes.js';

// A room is larger than the hut or the tent looks from outside, so it stands where other things are.
// 1. The room and all that is in it take the first share of the depth buffer, the island the
//    rest: whatever of the ground or of a crown reaches in stays behind the walls, and is
//    only seen where an opening is.
// 2. What stands on its ground is left out, so that it throws no shadow in it.
// 3. What cannot be seen through any opening is not drawn at all.
const SHARE = .1;
export const nearShare = { value: 0 };
const nothing = () => {};

export function nearBuffer(gl) {
    // `room` is for the native engine (native.js), which has no such ranges.
    const near = Object.assign(() => gl.depthRange(0, SHARE), { room: true }), far = () => gl.depthRange(SHARE, 1), touched = new Map();
    return {
        // Everything drawable below `root` belongs to the room from now on.
        take(root) {
            root.traverse(o => {
                if (!(o.isMesh || o.isSprite) || o.onBeforeRender === near) return;
                touched.set(o, [Object.hasOwn(o, 'onBeforeRender') && o.onBeforeRender, Object.hasOwn(o, 'onAfterRender') && o.onAfterRender]);
                o.onBeforeRender = near;
                o.onAfterRender = far;
            });
        },
        begin() { nearShare.value = SHARE; far(); },
        end() {
            for (const [o, [before, after]] of touched) {
                if (before) o.onBeforeRender = before; else delete o.onBeforeRender;
                if (after) o.onAfterRender = after; else delete o.onAfterRender;
            }
            touched.clear();
            nearShare.value = 0;
            gl.depthRange(0, 1);
        },
    };
}

// Four planes from the eye through the edges of every opening.
// Behind a closed door and closed shutters nothing is seen.
function views({ openings, placeOf, beyond }, door) {
    const shut = openings.map(() => false);
    const planes = new Float64Array(openings.length * 12), eye = new Vector3(), a = new Vector3(), b = new Vector3(), n = new Vector3();
    const corner = openings.flatMap(o => [[-1, 0], [1, 0], [1, 1], [-1, 1]].map(([u, h]) => {
        const [x, , z] = placeOf(o), across = outward(o.wall)[0] !== 0;
        return new Vector3(across ? x : x + u * o.half, h ? o.high : o.low, across ? z + u * o.half : z);
    }));
    const centre = openings.map(o => new Vector3(...placeOf(o)));
    return {
        look(from, x, y, z) {
            eye.copy(from);
            // From outside of a wall that is left out she does not look through its openings.
            for (let i = 0; i < openings.length; i++) shut[i] = (openings[i].door ? door.shut : door.windows) || beyond(openings[i].wall, eye.x - x, eye.y - y, eye.z - z) > .02;
            for (let i = 0; i < openings.length; i++) for (let k = 0; k < 4; k++) {
                a.copy(corner[i * 4 + k]).sub(eye); a.x += x; a.y += y; a.z += z;
                b.copy(corner[i * 4 + (k + 1) % 4]).sub(eye); b.x += x; b.y += y; b.z += z;
                n.crossVectors(a, b).normalize();
                b.copy(centre[i]).sub(eye); b.x += x; b.y += y; b.z += z;
                if (n.dot(b) < 0) n.negate();
                planes[i * 12 + k * 3] = n.x; planes[i * 12 + k * 3 + 1] = n.y; planes[i * 12 + k * 3 + 2] = n.z;
            }
        },
        /** Of the openings that show something: twelve numbers each. */
        open: () => openings.flatMap((_, i) => shut[i] ? [] : [...planes.subarray(i * 12, i * 12 + 12)]),
        unseen(x, y, z, r) {
            x -= eye.x; y -= eye.y; z -= eye.z;
            next: for (let i = 0; i < planes.length; i += 12) {
                if (shut[i / 12]) continue;
                for (let k = i; k < i + 12; k += 3) if (planes[k] * x + planes[k + 1] * y + planes[k + 2] * z < -r) continue next;
                return false;
            }
            return true;
        },
    };
}

// How far a plant reaches from its foot, for a scale of 1.
const wide = { rock: 1.35, bamboo: 1.9, fern: 1, fronds: 1, monstera: 1, southChest: 1, giantLog: 1.6, log: 1.2 };
export function hiding(world, plan) {
    // The plants are chosen again only after some movement, single things in every frame.
    const door = { shut: false, windows: false }, plants = views(plan, door), things = views(plan, door), hidden = new Map(), p = new Vector3(), centre = new Vector3(), crown = new Vector3();
    let x = 0, y = 0, z = 0;
    const away = (px, pz) => Math.hypot(Math.max(0, Math.abs(px - x) - plan.reachX - .3), Math.max(0, Math.abs(pz - z - (plan.midZ ?? 0)) - plan.reachZ - .3));
    const room = {
        // From above, on the way to the map view, everything is seen.
        travel: .3, above: false,
        look(eye) { plants.look(eye, x, y, z); },
        unseen: (a, b, c, r) => !room.above && plants.unseen(a, b, c, r + .3),
        blocked(name, item, scale) {
            const far = away(item.x * TILE, item.z * TILE);
            if (far > 9) return false;
            if (name === 'southPalm' && world.crown) {
                const size = world.crown(item.x, item.z, crown);
                return far < .7 || away(crown.x, crown.z) < 3.3 * size;
            }
            if (isTree(name)) return far < 2.7 * scale;
            return far < (wide[name] ?? .6) * scale;
        },
    };
    function look(o) {
        if (o.isMesh || o.isSprite) {
            const { geometry } = o;
            if (!geometry.boundingSphere) geometry.computeBoundingSphere();
            const e = o.matrixWorld.elements, size = Math.sqrt(Math.max(e[0] ** 2 + e[1] ** 2 + e[2] ** 2, e[4] ** 2 + e[5] ** 2 + e[6] ** 2, e[8] ** 2 + e[9] ** 2 + e[10] ** 2));
            centre.copy(geometry.boundingSphere.center).applyMatrix4(o.matrixWorld);
            const r = geometry.boundingSphere.radius * size;
            // Many of one kind, spread out: only its middle is known.
            const gone = o.isInstancedMesh ? away(e[12], e[14]) === 0 && e[12] !== 0
                : Math.hypot(away(centre.x, centre.z), Math.max(0, centre.y - y - plan.ridge)) < r * .72 || !room.above && things.unseen(centre.x, centre.y, centre.z, r + .6);
            if (gone) {
                if (o.layers.mask) { hidden.set(o, o.layers.mask); o.layers.mask = 0; }
            } else if (hidden.has(o)) { o.layers.mask = hidden.get(o); hidden.delete(o); }
        }
        for (const child of o.children) if (child.visible && !child.userData.company) look(child);
    }
    return {
        enter(at) { x = at.x; y = at.y; z = at.z; things.look(p.set(x, y + 2, z), x, y, z); plants.look(p, x, y, z); room.above = false; world.indoors?.(room); },
        close(shut, windows = false) { if (shut !== door.shut || windows !== door.windows) { door.shut = shut; door.windows = windows; world.indoors?.(room); } },
        // With the camera where it is in this frame.
        update(eye, above = false) {
            if (above !== room.above) { room.above = above; world.indoors?.(room); }
            things.look(eye, x, y, z);
            for (const child of world.root.children)
                if (child !== world.ground && child.renderOrder !== 4 && child.visible && !world.plants?.has(child)) look(child);
        },
        leave() {
            for (const [o, mask] of hidden) o.layers.mask = mask;
            hidden.clear();
            world.indoors?.(null);
        },
        hidden, room, planes: things.open,
    };
}
