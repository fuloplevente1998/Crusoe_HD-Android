import { MathUtils, Vector3 } from 'three';
import { followCamera } from './follow.js';
import { hut, outward } from './hut-plan.js';

// The camera in the hut and in the tent: behind Robinson as outside, but never with a shelf or
// the lantern before it. It may stand outside of a wall, which is left out then, as long as
// nothing but the room is in the picture. Where he stands before an opening and she looks at it
// too, she goes past him to the sill, so the island fills the picture.
const { sin, cos, tan, min, max, abs, hypot } = Math, { damp, lerp, smoothstep, clamp, degToRad } = MathUtils;
const EDGE = .42, EYE = 1.74;

// The opening he stands at, when the camera looks out of it (`fx`, `fz` is where she looks).
export function outlook(x, z, fx, fz, wide = .72, plan = hut) {
    return plan.openings.find(o => {
        const [ox, oz] = outward(o.wall), gap = ox ? plan.halfX - ox * x : plan.halfZ - oz * z;
        return gap < 1.36 && abs((ox ? z : x) - o.along) < .60 && ox * fx + oz * fz > wide;
    });
}
// How far she can go back from him: `blocks` are tall things, [x, z, half width, half depth].
export function roomBehind(x, z, sx, cz, want, blocks) {
    for (let d = .3; d < want; d += .08) {
        const px = x + sx * d, pz = z + cz * d;
        for (const [bx, bz, hx, hz] of blocks) if (abs(px - bx) < hx + .24 && abs(pz - bz) < hz + .24) return max(.05, d - .08);
    }
    return want;
}
// Which walls she is so close to, or so far outside of, that they cannot stay.
export function passed(plan, x, y, z, out) {
    for (let wall = 0; wall < 4; wall++) out[wall] = plan.beyond(wall, x, y, z) > -EDGE;
    return out;
}
// Whether the whole picture from there is filled by the room without the walls she has passed.
// `right` and `up` are the slopes of the edges of the picture: [least, most]. The cloth
// of the tent is one-sided: what she looks at is there from wherever she stands.
const gone = [false, false, false, false], ways = new Float64Array(8 * 16);
// First how the edges of the picture lie to every face of the room, then from as many places as wanted.
export function aim(plan, yaw, pitch, right, up) {
    const s = sin(yaw), c = cos(yaw), sp = sin(pitch), cp = cos(pitch), { faces } = plan;
    for (let i = 0, at = 0; i < 9; i++) {
        if (i === 4) continue;
        const a = lerp(right[0], right[1], (i % 3) / 2), b = lerp(up[0], up[1], Math.floor(i / 3) / 2);
        // Out of the frame of the camera: x to the right, y up, looking along -z.
        const dy = b * cp - sp, ahead = -cp - b * sp, dx = a * c + ahead * s, dz = -a * s + ahead * c;
        for (let k = 0; k < 16; k++, at++) if (k < faces.length) ways[at] = faces[k][0] * dx + faces[k][1] * dy + faces[k][2] * dz;
    }
}
const gaps = new Float64Array(16);
export function filled(plan, x, y, z) {
    passed(plan, x, y, z, gone);
    if (!gone[0] && !gone[1] && !gone[2] && !gone[3]) return true;
    const { faces, tent } = plan, n = faces.length, less = tent ? .15 : 0, least = tent ? .6 : .12; // The cloth sags by up to .13.
    for (let k = 0; k < n; k++) { const f = faces[k]; gaps[k] = f[3] - less - f[0] * x - f[1] * y - f[2] * z; }
    for (let i = 0; i < 128; i += 16) {
        let into = 0, out = Infinity, wall = -1;
        for (let k = 0; k < n; k++) {
            const way = ways[i + k], gap = gaps[k];
            if (abs(way) < 1e-9) { if (gap < 0) return false; continue; }
            if (way < 0) into = max(into, gap / way); else if (gap / way < out) { out = gap / way; wall = faces[k][4]; }
        }
        if (into + least >= out || !tent && gone[wall]) return false;
    }
    return true;
}

export function roomCamera() {
    let back = 0, side = 1, aside = 0, near = 1, before = 0, ahead = 0, way = 1, peek = 0, still = 0, at = null, sudden = true;
    const place = new Vector3(), sill = new Vector3(), right = [0, 0], up = [0, 0], out = [false, false, false, false];
    return {
        // The walls that are left out of the picture now.
        out,
        cut() { sudden = true; peek = still = 0; at = null; },
        get peek() { return peek; },
        // `feet` are Robinson's in the frame of the room, `root` the middle of its floor.
        update(camera, root, feet, focus, { yaw, tilt, viewRows, lift, zoom, head }, { moving, held, blocks, lamp, plan = hut }, dt) {
            const portrait = camera.aspect < 1, sx = sin(yaw), cz = cos(yaw), high = clamp(lift / 1.7, 0, 1), { halfX, halfZ } = plan;
            const rise = degToRad(lerp(2.5, 25, high)), want = plan.far[portrait ? 0 : 1] * lerp(.62, 1, clamp(zoom, 0, 1.2));
            const ceiling = plan.top - .22, height = d => min(ceiling, EYE + d * tan(rise) + (held ? .30 : 0));
            // Along a wall she keeps away from it, so it does not fill half of the picture.
            const beside = plan.beside[portrait ? 0 : 1], keepX = halfX - beside * cz * cz, keepZ = halfZ - beside * sx * sx;
            const fromX = clamp(feet.x, -keepX, keepX), fromZ = clamp(feet.z, -keepZ, keepZ);
            const askew = abs(2 * sx * cz), wide = portrait ? 74 : 56 + (plan.tent ? 12 * askew : 0), shift = portrait ? .10 : .28, slant = rise * .80 + degToRad(3.5 + (held ? 5 : 0) + (plan.tent ? portrait ? 9 * askew : 4 : 0));
            up[1] = tan(degToRad(wide / 2)); up[0] = -up[1];
            right[0] = up[1] * camera.aspect * (shift - 1.03); right[1] = up[1] * camera.aspect * (shift + 1.03);
            const reach = (angle, step, least) => {
                const s = sin(angle), c = cos(angle), free = roomBehind(fromX, fromZ, s, c, want * cos(rise), blocks);
                const fits = d => filled(plan, fromX + s * d, height(d), fromZ + c * d);
                aim(plan, angle, slant, right, up);
                let far = 0;
                while (far < free && fits(min(free, far + step))) far = min(free, far + step);
                if (far < free) while ((step /= 2) > least) if (fits(far + step)) far += step;
                return far;
            };
            const limit = reach(yaw, .12, .004);
            // While she turns she sees to it in time that there will be less room.
            const turning = sudden ? 0 : Math.atan2(sin(yaw - before), cos(yaw - before));
            before = yaw;
            ahead = max(0, ahead - dt);
            if (abs(turning) > .002) { ahead = .3; way = Math.sign(turning); }
            const soon = ahead ? min(reach(yaw + way * .14, .3, .07), reach(yaw + way * .30, .3, .07), reach(yaw + way * .48, .3, .07)) : limit;
            // She does not stop right behind the hanging lantern either, but before it.
            let rest = min(limit, soon);
            if (lamp) {
                const lx = lamp[0] - fromX, lz = lamp[1] - fromZ, front = lx * sx + lz * cz - .34;
                if (abs(lx * cz - lz * sx) < .55 && front > 1.6 && front < rest && rest - front < 1.75) rest = front;
            }
            // In at once where something is in the way, else slowly.
            back = sudden ? rest : min(limit, damp(back, rest, rest < back ? 7 : 2.6, dt));
            const tight = 1 - smoothstep(back, 1.3, 2.7);
            // With little room behind him, or with something in his hands, she looks past his shoulder.
            const past = max(tight * (portrait ? .47 : .84), held ? portrait ? .34 : .80 : 0), room = to => min(to * cz > 0 ? (halfX - EDGE - fromX) / abs(cz) : (halfX - EDGE + fromX) / max(1e-3, abs(cz)), to * sx < 0 ? (halfZ - EDGE - fromZ) / max(1e-3, abs(sx)) : (halfZ - EDGE + fromZ) / max(1e-3, abs(sx)));
            if (room(side) < .85 && room(-side) > room(side) + .2) side = -side;
            const goal = side * min(past, max(0, room(side)));
            aside = sudden ? goal : damp(aside, goal, 3.5, dt);
            // Only so far that the room still fills the picture.
            let x, y, z, pitch, fov, turned;
            const look = k => {
                x = fromX + sx * back + cz * aside * k; z = fromZ + cz * back - sx * aside * k;
                y = min(ceiling, height(back) + .50 * tight * k);
                pitch = slant + degToRad(9 * tight * k);
                fov = wide + (portrait ? 9 : plan.tent ? 13 : 0) * tight * k;
                turned = shift * clamp(1 - abs(aside * k) * 1.1, 0, 1) * clamp(1 + 4 * aside * k, -1, 1);
                up[1] = tan(degToRad(fov / 2)); up[0] = -up[1];
                right[0] = up[1] * camera.aspect * (turned - 1.02); right[1] = up[1] * camera.aspect * (turned + 1.02);
                aim(plan, yaw, pitch, right, up);
                return filled(plan, x, y, z);
            };
            let most = 1;
            while (most > 0 && !look(most)) most -= .0625;
            near = sudden ? most : min(most, damp(near, most, 3.5, dt));
            if (!look(near)) look(near = most);
            // Under or beside the hanging lantern she ducks.
            if (lamp) { const under = 1 - smoothstep(hypot(x - lamp[0], z - lamp[1]), .30, .85); y = lerp(y, min(y, lamp[2] - .52), under); }

            still = moving || held ? 0 : still + dt;
            const seen = held ? undefined : outlook(feet.x, feet.z, -sx, -cz, at ? .55 : .74, plan);
            if (seen && still > (sudden ? -1 : .25)) at = seen; else if (moving || !seen) { if (peek < .02) at = null; }
            const wanted = at && at === seen && !moving ? 1 : 0;
            peek = sudden ? wanted : damp(peek, wanted, wanted ? 3.4 : 5.5, dt);
            if (peek < .002) peek = 0;
            if (at && peek) {
                const [ox, oz] = outward(at.wall), share = smoothstep(peek, 0, 1);
                sill.set(...plan.placeOf(at)).setY(at.eye ?? 1.80 + .25 * high);
                const gap = at.door ? .05 : .04;
                sill.x -= ox * gap; sill.z -= oz * gap;
                x = lerp(x, sill.x, share); y = lerp(y, sill.y, share); z = lerp(z, sill.z, share);
                pitch = lerp(pitch, degToRad(2) + rise * .7, share);
            }
            sudden = false;
            place.set(x, y, z).add(root);
            let turn = -pitch;
            const share = smoothstep(tilt, 0, 1);
            if (tilt < 1) {
                // On the way to the map view, up through the roof.
                followCamera(camera, focus, yaw, tilt, viewRows, lift, zoom, head);
                place.lerpVectors(camera.position, place, share);
                fov = lerp(camera.fov, fov, share);
                turn = lerp(camera.rotation.x, turn, share);
            }
            const lower = camera.projectionMatrix.elements[9];
            camera.position.copy(place);
            camera.rotation.set(turn, yaw, 0, 'YXZ');
            camera.fov = fov;
            camera.updateProjectionMatrix();
            // Robinson stands a little to the left, the room is seen past him.
            const P = camera.projectionMatrix.elements;
            P[8] = turned * share * (1 - peek);
            P[9] = tilt < 1 ? lerp(lower, 0, share) : 0;
            camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert();
            camera.updateMatrixWorld();
            place.sub(root);
            passed(plan, place.x, place.y, place.z, out);
            // The wall whose window she goes to stays, and from above the slopes of the tent are gone.
            if (at && peek) out[at.wall] = false;
            if (plan.tent && place.y > plan.top) out[1] = out[3] = true;
        },
    };
}
// The tall things among the furniture.
export function obstacles(things, SHELF, plan = hut) {
    return plan.tent ? [] : things.filter(([thing]) => thing === SHELF).map(([, col, row, way]) => {
        const [x, z] = plan.middle(col, row), [ox, oz] = outward(way);
        return [x + ox * .34, z + oz * .34, ox ? .21 : .58, ox ? .58 : .21];
    });
}
