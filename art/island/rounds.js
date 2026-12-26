import { Matrix4, Quaternion, Vector3 } from 'three';
import { shadowZone } from './draw-order.js';
import { cameraTravel, cameraTurn } from './terrain-window.js';

// The plants on the screen are picked again before the camera has moved past the margin
// they were picked with. All at once that is a long frame every few steps, so they go in
// groups: each one keeps its own margin, and none waits beyond it.
const EARLY = .7;

// `weights` says how much work each entry is. Returns `count` lists of entries.
export function share(weights, count) {
    const groups = Array.from({ length: count }, () => ({ names: [], sum: 0 }));
    for (const [name, weight] of [...weights].sort((a, b) => b[1] - a[1])) {
        const least = groups.reduce((a, b) => b.sum < a.sum ? b : a);
        least.names.push(name);
        least.sum += weight;
    }
    return groups.map(group => group.names).filter(names => names.length);
}

// The picture is moved a little up or down on the screen to keep his head at one height
// (follow.js), by a rounding error at least in every frame. That is no more than a turn.
const SHIFTS = [8, 9];
const sameLens = (a, b) => a.elements.every((value, i) => value === b.elements[i] || SHIFTS.includes(i));
const leaned = ({ elements: a }, { elements: b }) => Math.abs(a[8] - b[8]) / b[0] + Math.abs(a[9] - b[9]) / b[5];

export function rounds(groups) {
    const all = groups.map(names => ({
        names, zone: shadowZone(), fresh: false, x: 0, z: 0, camera: false,
        position: new Vector3(), rotation: new Quaternion(), projection: new Matrix4(),
    }));
    const due = [];
    // How much of its margin a group has used up: from 1 on it has to be picked again.
    function used(group, x, z, camera, sun, travel) {
        if (!group.fresh || group.camera !== !!camera || camera && !sameLens(group.projection, camera.projectionMatrix)) return Infinity;
        return Math.max(Math.abs(x - group.x), Math.abs(z - group.z), group.zone.used(sun),
            camera ? group.position.distanceTo(camera.position) / travel : 0,
            camera ? (group.rotation.angleTo(camera.quaternion) + leaned(group.projection, camera.projectionMatrix)) / cameraTurn : 0);
    }
    return {
        reset() { for (const group of all) group.fresh = false; },
        // The groups to pick now. Those near their margin take turns, one a frame, so
        // that they do not reach it together.
        next(x, z, camera, sun, travel = cameraTravel) {
            due.length = 0;
            let near = 0, most = 0, first;
            for (const group of all) {
                const share = used(group, x, z, camera, sun, travel);
                if (share >= 1) due.push(group);
                else if (share > EARLY) {
                    near++;
                    if (share > most) { most = share; first = group; }
                }
            }
            if (!due.length && near > 1) due.push(first);
            for (const group of due) {
                group.zone.aim(sun);
                Object.assign(group, { fresh: true, x, z, camera: !!camera });
                if (!camera) continue;
                group.position.copy(camera.position);
                group.rotation.copy(camera.quaternion);
                group.projection.copy(camera.projectionMatrix);
            }
            return due;
        },
    };
}
