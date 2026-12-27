import * as T from 'three';
import { TILE } from './landscape.js';
import { DOT, RING } from './marks.js';

// The way to a goal of the Journal: glowing dots a little above the ground, with a wave of light
// that runs to the goal, and a ring around the goal itself. Trail.java finds the way and tells it
// only when it changes; the dots are signs (marks.js), so they are part of its one draw call and
// shine through the plants, in the native engine too.
export const most = 34;
const light = 0xffe08c, gold = 0xffd27a;
const { clamp, smoothstep } = T.MathUtils;

export function waymarks(mark) {
    // x, y, z of every dot; the heights are looked up once for a new way.
    const at = new Float32Array(3 * most), goal = new T.Vector3(), spot = new T.Vector3(), eye = new T.Vector3(), way = new T.Vector3();
    let count = 0, shown = false, ends = false;
    const put = (map, world, x, z, out, i) => {
        out[i] = x * TILE;
        out[i + 1] = (map.cell(x, z)?.[4] ? .43 : Math.max(0, world.height(x, z))) + .16;
        out[i + 2] = z * TILE;
    };
    return {
        /** `told` is [goal x, goal z, x, z, x, z ...] in tiles, [] for none, and left out while nothing changes. */
        update(told, map, world) {
            if (!told) return;
            shown = told.length > 2;
            count = shown ? Math.min(most, told.length / 2 - 1) : 0;
            if (!shown) return;
            for (let i = 0; i < count; i++) put(map, world, told[2 * i + 2], told[2 * i + 3], at, 3 * i);
            const middle = [0, 0, 0];
            put(map, world, told[0], told[1], middle, 0);
            goal.fromArray(middle);
            // Its last dot lies beside the goal: the ring belongs to the picture.
            ends = count > 0 && Math.hypot(goal.x - at[3 * count - 3], goal.z - at[3 * count - 1]) < 1.6 * TILE;
        },
        get shown() { return shown; },
        /** The dots of this picture. `feet` is where he stands: none shines through his body. */
        draw(seconds, camera, feet) {
            if (!shown) return;
            eye.copy(camera.position);
            for (let i = 0; i < count; i++) {
                spot.fromArray(at, 3 * i);
                const near = smoothstep(Math.hypot(spot.x - feet.x, spot.z - feet.z), .5 * TILE, 1.1 * TILE);
                const away = ends ? 1 : clamp((count - i) / 7, 0, 1);
                // How far the line of sight passes his middle, if he stands before the dot.
                way.subVectors(spot, eye);
                const long = way.length(), before = ((feet.x - eye.x) * way.x + (feet.y + 1.1 - eye.y) * way.y + (feet.z - eye.z) * way.z) / long;
                let clear = 1;
                if (before < long) {
                    way.multiplyScalar(before / long).add(eye);
                    const side = Math.hypot(way.x - feet.x, way.z - feet.z), up = Math.max(0, Math.abs(way.y - feet.y - 1.1) - .8);
                    clear = smoothstep(Math.hypot(side, up), .36, .66);
                }
                const wave = .5 + .5 * Math.sin(i * .75 - seconds * 4.2), glow = near * away * clear;
                if (glow > .02) mark.add(DOT, spot, .19 + .08 * wave, light, 1, glow * (.55 + .45 * wave));
            }
            if (ends) mark.add(RING, spot.copy(goal).setY(goal.y + .45), .95 + .06 * Math.sin(seconds * 4.2), gold, 1, .9);
        },
    };
}
