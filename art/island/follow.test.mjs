import test from 'node:test';
import assert from 'node:assert/strict';
import { BoxGeometry, Group, MathUtils, PerspectiveCamera, Plane, Raycaster, Vector2, Vector3 } from 'three';
import { followCamera } from './follow.js';
import { liveObjects } from './live.js';

test('pulled-back camera sees farther ahead on level ground while keeping the player under the same tap', () => {
    const feet = new Vector3(90, 0, 40);
    const floor = new Plane(new Vector3(0, 1, 0), 0);
    const ray = new Raycaster();
    for (const aspect of [1280/545, 4/3, 9/16, 9/20]) {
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
            const oldElevation = MathUtils.degToRad(38);
            const oldRange = halfSpan / (Math.sin(oldElevation)
                - 1.34 * Math.tan(MathUtils.degToRad(camera.fov / 2)) * Math.cos(oldElevation));
            const gain = feet.distanceTo(horizon) / oldRange;
            assert.ok(gain > (aspect < 1 ? 1.23 : 1.16));
            assert.ok(gain < 1.25);
            if (!facing) {
                // In test9 the persistent portrait panel extended to y=163 before any notices.
                const clear = aspect < 1 ? .67 - 163 / (720 / aspect) : .67;
                const visible = halfSpan * clear / .67 / (Math.sin(oldElevation)
                    - 2 * clear * Math.tan(MathUtils.degToRad(camera.fov / 2)) * Math.cos(oldElevation));
                console.log(aspect.toFixed(2), 'centre line', visible.toFixed(1), '→', feet.distanceTo(horizon).toFixed(1));
            }
        }
    }
});

test('distant items enter and leave the portrait view even when rotating on the same tile', () => {
    const size = 48;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]) };
    const world = { root: new Group(), height: () => 0 };
    const geometry = new BoxGeometry();
    const items = liveObjects(map, world, { getObjectByName: () => ({ geometry }) });
    const state = { x: 24, z: 24, selected: -1 };
    const index = 6 * size + 24;
    map.cells[index][3] = 3;
    const models = () => world.root.children.filter(o => o.userData.tx === 24 && o.userData.tz === 6);
    items.update(state, false);
    assert.equal(models().length, 0);
    items.update(state, true);
    assert.equal(models().length, 1);
    items.update(state, false);
    assert.equal(models().length, 0);
    items.update(state, true);
    assert.equal(models().length, 1);
    items.update({ ...state, objects: btoa('\0'.repeat(size ** 2)) }, true);
    assert.equal(models().length, 0);
});
