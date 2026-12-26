import test from 'node:test';
import assert from 'node:assert/strict';
import { Box3, DoubleSide, Frustum, Matrix4, PerspectiveCamera, Raycaster, Vector3 } from 'three';
import { followCamera } from './follow.js';
import { decodeMap } from './live.js';
import { landscape, TILE } from './landscape.js';
import { terrainWindow, cameraTravel, cameraTurn } from './terrain-window.js';

function setup(size) {
    const map = decodeMap(btoa(String.fromCharCode(11, 0, 0).repeat(size*size)));
    const {ground} = landscape(map, {value:0}, {value:new Vector3(1,1,1)});
    const grid = ground.geometry, stride = size*3;
    ground.material.side = DoubleSide;
    return { ground, grid, stride, update: terrainWindow(grid, stride) };
}

function planes(camera) {
    return new Frustum().setFromProjectionMatrix(
        new Matrix4().multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
}

test('terrain window keeps all intersecting cells through turns, tilts and cached camera motion', () => {
    const { grid, stride, update } = setup(47);
    const original = grid.index.array.slice();
    const camera = new PerspectiveCamera(47,1,.04,320);
    const pos = grid.attributes.position, box = new Box3();
    const visible = new Set();
    for (const aspect of [.46, 2.17]) for (const tilt of [0,.5,1]) {
        camera.aspect = aspect;
        for (const yaw of [0, Math.PI/2, 2.6, -Math.PI/3]) {
            followCamera(camera, new Vector3(23*TILE,0,23*TILE), yaw, tilt, 15);
            update(0,stride-1,camera,planes(camera));
            visible.clear();
            const count = grid.drawRange.count;
            assert.ok(count > 0 && count < original.length);
            for (let i=0; i<count; i+=6) visible.add(grid.index.array[i]);
            // Reuse the list as center() does until travel or rotation crosses its limit.
            camera.position.x += .99*cameraTravel;
            camera.rotateY(-.99*cameraTurn);
            camera.updateMatrixWorld();
            const view = planes(camera);
            for (let i=0; i<original.length; i+=6) {
                const k = original[i];
                if (visible.has(k)) continue;
                box.min.set(pos.getX(k),grid.boundingBox.min.y,pos.getZ(k));
                box.max.set(pos.getX(k+1),grid.boundingBox.max.y,pos.getZ(k+stride));
                assert.equal(view.intersectsBox(box),false,'visible cell lost at '+k);
            }
        }
    }
    update(0,stride-1);
    assert.deepEqual(grid.index.array.slice(0,grid.drawRange.count),original);
});

test('32-bit terrain preserves taps and skips unchanged index uploads', () => {
    const { ground, grid, stride, update } = setup(90);
    const camera = new PerspectiveCamera(47,.5,.04,320);
    followCamera(camera,new Vector3(74*TILE,0,72*TILE),.48,.65,15);
    const ray = new Raycaster();
    function hit(x,y) {
        ray.setFromCamera({x,y},camera);
        return ray.intersectObject(ground)[0]?.point;
    }
    const taps = [[0,0],[.96,-.95],[-.96,.97]];
    const before = taps.map(([x,y])=>hit(x,y));
    assert.ok(before.every(Boolean));
    const view = planes(camera);
    update(90,stride-1,camera,view);
    const version = grid.index.version;
    assert.ok(grid.index.array instanceof Uint32Array);
    assert.deepEqual(taps.map(([x,y])=>hit(x,y)),before);
    update(90,stride-1,camera,view);
    assert.equal(grid.index.version,version);
    assert.equal(grid.index.updateRanges.length,1);
    assert.equal(grid.index.updateRanges[0].count,grid.drawRange.count);
});
