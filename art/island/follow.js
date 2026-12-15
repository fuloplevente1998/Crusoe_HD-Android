import { MathUtils, Vector3 } from 'three';
import { TILE } from './landscape.js';

const offset = new Vector3();

// Exponential damping is independent of frame rate. Do not pan across a teleport
// or introduce a position discontinuity when returning to the overhead view.
export function followFocus(anchor, feet, tilt, dt) {
    if (tilt === 0 || anchor.distanceToSquared(feet) > TILE * TILE) return anchor.copy(feet);
    return anchor.lerp(feet, 1 - tilt * Math.exp(-dt * 13));
}

// Match the native view's tile scale at the start, then travel along an arc
// around the player's feet. The projection shift keeps the route ahead visible.
export function followCamera(camera, feet, yaw, tilt, viewRows) {
    const portrait = camera.aspect < 1;
    // Stage 2 camera adjustment (flagged to Levi): a shallower elevation so
    // the horizon/sky enters the top of the frame in fixed/follow modes.
    // Top ray was -4.4 degrees (sky never visible); now about +1 degree.
    const elevation = MathUtils.lerp(Math.PI / 2, MathUtils.degToRad(portrait ? 28 : 23), tilt);
    const span = MathUtils.lerp(viewRows * TILE, portrait ? 18.4 : 11.8, tilt);
    camera.fov = MathUtils.lerp(24, portrait ? 41 : 33, tilt);
    const distance = span / (2 * Math.tan(MathUtils.degToRad(camera.fov) / 2));
    const sin = Math.sin(yaw), cos = Math.cos(yaw);
    offset.set(sin * Math.cos(elevation), Math.sin(elevation), cos * Math.cos(elevation));
    camera.position.copy(feet).addScaledVector(offset, distance);
    // Explicit order keeps north up even at exactly 90 degrees.
    camera.rotation.set(-elevation, yaw, 0, 'YXZ');
    camera.updateProjectionMatrix();
    camera.projectionMatrix.elements[9] = MathUtils.lerp(-.02, .46, tilt);
    camera.projectionMatrixInverse.copy(camera.projectionMatrix).invert();
    camera.updateMatrixWorld();
}

// Native face is an eight-way sprite direction. Keep the actual course when
// the stick is released, but honour explicit turns, boarding and map changes.
export function travelHeading(player, state, dt) {
    const dx = state.x-player.x, dz = state.z-player.z;
    const distanceSq = dx*dx + dz*dz;
    if (state.terrain || distanceSq > 1 || player.course === undefined) {
        player.course = state.face;
        return state.face;
    }
    if (state.moving && distanceSq > 1e-8) player.course = Math.atan2(dx, dz);
    else if (state.afloat || state.face !== player.face || player.afloat !== state.afloat) {
        player.course = state.face;
    }
    const angle = player.course-player.heading;
    const arc = Math.atan2(Math.sin(angle), Math.cos(angle));
    const turn = arc*(1-Math.exp(-dt*7));
    return player.heading + MathUtils.clamp(turn, -dt*4.5, dt*4.5);
}
