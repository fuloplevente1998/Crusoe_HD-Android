import * as T from 'three';

// Looks at the room as it is drawn: along each ray of a grid over the picture there must be
// something of the shell, with the walls that are left out missing and the canvas one-sided.
const ray = new T.Raycaster(), spot = new T.Vector2();
export function inPicture(plan, camera, root) {
    root.updateMatrixWorld(true);
    const shells = root.children.filter(o => o.visible && o.renderOrder === -5);
    const from = camera.position.clone().sub(root.position), through = new T.Vector3();
    for (const u of [-.97, 0, .97]) for (const v of [-.97, -.2, .97]) {
        ray.setFromCamera(spot.set(u, v), camera);
        if (ray.intersectObjects(shells, false).length) continue;
        // Or it goes out through an opening.
        const free = plan.openings.some(o => {
            const [x, , z] = plan.placeOf(o), across = o.wall % 2, { direction: d } = ray.ray, t = across ? (x - from.x) / d.x : (z - from.z) / d.z;
            through.copy(d).multiplyScalar(t).add(from);
            return t > 0 && Math.abs((across ? through.z : through.x) - o.along) < o.half + .1 && through.y > o.low - .15 && through.y < o.high + .1;
        });
        if (!free) return false;
    }
    return true;
}
