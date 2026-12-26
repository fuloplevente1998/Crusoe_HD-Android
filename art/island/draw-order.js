import { BufferAttribute, BufferGeometry, Vector3 } from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';

// Two savings that leave every pixel as it was. Near things are drawn before
// the ground, the sea and the sky behind them, so the costly shaders of those
// skip the hidden pixels. And the shadow map only receives the plants and
// rocks whose shadow can land inside it.
export const order = { near: 1, far: 2, ground: 3, sea: 4, sky: 5 };

const up = new Vector3(0, 1, 0), light = new Vector3(), across = new Vector3(), along = new Vector3(), target = new Vector3();
// The plants are sorted again after this much movement (follow the margins below).
export const lightTravel = 1, lightTurn = .02;

// Describes the sun's square view for one refresh of the plants.
export function shadowZone() {
    let reach = 0, open = true;
    const zone = {
        // The share of its margin the view has used up: from 1 on the casters are selected again.
        used(sun) {
            if (!sun) return open ? 0 : Infinity;
            if (open) return Infinity;
            zone.step.subVectors(sun.position, sun.target.position).normalize();
            return Math.max(target.distanceTo(sun.target.position) / lightTravel, zone.step.angleTo(light) / lightTurn);
        },
        step: new Vector3(),
        aim(sun) {
            open = !sun;
            if (open) return;
            target.copy(sun.target.position);
            light.subVectors(sun.position, target).normalize();
            across.crossVectors(up, light);
            // Straight overhead the square may turn: keep everything.
            if (across.lengthSq() < 1e-6) { open = true; return; }
            across.normalize();
            along.crossVectors(light, across);
            reach = sun.shadow.camera.right;
        },
        // `centre` and `radius` bound a caster at rest: leave room for the wind
        // and for the light and the castaway to move until the next refresh.
        holds(centre, radius) {
            if (open) return true;
            const x = centre.x - target.x, y = centre.y - target.y, z = centre.z - target.z;
            const depth = Math.abs(x * light.x + y * light.y + z * light.z);
            const room = reach + radius + .6 + lightTravel + lightTurn * (depth + reach);
            return Math.abs(x * across.x + y * across.y + z * across.z) < room
                && Math.abs(x * along.x + y * along.y + z * along.z) < room;
        },
    };
    return zone;
}

// The full model with a simpler one behind it in the same buffers. The camera
// draws the first part, the sun the second: a texel of the shadow map is wider
// than the detail that is left out.
const paired = new WeakMap();
export function withShade(full, simple) {
    if (!full.index || !simple.index) return full;
    if (!paired.has(full)) {
        // The two parts need the same attributes. What only one has does not matter to a shadow.
        const other = new BufferGeometry().setIndex(simple.index);
        for (const [name, { array, itemSize, normalized }] of Object.entries(full.attributes))
            other.setAttribute(name, simple.attributes[name] ?? new BufferAttribute(new array.constructor(simple.attributes.position.count * itemSize), itemSize, normalized));
        Object.assign(other, { morphAttributes: simple.morphAttributes, morphTargetsRelative: simple.morphTargetsRelative });
        const both = mergeGeometries([full, other]);
        if (!both) return full;
        both.setDrawRange(0, full.index.count);
        both.userData.shade = simple.index.count;
        both.boundingSphere = full.boundingSphere;
        // Merging drops this, and then an animal swells and shrinks as it breathes.
        both.morphTargetsRelative = full.morphTargetsRelative;
        paired.set(full, both);
    }
    return paired.get(full);
}

// The same for one thing that stands alone.
export function castSimple(mesh, full, simple) {
    const both = withShade(full, simple), range = shadow => {
        const { geometry } = mesh, { shade } = geometry.userData;
        if (!shade) return;
        const own = geometry.index.count - shade;
        geometry.setDrawRange(shadow ? own : 0, shadow ? shade : own);
    };
    mesh.onBeforeShadow = () => range(true);
    mesh.onAfterShadow = () => range(false);
    return both;
}

// The casters lead the instance list, so the shadow pass draws a shorter one.
export function castFirst(mesh) {
    const { geometry } = mesh, { shade } = geometry.userData, full = geometry.drawRange.count;
    let all = 0;
    mesh.userData.casters = 0;
    mesh.onBeforeShadow = () => {
        all = mesh.count;
        mesh.count = mesh.userData.casters;
        if (shade) geometry.setDrawRange(full, shade);
    };
    mesh.onAfterShadow = () => {
        mesh.count = all;
        if (shade) geometry.setDrawRange(0, full);
    };
}

// Puts the casters first, and in each half the near ones before the far ones. A step of
// depth is as fine as hidden surfaces need. Thousands of plants pass here while the
// camera turns, so this counts instead of comparing, and allocates nothing.
const STEPS = 512, WIDE = 3, counts = new Uint32Array(2 * STEPS + 1), spare = [];
const slot = (item, by) => (item.casts === by ? 0 : STEPS) + Math.min(STEPS - 1, item.depth * WIDE | 0);
// `by` tells the lists apart: a plant that shows in two models casts one shadow.
export function nearOrder(list, by = true) {
    const { length } = list;
    counts.fill(0);
    for (let i = 0; i < length; i++) counts[slot(spare[i] = list[i], by) + 1]++;
    for (let i = 1; i < counts.length; i++) counts[i] += counts[i - 1];
    for (let i = 0; i < length; i++) list[counts[slot(spare[i], by)]++] = spare[i];
}
