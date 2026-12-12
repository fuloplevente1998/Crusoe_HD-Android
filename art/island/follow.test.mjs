import test from 'node:test';
import assert from 'node:assert/strict';
import { MathUtils, PerspectiveCamera, Plane, Raycaster, Vector2, Vector3 } from 'three';
import { followCamera } from './follow.js';

test('lower camera sees farther ahead on level ground while keeping the player under the same tap', () => {
    const feet = new Vector3(90, 0, 40);
    const floor = new Plane(new Vector3(0, 1, 0), 0);
    const ray = new Raycaster();
    for (const aspect of [1280/545, 4/3, 9/16]) {
        const camera = new PerspectiveCamera(33, aspect, .04, 320);
        for (let facing = 0; facing < 8; facing++) {
            for (let step = 0; step <= 20; step++) {
                const tilt = step / 20;
                followCamera(camera, feet, facing * Math.PI / 4, tilt, 15);
                ray.setFromCamera(new Vector2(0, 1 - 2 * (.49 + .18 * tilt)), camera);
                assert.ok(ray.ray.distanceToPoint(feet) < 1e-5);
            }
            ray.setFromCamera(new Vector2(0, 1), camera);
            const horizon = ray.ray.intersectPlane(floor, new Vector3());
            assert.ok(horizon && camera.position.distanceTo(horizon) < camera.far);
            const halfSpan = (aspect < 1 ? 12.6 : 8.6) * .67;
            const oldElevation = MathUtils.degToRad(44.1);
            const oldRange = halfSpan / (Math.sin(oldElevation)
                - 1.34 * Math.tan(MathUtils.degToRad(camera.fov / 2)) * Math.cos(oldElevation));
            assert.ok(feet.distanceTo(horizon) > oldRange * 1.3);
            if (!facing) console.log(aspect.toFixed(2), oldRange.toFixed(1), feet.distanceTo(horizon).toFixed(1));
        }
    }
});
