import { MathUtils, Vector3 } from 'three';
import { TILE } from './landscape.js';

const offset = new Vector3(), pivot = new Vector3(), up = new Vector3();

// Exponential damping is independent of frame rate. Do not pan across a teleport
// or introduce a position discontinuity when returning to the overhead view.
export function followFocus(anchor, feet, tilt, dt) {
    if (tilt === 0 || anchor.distanceToSquared(feet) > TILE * TILE) return anchor.copy(feet);
    return anchor.lerp(feet, 1 - tilt * Math.exp(-dt * 13));
}

// `lift` raises the camera: 0 looks over Robinson's shoulder, 1 is the high view
// of the classic controls. Elevation in degrees, world units across, field of view.
const views = { portrait: [[11.5, 33], [11.6, 18.4], [51, 41]], landscape: [[9, 28], [7.4, 11.8], [47, 33]] };
export const highest = 1.7;
export function viewAt(lift, portrait) {
    const [elevation, span, fov] = views[portrait ? 'portrait' : 'landscape']
        .map(([low, high], i) => MathUtils.lerp(low, high, i ? Math.min(1, lift) : lift));
    return { elevation: MathUtils.degToRad(elevation), span, fov };
}
const reach = (span, fov) => span / (2 * Math.tan(MathUtils.degToRad(fov) / 2));

// Robinson's eyes above his feet: the camera comes closer to them and draws back
// from them. `headAt` is their place on the screen, from -1 at the foot to 1 at the top.
export const EYES = 2.1;
export const headAt = portrait => portrait ? -.13 : .03;

// Match the native view's tile scale at the start, then travel along an arc
// around the player. The projection shift keeps the route ahead visible. `zoom`
// is the share of the usual distance. With `head` his eyes keep their place on the
// screen however high or near the camera is, the classic view holds his feet.
export function followCamera(camera, feet, yaw, tilt, viewRows, lift = 1, zoom = 1, head = false) {
    const view = viewAt(lift, camera.aspect < 1);
    const elevation = MathUtils.lerp(Math.PI / 2, view.elevation, tilt);
    const span = MathUtils.lerp(viewRows * TILE, view.span, tilt);
    camera.fov = MathUtils.lerp(24, view.fov, tilt);
    const distance = reach(span, camera.fov);
    const sin = Math.sin(yaw), cos = Math.cos(yaw);
    offset.set(sin * Math.cos(elevation), Math.sin(elevation), cos * Math.cos(elevation));
    pivot.copy(feet).setY(feet.y + EYES * tilt);
    camera.position.copy(feet).addScaledVector(offset, distance).sub(pivot)
        .multiplyScalar(MathUtils.lerp(1, zoom, tilt)).add(pivot);
    // Explicit order keeps north up even at exactly 90 degrees.
    camera.rotation.set(-elevation, yaw, 0, 'YXZ');
    camera.updateProjectionMatrix();
    let shift = .46;
    if (head) {
        pivot.sub(camera.position);
        up.set(-sin * Math.sin(elevation), Math.cos(elevation), -cos * Math.sin(elevation));
        shift = pivot.dot(up) / -pivot.dot(offset) * camera.projectionMatrix.elements[5] - headAt(camera.aspect < 1);
    }
    camera.projectionMatrix.elements[9] = MathUtils.lerp(-.02, shift, tilt);
    camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert();
    camera.updateMatrixWorld();
}

// Moves the camera back or closer until both his feet and a point above him are on the screen,
// at the heights FOOT and TOP of it (-1 below, 1 above), and the whole crown around that
// point between the sides: an upright screen is narrow, and the crown is not straight above
// him. `share` leads in and out.
export const FOOT = -.80, TOP = .66, SIDE = .95, CROWN = 2.2, BODY = 1;
const behind = new Vector3(), upright = new Vector3(), back = new Vector3(), across = new Vector3();
export function fitBoth(camera, feet, high, share) {
    if (share <= 0) return;
    const m = camera.matrixWorld.elements, P = camera.projectionMatrix.elements;
    upright.set(m[4], m[5], m[6]);
    back.set(m[8], m[9], m[10]);
    across.set(m[0], m[1], m[2]);
    const seen = (point, away) => {
        behind.copy(point).sub(camera.position).addScaledVector(back, -away);
        return P[5] * behind.dot(upright) / Math.max(.5, -behind.dot(back));
    };
    const beside = (point, away, more) => {
        behind.copy(point).sub(camera.position).addScaledVector(back, -away);
        return P[0] * (behind.dot(across) + more) / Math.max(.5, -behind.dot(back));
    };
    const left = away => Math.min(beside(high, away, -CROWN), beside(feet, away, -BODY));
    const right = away => Math.max(beside(high, away, CROWN), beside(feet, away, BODY));
    const fits = away => seen(high, away) - seen(feet, away) <= TOP - FOOT && right(away) - left(away) <= 2 * SIDE;
    // No nearer than this, so that he does not fill the screen himself.
    let near = Math.min(0, 6.4 + behind.copy(feet).sub(camera.position).dot(back)), far = 40;
    if (fits(near)) far = near;
    for (let i = 0; i < 18 && far > near; i++) {
        const middle = (near + far) / 2;
        if (fits(middle)) far = middle; else near = middle;
    }
    const shift = seen(feet, far) - FOOT;
    // To the side only as far as it takes.
    const aside = Math.max(0, right(far) - SIDE) + Math.min(0, left(far) + SIDE);
    camera.position.addScaledVector(back, far * share);
    P[9] = MathUtils.lerp(P[9], shift, share);
    P[8] += aside * share;
    camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert();
    camera.updateMatrixWorld();
}

// The lowest view from `lift` upward with no hill or boulder between the camera
// and Robinson. `top` is the height of the scene at a point of the world.
export function clearLift(feet, yaw, lift, portrait, top, zoom = 1) {
    const sin = Math.sin(yaw), cos = Math.cos(yaw), chest = feet.y + 1.05;
    for (let rise = lift; rise < highest; rise += .08) {
        const { elevation, span, fov } = viewAt(rise, portrait);
        const distance = reach(span, fov), away = distance * Math.cos(elevation) * zoom;
        const height = MathUtils.lerp(EYES, distance * Math.sin(elevation), zoom);
        const slope = (feet.y + height - chest) / away;
        let clear = true;
        for (let d = 1.7; clear && d < away + 1; d += .85)
            clear = top(feet.x + sin * d, feet.z + cos * d) + .3 < chest + slope * d;
        if (clear) return rise;
    }
    return highest;
}

// Native face is an eight-way sprite direction. Keep the actual course when
// the stick is released, but honour explicit turns, boarding and map changes.
export function travelHeading(player, state, dt) {
    const dx = state.x-player.x, dz = state.z-player.z;
    // What he aims at or strikes at comes before the way he walks.
    const face = state.aim ?? state.face;
    const distanceSq = dx*dx + dz*dz;
    if (state.terrain || distanceSq > 1 || player.course === undefined) {
        player.course = face;
        return face;
    }
    if (state.aim !== undefined) player.course = state.aim;
    else if (state.moving && distanceSq > 1e-8) player.course = Math.atan2(dx, dz);
    else if (state.afloat || state.face !== player.face || player.afloat !== state.afloat) {
        player.course = state.face;
    }
    const angle = player.course-player.heading;
    const arc = Math.atan2(Math.sin(angle), Math.cos(angle));
    const turn = arc*(1-Math.exp(-dt*7));
    return player.heading + MathUtils.clamp(turn, -dt*4.5, dt*4.5);
}
