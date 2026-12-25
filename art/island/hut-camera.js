import { MathUtils, Vector3 } from 'three';
import { followCamera } from './follow.js';
import { HALF_X, HALF_Z, middle, openings, outward, placeOf, WALL } from './hut-plan.js';

// The camera inside the hut: behind Robinson as outside, but never through a wall, a shelf or
// the lantern. Where he stands before a window and she looks at it too, she goes past him to
// the sill, so the island fills the picture.
const { sin, cos, min, max, abs, hypot } = Math, { damp, lerp, smoothstep, clamp, degToRad } = MathUtils;
const EDGE = .44, EYE = 1.74;

// The opening he stands at, when the camera looks out of it (`fx`, `fz` is where she looks).
export function outlook(x, z, fx, fz, wide = .72) {
    return openings.find(o => {
        const [ox, oz] = outward(o.wall), gap = ox ? HALF_X - ox * x : HALF_Z - oz * z;
        return gap < 1.36 && abs((ox ? z : x) - o.along) < .60 && ox * fx + oz * fz > wide;
    });
}
// How far she can go back from him: `blocks` are tall things, [x, z, half width, half depth].
export function roomBehind(x, z, sx, cz, want, blocks) {
    let far = want;
    if (sx) far = min(far, ((sx > 0 ? HALF_X - EDGE : -HALF_X + EDGE) - x) / sx);
    if (cz) far = min(far, ((cz > 0 ? HALF_Z - EDGE : -HALF_Z + EDGE) - z) / cz);
    far = max(.05, far);
    for (let d = .3; d < far; d += .08) {
        const px = x + sx * d, pz = z + cz * d;
        for (const [bx, bz, hx, hz] of blocks) if (abs(px - bx) < hx + .24 && abs(pz - bz) < hz + .24) return max(.05, d - .08);
    }
    return far;
}

export function roomCamera() {
    let back = 0, side = 1, aside = 0, peek = 0, still = 0, at = null, sudden = true;
    const place = new Vector3(), sill = new Vector3();
    return {
        cut() { sudden = true; peek = still = 0; at = null; },
        get peek() { return peek; },
        // `feet` are Robinson's in the frame of the room, `root` the middle of its floor.
        update(camera, root, feet, focus, { yaw, tilt, viewRows, lift, zoom, head }, { moving, held, blocks, lamp }, dt) {
            const portrait = camera.aspect < 1, sx = sin(yaw), cz = cos(yaw), high = clamp(lift / 1.7, 0, 1);
            const rise = degToRad(lerp(2.5, 25, high)), want = (portrait ? 4.4 : 4.3) * lerp(.62, 1, clamp(zoom, 0, 1.2));
            const level = cos(rise), free = roomBehind(feet.x, feet.z, sx, cz, want * level, blocks);
            // She does not stop right behind the hanging lantern either, but before it.
            let rest = free;
            if (lamp) {
                const lx = lamp[0] - feet.x, lz = lamp[1] - feet.z, before = lx * sx + lz * cz - .34;
                if (abs(lx * cz - lz * sx) < .55 && before > 1.6 && before < free && free - before < 1.75) rest = before;
            }
            // In at once where a wall is, else slowly.
            back = sudden ? rest : min(free, damp(back, rest, 3.2, dt));
            const tight = 1 - smoothstep(back, 1.3, 2.9);
            // With little room behind him, or with something in his hands, she looks past his shoulder.
            const past = max(tight * (portrait ? .47 : .84), held ? portrait ? .46 : .80 : 0), room = way => min(way * cz > 0 ? (HALF_X - EDGE - feet.x) / abs(cz) : (HALF_X - EDGE + feet.x) / max(1e-3, abs(cz)), way * sx < 0 ? (HALF_Z - EDGE - feet.z) / max(1e-3, abs(sx)) : (HALF_Z - EDGE + feet.z) / max(1e-3, abs(sx)));
            if (room(side) < .85 && room(-side) > room(side) + .2) side = -side;
            const goal = side * min(past, max(0, room(side)));
            aside = sudden ? goal : damp(aside, goal, 3.5, dt);
            let y = min(WALL - .22, EYE + back * Math.tan(rise) + .50 * tight + (held ? .30 : 0)), x = feet.x + sx * back + cz * aside, z = feet.z + cz * back - sx * aside;
            // Along a wall she keeps away from it, so it does not fill half of the picture.
            const besideX = HALF_X - lerp(1.15, EDGE, abs(sx)), besideZ = HALF_Z - lerp(1.15, EDGE, abs(cz));
            x = clamp(x, -besideX, besideX); z = clamp(z, -besideZ, besideZ);
            // Under or beside the hanging lantern she ducks.
            if (lamp) { const near = 1 - smoothstep(hypot(x - lamp[0], z - lamp[1]), .30, .85); y = lerp(y, min(y, 2.0), near); }
            let pitch = rise * .80 + degToRad(3.5 + 9 * tight + (held ? 5 : 0));

            still = moving || held ? 0 : still + dt;
            const seen = held ? undefined : outlook(feet.x, feet.z, -sx, -cz, at ? .55 : .74);
            if (seen && still > (sudden ? -1 : .25)) at = seen; else if (moving || !seen) { if (peek < .02) at = null; }
            const wanted = at && at === seen && !moving ? 1 : 0;
            peek = sudden ? wanted : damp(peek, wanted, wanted ? 3.4 : 5.5, dt);
            if (peek < .002) peek = 0;
            if (at && peek) {
                const [ox, oz] = outward(at.wall), door = at.low === 0, share = smoothstep(peek, 0, 1);
                sill.set(...placeOf(at)).setY(1.80 + .25 * high);
                // She leans a little to the side she looks to.
                const gap = door ? .05 : .04;
                sill.x -= ox * gap; sill.z -= oz * gap;
                x = lerp(x, sill.x, share); y = lerp(y, sill.y, share); z = lerp(z, sill.z, share);
                pitch = lerp(pitch, degToRad(2) + rise * .7, share);
            }
            sudden = false;
            place.set(x, y, z).add(root);
            let fov = portrait ? 74 + 9 * tight : 56, turn = -pitch;
            const share = smoothstep(tilt, 0, 1);
            if (tilt < 1) {
                // On the way to the map view, up through the roof.
                followCamera(camera, focus, yaw, tilt, viewRows, lift, zoom, head);
                place.lerpVectors(camera.position, place, share);
                fov = lerp(camera.fov, fov, share);
                turn = lerp(camera.rotation.x, turn, share);
            }
            const shift = camera.projectionMatrix.elements[9];
            camera.position.copy(place);
            camera.rotation.set(turn, yaw, 0, 'YXZ');
            camera.fov = fov;
            camera.updateProjectionMatrix();
            // Robinson stands a little to the left, the room is seen past him.
            const P = camera.projectionMatrix.elements;
            P[8] = (portrait ? .20 : .28) * share * (1 - peek) * clamp(1 - abs(aside) * 1.1, 0, 1) * (aside < -.05 ? -1 : 1);
            P[9] = tilt < 1 ? lerp(shift, 0, share) : 0;
            camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert();
            camera.updateMatrixWorld();
        },
    };
}
// The tall things among the furniture.
export function obstacles(things, SHELF) {
    return things.filter(([thing]) => thing === SHELF).map(([, col, row, way]) => {
        const [x, z] = middle(col, row), [ox, oz] = outward(way);
        return [x + ox * .34, z + oz * .34, ox ? .21 : .58, ox ? .58 : .21];
    });
}
