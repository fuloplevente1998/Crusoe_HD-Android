import { MathUtils, Vector3 } from 'three';
import { rockAt } from './cave-plan.js';

// The camera in the cave: behind Robinson as outside, as far as the rock lets her, and nearer to the sand. Where it does
// not let her go far enough she stands in it, as behind a wall of the hut: what lies between her and him is left out then.
const { sin, cos, min, max } = Math, { damp, lerp, clamp, degToRad } = MathUtils;
const HEAD = 1.62, CLEAR = .42;
/** Nearer to him she never comes. */
export const NEAREST = 2.9;
/** How far she can go from his head along a way before the rock (or one of `posts`: x, z, radius) is in it. Below a low
 *  roof she stoops: `out` gets the height she is at then. */
export function wayBack(x, y, z, dx, dy, dz, want, posts = [], out = {}) {
    let b = y;
    out.y = y;
    for (let d = .2; d <= want; d += .1) {
        const a = x + dx * d, c = z + dz * d;
        b = min(y + dy * d, b + .1);
        while (b > 1.05 && rockAt(a, b, c) > -CLEAR) b -= .06;
        if (rockAt(a, b, c) > -CLEAR || posts.some(([px, pz, r]) => (a - px) ** 2 + (c - pz) ** 2 < (r + .22) ** 2)) return d - .1;
        out.y = b;
    }
    return want;
}
export function caveCamera() {
    let back = 0, high = 0, into = 0, sudden = true;
    const place = new Vector3(), out = {}, low = {};
    return {
        cut() { sudden = true; },
        /** How far from her eye everything of the cave is left out. */
        get gap() { return into * max(0, back - .25); },
        /** `feet` in the frame of the cave; `flip` is -1 in a mirror image. */
        update(camera, root, feet, { yaw, lift, zoom }, flip, posts, dt) {
            const portrait = camera.aspect < 1, up = clamp(lift / 1.7, 0, 1), near = clamp(zoom, 0, 1.2);
            const rise = degToRad(lerp(5, 30, up)), want = (portrait ? 5.0 : 4.6) * lerp(.55, 1, near);
            const dx = sin(yaw) * cos(rise), dy = sin(rise), dz = cos(yaw) * cos(rise), y = feet.y + HEAD;
            // Also a little to both sides, so that she does not cut a corner of the rock while he turns.
            let limit = want;
            for (const turn of [0, -.14, .14]) {
                const far = wayBack(flip * feet.x, y, feet.z, flip * sin(yaw + turn) * cos(rise), dy, cos(yaw + turn) * cos(rise), want, posts, turn ? low : out);
                limit = min(limit, turn ? far + .5 : far);
            }
            // Too near: through the rock and what stands before it, with nothing to stoop for.
            const least = min(want, NEAREST), rock = limit < least - .02;
            if (rock) { limit = least; out.y = y + dy * least; }
            into = sudden ? Number(rock) : damp(into, Number(rock), rock ? 14 : 5, dt);
            if (into < .01) into = 0;
            back = sudden ? limit : min(back > limit + .6 ? limit + .6 : back, damp(back, limit, limit < back ? 9 : 2.4, dt));
            // As high as she would be there, or as the roof lets her.
            const at = min(y + dy * back, back < limit - .3 ? 9 : out.y);
            high = sudden ? at : damp(high, at, 7, dt);
            sudden = false;
            place.set(feet.x + dx * back, high, feet.z + dz * back).add(root);
            camera.position.copy(place);
            // He stands in the lower half of the picture, the roof is in it too.
            camera.rotation.set(-(rise * .62 - degToRad(portrait ? 1.5 : 1)), yaw, 0, 'YXZ');
            camera.fov = portrait ? 70 : 54;
            camera.updateProjectionMatrix();
            camera.updateMatrixWorld();
            return max(0, back);
        },
    };
}
