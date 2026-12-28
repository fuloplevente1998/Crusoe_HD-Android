import * as T from 'three';
import { BLOCKS, MOUTH } from './cave-plan.js';

// The light in the cave. The day comes in at the mouth, mushrooms and the pool shine by themselves, a lantern burns
// by the chest: worked out once for every point (`light`: day, mushrooms, flames). What he holds up, the beam
// from the hole in the roof and the sun on the sand at the mouth are worked out in the shader (cave-paint.js).
const { max, min, hypot, sqrt } = Math, { smoothstep } = T.MathUtils;
// x, y, z, how strong. The mushrooms and the pool; the lantern by the chest.
export const GLOWS = [[-2.6, .95, -14.6, 1.9], [-3.6, .5, -18.4, .9], [3.4, .25, -17.6, 2.6], [2.6, .4, -12.8, .35]];
export const FLAMES = [[1.25, .75, -30.75, 1.8]];
// Where the beam from the roof falls and where it comes from.
export const BEAM = { at: [BLOCKS[5][0], .3, BLOCKS[5][1] + .25], way: new T.Vector3(0, .955, -.297).normalize(), wide: 1.15 };

const shine = (list, x, y, z, n) => {
    let sum = 0;
    for (const [a, b, c, power] of list) {
        const u = a - x, v = b - y, w = c - z, d = u * u + v * v + w * w, r = sqrt(d + .02);
        if (d < 90) sum += power * (n ? .30 + .70 * max(0, (u * n.x + v * n.y + w * n.z) / r) : .8) / (1 + 1.1 * d);
    }
    return sum;
};
/** Day, mushrooms and flames at a point, each up to 8. Not mirrored. `n`: the way it faces, or nothing for something round. */
export function lightAt(out, x, y, z, n) {
    const u = -x, v = 1.4 - y, w = MOUTH + .4 - z, d = u * u + v * v + w * w, r = sqrt(d);
    // Around the first corner next to nothing of it is left.
    const seen = 1 - .93 * smoothstep(-z, 7.5, 13.5);
    out[0] = min(8, seen * 26 * (n ? .34 + .66 * max(0, (u * n.x + v * n.y + w * n.z) / r) : .75) / (9 + d * .55));
    // From the hole in the roof it spreads in the last chamber.
    const h = hypot(x - BEAM.at[0], z - BEAM.at[2] - 1);
    out[0] += .20 * smoothstep(-z, 22, 25.5) / (1 + .06 * h * h);
    out[1] = min(8, shine(GLOWS, x, y, z, n));
    out[2] = min(8, shine(FLAMES, x, y, z, n));
    return out;
}

// For the shaders, in the frame of the cave. `sky`: the light of this hour; `sun`: its way and its colour in there; `hand`: what he holds, and its power.
export const lit = {
    sky: { value: new T.Color(1, 1, 1) }, hand: { value: new T.Vector4() }, sunWay: { value: new T.Vector3(0, 1, 0) }, sunShine: { value: new T.Color() },
    root: { value: new T.Vector3() }, seconds: { value: 0 }, beam: { value: 1 },
};
