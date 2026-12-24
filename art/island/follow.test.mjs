import test from 'node:test';
import assert from 'node:assert/strict';
import { BoxGeometry, Group, MathUtils, PerspectiveCamera, Plane, Raycaster, Vector2, Vector3 } from 'three';
import { followCamera, followFocus, travelHeading } from './follow.js';
import { growFlora } from './flora.js';
import { decodeMap, liveObjects } from './live.js';
import { landscape, palette, TILE } from './landscape.js';

test('area colours do not shift native terrain or move the ford above water at high tide', () => {
    const land = (area, tile) => {
        const map = decodeMap(btoa(String.fromCharCode(tile, 0, 0).repeat(25)), area);
        return landscape(map, {value: 0}, {value: new Vector3(1,1,1)});
    };
    const island = land('island', 0);
    const reef = land('reef', 0);
    assert.deepEqual(island.ground.geometry.attributes.position.array, reef.ground.geometry.attributes.position.array);
    assert.notDeepEqual(island.ground.geometry.attributes.color.array, reef.ground.geometry.attributes.color.array);
    assert.notDeepEqual(island.sea.material.uniforms.turquoise.value, reef.sea.material.uniforms.turquoise.value);
    assert.equal(palette('unknown'), palette('island'));
    assert.ok(land('cove', 8).height(2, 2) > 0);
    assert.ok(land('cove', 6).height(2, 2) < 0);
});

test('large terrain keeps row-major triangles and the native heights across 16-bit indices', () => {
    const size = 90, side = size*3;
    const map = decodeMap(btoa('\0'.repeat(3*size*size)));
    const {ground, height} = landscape(map, {value:0}, {value:new Vector3(1,1,1)});
    const {index, attributes} = ground.geometry;
    const last = side*side-1;
    assert.equal(index.count, (side-1)**2*6);
    assert.deepEqual([...index.array.slice(-6)], [last-side-1,last-1,last-side,last-1,last,last-side]);
    for (const tile of [0,45,89]) {
        const k = (tile*3+1)*(side+1);
        assert.ok(Math.abs(attributes.position.getX(k)-tile*TILE) < .0001);
        assert.ok(Math.abs(attributes.position.getZ(k)-tile*TILE) < .0001);
        assert.equal(attributes.position.getY(k), height(tile,tile));
        assert.ok(attributes.normal.getY(k) > .9);
    }
});

function checkTreeWind(mesh) {
    const { position, color, foliage } = mesh.geometry.attributes;
    const species = mesh.geometry.attributes.species;
    assert.equal(species.count, position.count);
    assert.ok(species.array.every(v => v === (mesh.name.startsWith('southPalm') ? 2 : 1)));
    assert.equal(foliage.count, position.count);
    assert.ok(foliage.normalized);
    let wood = 0, leaves = 0, dim = 1, bright = 0;
    for (let i = 0; i < position.count; i++) {
        const gust = foliage.getX(i), flutter = foliage.getY(i);
        const bark = color.getY(i) <= color.getX(i);
        if (bark || position.getY(i) < 1.8) {
            assert.equal(gust + flutter, 0, mesh.name + ' trunk and branches');
            if (bark && position.getY(i) > 1.8) wood++;
        }
        // Worst case from the shared colour and depth shader.
        assert.ok(.207 * gust * 1.32 + .093 * flutter < .04, mesh.name);
        assert.ok((.18 + .084 * 1.32) * flutter < .025, mesh.name);
        if (flutter > .03) {
            leaves++;
            dim = Math.min(dim, foliage.getZ(i));
            bright = Math.max(bright, foliage.getZ(i));
        }
    }
    assert.ok(wood && leaves, mesh.name);
    assert.ok(bright - dim > .2, mesh.name + " keeps shade and highlights");
}

test('forest canopy, vines and path stay separate as the visible rows change', async () => {
    const { scenery, createMap } = await import('./world.js');
    const kit = await loadKit();
    growFlora(kit);
    const size = 40;
    const cells = Array.from({length: size ** 2}, () => [3,0,0,-1,0]);
    for (const z of [1, 38]) cells[z*size + 2] = [11, 33, 0, -1, 0];
    globalThis.ANDROID_GAME = true;
    try {
        const world = scenery(createMap('island', cells), kit, {value:0}, {value:new Vector3(1,1,1)});
        const vines = world.root.getObjectByName('lianas');
        const { Matrix4 } = await import('three');
        for (const z of [1, 20, 38, 1]) {
            world.center(2, z);
            assert.equal(vines.count, z === 20 ? 0 : 1);
            if (vines.count) {
                const matrix = new Matrix4();
                vines.getMatrixAt(0, matrix);
                assert.equal(Math.round(matrix.elements[14] / TILE), z);
            }
        }
        const camera = new PerspectiveCamera(50, .5, .04, 150);
        const canopy = world.root.getObjectByName('canopy');
        // Height variation must keep the vines attached at both ends of the map.
        const tree = new Matrix4(), vine = new Matrix4(), profiles = [];
        for (const z of [1,38]) {
            world.center(2,z);
            canopy.getMatrixAt(0,tree);
            vines.getMatrixAt(0,vine);
            assert.deepEqual(tree.elements,vine.elements);
            profiles.push(tree.elements[5]/Math.hypot(tree.elements[0],tree.elements[2]));
        }
        assert.notEqual(profiles[0],profiles[1]);
        const far = world.root.getObjectByName('canopy-far');
        assert.equal(canopy.material, far.material);
        assert.equal(canopy.material.defines.BROADLEAF, 1);
        assert.notEqual(canopy.material, vines.material);
        assert.ok(canopy.castShadow && canopy.customDepthMaterial.isMeshDepthMaterial);
        assert.equal(vines.castShadow, false);
        checkTreeWind(canopy);
        checkTreeWind(far);
        assert.ok(far.geometry.index.count > 0 && far.geometry.index.count < canopy.geometry.index.count);
        camera.position.set(2*TILE, 3, 9*TILE);
        camera.updateMatrixWorld();
        world.center(2, 9, camera);
        assert.equal(canopy.count, 1, 'the nearby canopy retains its full mesh');
        camera.position.z = 14*TILE;
        for (const direction of [0, Math.PI, 0]) {
            camera.rotation.y = direction;
            camera.updateMatrixWorld();
            world.center(2, 14, camera);
            assert.equal(canopy.count + far.count, 1);
            const matrix = new Matrix4();
            assert.equal(far.count, 1, 'trees beyond the shadow zone use the reduced mesh');
            far.getMatrixAt(0, matrix);
            assert.equal(Math.round(matrix.elements[14] / TILE), direction ? 38 : 1);
        }
        // The opposite canopy used to be outside the 26-tile draw distance.
        camera.position.z = TILE;
        camera.rotation.y = Math.PI;
        camera.updateMatrixWorld();
        world.center(2, 1, camera);
        assert.equal(far.count, 1);
        const distant = new Matrix4();
        far.getMatrixAt(0, distant);
        assert.equal(Math.round(distant.elements[14]/TILE), 38);
        world.dispose();
    } finally {
        delete globalThis.ANDROID_GAME;
    }
});

test('palm roots stay anchored and the sun casts the same moving fronds', async () => {
    const { scenery, createMap } = await import('./world.js');
    const kit = await loadKit(), time = { value: 0 };
    const cells = Array.from({length: 81}, () => [0, 0, 0, -1, 0]);
    cells[40][1] = 5;
    globalThis.ANDROID_GAME = true;
    let world;
    try {
        world = scenery(createMap('island', cells), kit, time, { value: new Vector3(1,1,1) });
        const palm = world.root.getObjectByName('southPalm');
        for (const mesh of [palm, world.root.getObjectByName('southPalm-far')]) {
            checkTreeWind(mesh);
        }
        const compile = material => {
            const shader = { uniforms: {}, vertexShader: '#include <begin_vertex>', fragmentShader: '' };
            material.onBeforeCompile(shader);
            return shader;
        };
        const lit = compile(palm.material), depth = compile(palm.customDepthMaterial);
        assert.equal(lit.uniforms.seconds, time);
        assert.equal(depth.uniforms.seconds, time);
        assert.equal(lit.uniforms.leaves.value, compile(world.ground.material).uniforms.leaves.value);
        const bend = shader => shader.vertexShader.slice(shader.vertexShader.indexOf('if (species >')).trim();
        assert.match(bend(depth), /float neck/);
        assert.match(bend(depth), /transformed\.xz/);
        assert.equal(bend(depth), bend(lit));
    } finally {
        world?.dispose();
        delete globalThis.ANDROID_GAME;
    }
});

test('reef log spans the channel only when open and retains its pick surface', async () => {
    const kit = await loadKit();
    const log = flag => {
        const map = decodeMap(btoa(String.fromCharCode(6,0,flag)), 'reef');
        const world = { root: new Group(), height: () => 0 };
        liveObjects(map, world, kit).update({x:0, z:0, selected:-1, objects:btoa(String.fromCharCode(12))}, true);
        world.root.updateMatrixWorld();
        return world.root.children.find(o => o.userData.id === 11);
    };
    const closed = log(0), open = log(2);
    const { Box3 } = await import('three');
    assert.ok(new Box3().setFromObject(closed).getSize(new Vector3()).z < TILE);
    assert.ok(new Box3().setFromObject(open).getSize(new Vector3()).z > TILE);
    for (let i = -10; i <= 10; i++) {
        const ray = new Raycaster(new Vector3(0, 3, i*.12), new Vector3(0,-1,0));
        const distances = mesh => ray.intersectObject(mesh).map(h => h.distance);
        assert.deepEqual(distances(open), distances(closed));
    }
});

test('continuous walking direction survives release, clipping and angle wrap', () => {
    const dt = 1/60;
    const player = {x:0,z:0,face:0,afloat:false};
    function step(state) {
        const heading = travelHeading(player, state, dt);
        Object.assign(player,state,{heading});
        return heading;
    }
    const start = {...player, moving:false};
    assert.equal(step(start),0);
    const diagonal = {...start, moving:true, x:.012, z:.04};
    step(diagonal);
    const stop = {...diagonal,moving:false};
    for (let i=0;i<60;i++) step(stop);
    // One moving frame and 60 idle frames of exponential damping. The
    // initial offset is small enough not to reach the angular speed cap.
    const expected = Math.atan2(.012,.04) * (1 - Math.exp(-7 * dt * 61));
    assert.ok(Math.abs(player.heading - expected) < 1e-10);
    const previous = player.heading;
    assert.ok(Math.abs(step({...stop,face:Math.PI})-previous)<=4.5*dt+1e-12);
    assert.equal(step({...start,x:12,face:Math.PI-.02}), Math.PI-.02);
    const next = step({...start,x:12,face:-Math.PI+.02});
    assert.ok(next>Math.PI-.02 && next<Math.PI+.02);
    assert.equal(step({...start,x:12,terrain:'new'}),0);
});

test('follow damping is time-based and clears on teleport and overhead return', () => {
    const feet = new Vector3(1, .2, 0);
    const anchor = followFocus(new Vector3(), feet, 1, .05);
    assert.ok(anchor.x > 0 && anchor.x < 1);
    const half = followFocus(new Vector3(), feet, 1, .025);
    assert.ok(followFocus(half, feet, 1, .025).distanceTo(anchor) < 1e-6);
    assert.ok(followFocus(anchor, feet, 0, .01).equals(feet));
    feet.x = 100;
    assert.ok(followFocus(anchor, feet, 1, .01).equals(feet));
});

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
                ray.setFromCamera(new Vector2(0, 1 - 2 * (.49 + .24 * tilt)), camera);
                assert.ok(ray.ray.distanceToPoint(feet) < 1e-5);
            }
            ray.setFromCamera(new Vector2(0, 1), camera);
            const horizon = ray.ray.intersectPlane(floor, new Vector3());
            assert.ok(horizon && camera.position.distanceTo(horizon) < camera.far);
            const halfSpan = (aspect < 1 ? 15.6 : 10) * .67;
            const oldElevation = MathUtils.degToRad(38);
            const oldRange = halfSpan / (Math.sin(oldElevation)
                - 1.34 * Math.tan(MathUtils.degToRad(camera.fov / 2)) * Math.cos(oldElevation));
            const gain = feet.distanceTo(horizon) / oldRange;
            assert.ok(gain > 1.7);
            assert.ok(Math.abs(camera.position.distanceTo(feet) * 2 * Math.tan(MathUtils.degToRad(camera.fov/2)) / (halfSpan/.67) - 1.18) < .01);

        }
    }
});

test('distant items enter and leave the portrait view even when rotating on the same tile', () => {
    const size = 72;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]) };
    const world = { root: new Group(), height: () => 0 };
    const geometry = new BoxGeometry();
    const items = liveObjects(map, world, { getObjectByName: () => ({ geometry }) });
    const state = { x: 24, z: 60, selected: -1, yaw: 0 };
    const index = 6 * size + 24;
    map.cells[index][3] = 9;
    map.cells[index+1][3] = 3;
    const pebble = () => world.root.children.some(o => o.userData.tx === 25);
    const models = () => world.root.children.filter(o => o.userData.tx === 24 && o.userData.tz === 6);
    items.update(state, false);
    assert.equal(models().length, 0);
    items.update(state, true);
    assert.equal(models().length, 1);
    assert.equal(pebble(), false);
    const cached = models()[0];
    items.update({...state, yaw: Math.PI}, true);
    assert.equal(models().length, 0);
    items.update(state, true);
    assert.equal(models().length, 1);
    items.update(state, false);
    assert.equal(models().length, 0);
    items.update(state, true);
    assert.equal(models().length, 1);
    assert.equal(models()[0], cached);
    items.update({...state, z: 43}, false);
    assert.equal(pebble(), true);
    assert.equal(models().length, 1);
    items.update({...state, z: 43, yaw: Math.PI}, false);
    assert.equal(models().length, 0);
    items.update(state, true);
    items.update({ ...state, objects: btoa('\0'.repeat(size ** 2)) }, true);
    assert.equal(models().length, 0);
});

test('compact edits move a selected animal without replacing the other rows', () => {
    const size = 20;
    const map = decodeMap(btoa('\0'.repeat(size*size*3)));
    const world = { root: new Group(), height: () => 0 };
    const geometry = new BoxGeometry();
    const items = liveObjects(map, world, { getObjectByName: () => ({geometry}) });
    const data = new Uint8Array(size*size);
    const from = 15*size+1, dest = 15*180+2;
    data[from] = 44;
    data[8] = 77;
    const state = { x: 2, z: 15, selected: dest };
    items.update({...state, objects:btoa(String.fromCharCode(...data))}, true);
    const knife = world.root.children.find(o => o.userData.id === 76);
    assert.ok(knife);
    const edits = [1,45,0, 1,46,44]; // compact cells 301 and 302
    items.update({...state, objects:btoa(String.fromCharCode(...edits)), objectDelta:true,
        glide:[[dest,dest-1]], glideLeft:.5}, true);
    assert.equal(map.cells[from][3], -1);
    assert.equal(map.cells[from+1][3], 43);
    assert.ok(world.root.children.includes(knife));
    const cat = world.root.children.find(o => o.userData.id === 43);
    assert.equal(cat.position.x, 1.5*TILE);
    assert.equal(world.root.children.find(o => o.geometry?.type === 'RingGeometry').position.x, cat.position.x);
    items.update({...state, objects:btoa('\0'.repeat(size*size))}, false);
    assert.equal(world.root.children.some(o => o.userData.id === 43 || o.userData.id === 76), false);
});

test('animals glide between tiles in the 2.5D view instead of teleporting', () => {
    const size = 48;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]) };
    const world = { root: new Group(), height: () => 0, breathing: undefined, stillMat: undefined };
    const geometry = new BoxGeometry();
    const items = liveObjects(map, world, { getObjectByName: () => ({ geometry }) });
    const state = { x: 24, z: 37, selected: -1 };
    const from = 24 * 180 + 23, to = 24 * 180 + 24;
    map.cells[24 * size + 24][3] = 43;
    const jaguar = () => world.root.children.find(o => o.userData.id === 43);
    const positions = [];
    for (const left of [1, 0.75, 0.5, 0.25, 0]) {
        items.update({ ...state, glide: [[to, from]], glideLeft: left }, false);
        positions.push(jaguar().position.x / 2.56);
    }
    assert.deepEqual(positions, [23, 23.25, 23.5, 23.75, 24]);
});

test('offshore shark glides with the native destination tile', () => {
    const size = 48;
    const map = { size, cells: Array.from({length: size ** 2}, () => [6, 0, 0, -1]) };
    const world = { root: new Group(), height: () => -1, breathing: undefined, stillMat: undefined };
    const geometry = new BoxGeometry();
    const items = liveObjects(map, world, { getObjectByName: () => ({ geometry }) });
    const state = { x: 24, z: 37, selected: -1 };
    const from = 24 * 180 + 23, to = 24 * 180 + 24;
    map.cells[24 * size + 24][3] = 55;
    const shark = () => world.root.children.find(o => o.userData.id === 55);
    const positions = [];
    for (const left of [1, 0.75, 0.5, 0.25, 0]) {
        items.update({ ...state, glide: [[to, from]], glideLeft: left }, false);
        assert.equal(shark().position.y, .025);
        positions.push(shark().position.x / TILE);
    }
    assert.deepEqual(positions, [23, 23.25, 23.5, 23.75, 24]);
});

test('a turn keeps the same animal, settles skipped motion and reopens mid-step on the right tile', async () => {
    const kit = await loadKit();
    const world = {root: new Group(), ground: new Group(), height: (x,z) => (x+z)*.1};
    const make = () => liveObjects(decodeMap(btoa('\0'.repeat(8*8*3))), world, kit);
    const items = make();
    function state(x, z, from, left) {
        const bytes = new Uint8Array(64);
        bytes[z*8+x] = 5; // goat
        const selected = z*180+x;
        return { x: 4, z: 5, selected, objects: btoa(String.fromCharCode(...bytes)),
            glide: [[selected,from]], glideLeft: left };
    }
    const a = 3*180+2, b = a+1;
    items.update(state(3,3,a,.27), true);
    const goat = () => world.root.children.find(o => o.userData.id === 4);
    const original = goat();
    assert.equal(original.rotation.y, Math.PI/2);
    // Miss the first step's end entirely. The next one starts at B and turns south.
    items.update(state(3,4,b,1), false);
    assert.equal(goat(), original);
    assert.equal(goat().rotation.y, Math.PI/2);
    assert.equal(goat().position.z, 3*TILE);
    items.update(state(3,4,b,.92), false);
    assert.ok(goat().rotation.y > 0 && goat().rotation.y < Math.PI/2);
    const mid = state(3,4,b,.6);
    items.update(mid, true);
    assert.equal(goat().rotation.y, 0);
    assert.ok(Math.abs(goat().position.y-.64) < 1e-6);
    const position = goat().position.clone();
    const feet = goat().morphTargetInfluences.slice(0,8);
    world.root.clear();
    const reopened = make();
    reopened.update(mid, false);
    const marker = world.root.children.find(o => o.geometry?.type === 'RingGeometry');
    assert.deepEqual(goat().position, position);
    assert.deepEqual(goat().morphTargetInfluences.slice(0,8), feet, 'stride changed after reopening');
    assert.equal(goat().rotation.y, 0);
    const camera = new PerspectiveCamera(45, 1, .04, 100);
    function tap() {
        world.root.updateMatrixWorld(true);
        const point = goat().position.clone().add(new Vector3(0,.82,0));
        camera.position.copy(point).add(new Vector3(4,2,0));
        camera.lookAt(point);
        camera.updateMatrixWorld();
        assert.equal(reopened.pick(camera,.5,.5), mid.selected);
        assert.equal(marker.position.z, goat().position.z);
        assert.equal(marker.position.x, goat().position.x);
    }
    tap();
    reopened.update({x:4, z:5, selected:mid.selected}, false);
    assert.equal(goat().position.z, 4*TILE);
    assert.ok(goat().morphTargetInfluences.slice(0,8).every(v => v === 0));
    tap();
});

test('two glides share a mesh resource but keep independent phases and stop separately', async () => {
    const kit = await loadKit();
    const world = {root: new Group(), height: () => 0, stillMat: kit.getObjectByName('jaguar').material};
    const items = liveObjects(decodeMap(btoa('\0'.repeat(8*8*3))), world, kit);
    const bytes = new Uint8Array(64);
    bytes[2*8+3] = bytes[4*8+5] = 44;
    const a = 2*180+3, b = 4*180+5;
    const state = {x: 4, z: 5, selected: b};
    items.update({...state, objects: btoa(String.fromCharCode(...bytes)),
        glide: [[a,a-1],[b,b+1]], glideLeft: .7}, true);
    const [east,west] = world.root.children.filter(o => o.userData.id === 43);
    assert.equal(east.geometry, west.geometry);
    assert.equal(east.material, world.stillMat);
    assert.equal(west.material, world.stillMat);
    assert.notDeepEqual(east.morphTargetInfluences.slice(0,8),west.morphTargetInfluences.slice(0,8));
    assert.equal(east.rotation.y, Math.PI/2);
    assert.equal(west.rotation.y, -Math.PI/2);
    items.update({...state, glide:[[b,b+1]], glideLeft:.31}, true);
    assert.equal(east.position.x, 3*TILE);
    assert.ok(east.morphTargetInfluences.slice(0,8).every(v => v === 0));
    assert.equal(west.position.x, 5.31*TILE);
    assert.equal(world.root.children.find(o => o.geometry?.type === 'RingGeometry').position.x, west.position.x);
});

async function loadRig() {
    const { readFile } = await import('node:fs/promises');
    const { GLTFLoader } = await import('three/addons/loaders/GLTFLoader.js');
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    return new GLTFLoader().parseAsync(
        bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
}

async function loadKit() {
    return (await loadRig()).scene;
}

test('every native item except placeholder 95 resolves to a dedicated exported mesh', async () => {
    const { makeObject } = await import('./live.js');
    const scene = await loadKit();
    const seen = new Set();
    const world = { weathered: scene.getObjectByName('tent').material, breathing: null };
    for (let id = 0; id < 120; id++) {
        if (id === 95) continue;
        const mesh = makeObject(id, scene, world);
        assert.ok(!seen.has(mesh.geometry), 'shared model for ' + id);
        seen.add(mesh.geometry);
        assert.ok(mesh.geometry.attributes.color.count > 0);
        assert.equal(!!mesh.getObjectByName('Flames'), id === 16);
        if ([10, 16, 18, 50, 54, 60, 84].includes(id)) assert.equal(mesh.material, world.weathered);
    }
});

test('detailed items keep their original scales and hit surfaces throughout the world', async () => {
    const { makeObject } = await import('./live.js');
    const { finds, itemScale } = await import('./world.js');
    const { Mesh, MeshLambertMaterial, DoubleSide } = await import('three');
    const kit = await loadKit();
    const world = {
        stillMat: new MeshLambertMaterial({side: DoubleSide}),
        weathered: new MeshLambertMaterial({side: DoubleSide}),
    };
    for (const id of [5, 9, 94]) {
        const old = new Mesh(kit.getObjectByName(finds[id]).geometry, world.stillMat);
        old.scale.setScalar(itemScale(id));
        const model = makeObject(id, kit, world);
        assert.notEqual(model.geometry, old.geometry);
        assert.deepEqual(model.scale, old.scale);
        assert.equal(model.material, world.weathered);
        model.geometry.computeBoundingBox();
        const b = model.geometry.boundingBox;
        if (id === 9) assert.ok(b.min.y > -.02 && b.max.x - b.min.x <= 2.56 && b.max.z - b.min.z <= 2.56);
        for (const obj of [old, model]) {
            obj.position.set(1, .2, 1);
            obj.rotation.y = .36;
            obj.updateMatrixWorld();
        }
        let hits = 0;
        for (let i = -10; i <= 10; i++) {
            const ray = new Raycaster(new Vector3(1 + i*.12, 4, 1), new Vector3(0,-1,0));
            const actual = ray.intersectObject(model);
            const expected = ray.intersectObject(old);
            assert.deepEqual(actual.map(h => h.distance), expected.map(h => h.distance));
            assert.ok(actual.every(h => h.object === model));
            hits += actual.length;
        }
        assert.ok(hits > 0);
    }
    assert.ok(kit.getObjectByName('southChest').geometry !== kit.getObjectByName('chest').geometry);
});

test('placed camp items have distinct, grounded 2.5D shapes', async () => {
    const { makeObject } = await import('./live.js');
    const kit = await loadKit();
    const { Box3 } = await import('three');
    const seen = new Set();
    for (const id of [9, 10, 15, 16, 34, 50, 60, 82, 85, 87, 88, 117]) {
        const box = new Box3().setFromObject(makeObject(id, kit, {}));
        assert.ok(box.min.y > -0.02, `id ${id} sinks below ground: ${box.min.y}`);
        assert.ok(box.max.x - box.min.x <= 2.56 && box.max.z - box.min.z <= 2.56,
            `id ${id} overflows its tile`);
        assert.ok(id === 60 || box.max.y > 0.4, `id ${id} is too flat`);
        const key = [box.min, box.max].flatMap(v => [v.x, v.y, v.z].map(n => n.toFixed(2))).join(',');
        assert.ok(!seen.has(key), `id ${id} reuses another item's shape`);
        seen.add(key);
    }
});

test('campfires share one flame mesh design, keep their tap target and move the light on removal', async () => {
    const size = 9;
    const map = decodeMap(btoa('\0'.repeat(3 * size * size)));
    const world = { root: new Group(), ground: new Group(), height: () => 0, hearth: new Vector2() };
    const items = liveObjects(map, world, await loadKit());
    const tiles = new Uint8Array(size * size);
    tiles[4 * size + 4] = tiles[4 * size + 6] = 16 + 1;
    function sync() {
        items.update({ x: 4, z: 4, selected: -1, objects: btoa(String.fromCharCode(...tiles)) }, true);
        world.root.updateMatrixWorld(true);
    }
    sync();
    const fires = world.root.children.filter(o => o.userData.id === 16);
    assert.equal(fires.length, 2);
    const [a, b] = fires.map(fire => fire.getObjectByName('Flames'));
    assert.equal(a.geometry, b.geometry);
    assert.equal(a.material, b.material);
    assert.equal(a.castShadow, false);
    assert.ok(a.geometry.index.count / 3 <= 448, 'exceeds the previous flame triangle budget');
    assert.deepEqual(world.hearth.toArray(), [4 * TILE, 4 * TILE]);
    const camera = new PerspectiveCamera(40, 1, .05, 30);
    camera.position.set(4 * TILE, 3, 4 * TILE + 3);
    camera.lookAt(4 * TILE, .5, 4 * TILE);
    camera.updateMatrixWorld(true);
    assert.equal(items.pick(camera, .5, .5), 4 * 180 + 4);
    tiles[4 * size + 4] = 0;
    sync();
    assert.deepEqual(world.hearth.toArray(), [6 * TILE, 4 * TILE]);
    tiles[4 * size + 6] = 0;
    sync();
    assert.deepEqual(world.hearth.toArray(), [-100, -100]);
});

test('the first frame without a glide settles the animal on its selectable tile', () => {
    const size = 48;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]) };
    const world = { root: new Group(), height: () => 0 };
    const geometry = new BoxGeometry();
    const items = liveObjects(map, world, { getObjectByName: () => ({ geometry }) });
    const state = { x: 24, z: 37, selected: -1 };
    map.cells[24 * size + 24][3] = 4;
    items.update({ ...state, glide: [[24*180+24,24*180+23]], glideLeft: .31 }, true);
    const goat = world.root.children.find(o => o.userData.id === 4);
    assert.ok(goat.position.x < 24*2.56);
    items.update(state, true);
    assert.equal(goat.position.x, 24*2.56);
    assert.equal(goat.position.y, .025);
    assert.equal(goat.rotation.z, 0);
});

test('both log sizes use distinct grounded meshes with bark and light end grain', async () => {
    const scene = await loadKit();
    const size = 8;
    const map = { size, cells: Array.from({length: size ** 2}, () => [0, 0, 0, -1]) };
    const world = { root: new Group(), height: () => 0, bark: scene.getObjectByName('log').material };
    map.cells[10][3] = 11;
    map.cells[12][3] = 93;
    liveObjects(map, world, scene).update({x: 2, z: 2, selected: -1}, false);
    const logs = [11, 93].map(id => world.root.children.find(child => child.userData.id === id));
    assert.notEqual(logs[0].geometry, logs[1].geometry);
    assert.ok(logs[1].scale.x > logs[0].scale.x);
    for (const log of logs) {
        assert.equal(log.material, world.bark);
        const { position, color } = log.geometry.attributes;
        const ends = new Set();
        for (let i = 0; i < position.count; i++) {
            if (Math.abs(position.getX(i)) > .65 && color.getX(i) > .7 && color.getY(i) > .35)
                ends.add(Math.sign(position.getX(i)));
        }
        assert.equal(ends.size, 2);
        log.geometry.computeBoundingBox();
        assert.ok(Math.abs(log.geometry.boundingBox.min.y) < .07);
    }
});

test('sustained slow frames lower resolution, pauses and short spikes do not', async () => {
    const {resolutionControl} = await import('./resolution.js');
    const control = resolutionControl();
    function feed(n,ms){for(let i=0;i<n;i++) control.sample(ms);}
    feed(59,30); feed(1,500); feed(60,16.7);
    assert.equal(control.scale,1);
    feed(180,25);
    assert.equal(control.scale,.75);
    feed(300,16.7);
    assert.equal(control.scale,.75);
    feed(420,16.7);
    assert.equal(control.scale,1);
});

test('real rig switches bare knees, trouser hems and footwear independently', async () => {
    const { lowerWardrobe } = await import('./castaway.js');
    const hero = (await loadKit()).getObjectByName('Robinson');
    const wear = lowerWardrobe(hero), boots = hero.getObjectByName('Boots');
    const colors = name => hero.getObjectByName(name).geometry.attributes.color.array.slice();
    wear(-1,-1);
    assert.equal(boots.visible,false);
    const legs = colors('Trousers_and_limbs'), hem = colors('Beach');
    wear(109,103);
    assert.equal(boots.visible,true);
    assert.notDeepEqual(colors('Trousers_and_limbs'),legs);
    assert.notDeepEqual(colors('Beach'),hem);
    const straw = colors('Boots');
    wear(107,103);
    assert.notDeepEqual(colors('Boots'),straw);
    wear(-1,-1);
    assert.equal(boots.visible,false);
    assert.deepEqual(colors('Trousers_and_limbs'),legs);
    assert.deepEqual(colors('Beach'),hem);
});

test('forward cache prepares eight rows ahead without drawing and reuses the tile', () => {
    const size = 72;
    const map = {size, cells:Array.from({length:size*size},()=>[0,0,0,-1])};
    const world = {root:new Group(),height:()=>0};
    const geometry = new BoxGeometry();
    let reads = 0;
    const items = liveObjects(map,world,{getObjectByName(){reads++;return {geometry};}});
    const state = {x:23,z:57,selected:-1,yaw:0};
    map.cells[9*size+23][3] = 3;
    const before = reads;
    items.update(state,false);
    assert.ok(reads>before);
    const warmed = reads;
    const drawn = () => world.root.children.some(m=>m.userData.tz===9);
    assert.equal(drawn(),false);
    items.update({...state,z:49},false);
    assert.equal(drawn(),true);
    assert.equal(reads,warmed);
});

test('soft lighting preserves painted vertices, rig and triangle counts', async () => {
    const { softenIsland } = await import('./soft-light.js');
    const kit = await loadKit();
    const parts = ['Face', 'Trousers_and_limbs', 'canopy', 'southPalm'].map(name => {
        const g = kit.getObjectByName(name).geometry;
        return { name, g, normal: g.attributes.normal.clone(), index: g.index.array.slice(),
            fixed: ['position','color','skinWeight','skinIndex'].filter(key => g.attributes[key])
                .map(key => [key, g.attributes[key].array.slice()]) };
    });
    softenIsland(kit);
    for (const { name, g, normal, index, fixed } of parts) {
        assert.deepEqual(g.index.array, index);
        for (const [key, data] of fixed) assert.deepEqual(g.attributes[key].array, data);
        let changed = 0;
        const before = new Vector3(), after = new Vector3();
        for (let i = 0; i < normal.count; i++) {
            before.fromBufferAttribute(normal, i);
            after.fromBufferAttribute(g.attributes.normal, i);
            assert.ok(Math.abs(after.length() - 1) < .001, name);
            assert.ok(before.dot(after) > .4, name);
            if (before.dot(after) < .999) changed++;
        }
        assert.ok(changed > 0, name);
    }
});

test('walk starts immediately and keeps the supporting sole near ground throughout the stride', async () => {
    const { AnimationMixer, AnimationClip } = await import('three');
    const { groundedWalk, finishCastaway, lowerWardrobe } = await import('./castaway.js');
    const { scene, animations } = await loadRig();
    const hero = scene.getObjectByName('Robinson');
    const original = AnimationClip.findByName(animations, 'Walk');
    const walk = groundedWalk(original);
    assert.ok(Math.abs(walk.duration - 1) < 1e-6);
    assert.ok(original.duration > walk.duration);
    const hat = finishCastaway(hero);
    const locks = hero.getObjectByName('HairAndBeard');
    assert.equal(locks.parent, hat.parent);
    assert.equal(locks.parent.parent.name, 'Head');
    const dress = lowerWardrobe(hero);
    const mixer = new AnimationMixer(hero);
    mixer.clipAction(walk).play();
    const point = new Vector3();
    for (const [part, shoes] of [['Beach', -1], ['Boots', 107]]) {
        dress(shoes, -1);
        const mesh = hero.getObjectByName(part);
        const feet = mesh.geometry.attributes.position;
        for (let frame = 0; frame < 48; frame++) {
            mixer.setTime(frame / 48);
            hero.updateMatrixWorld(true);
            mesh.skeleton.update();
            let sole = Infinity;
            for (let i = 0; i < feet.count; i++) {
                if (feet.getY(i) < .3) sole = Math.min(sole, mesh.getVertexPosition(i, point).y);
            }
            // The renderer lowers the root by .012 relative to the terrain.
            assert.ok(Math.abs(sole - .012) < .025, part + ' frame ' + frame + ' height ' + sole);
        }
    }
});

test('shirt and footwear hide only the matching bare skin and restore it on removal', async () => {
    const { lowerWardrobe } = await import('./castaway.js');
    const hero = (await loadKit()).getObjectByName('Robinson');
    const dress = lowerWardrobe(hero);
    const beach = hero.getObjectByName('Beach');
    const { index, attributes, drawRange } = beach.geometry;
    for (const [shirt, shoes] of [[true,false],[true,true],[false,true],[false,false]]) {
        dress(shoes ? 107 : -1, -1, shirt ? 1 : -1);
        assert.equal(hero.getObjectByName('Linen').visible, shirt);
        assert.equal(hero.getObjectByName('Boots').visible, shoes);
        assert.equal(beach.visible, !(shirt && shoes));
        for (let i = 0; i < index.count; i++) {
            const covered = attributes.position.getY(index.getX(i)) > .7 ? shirt : shoes;
            assert.equal(i >= drawRange.start && i < drawRange.start + drawRange.count, !covered);
        }
    }
});

test('all four headpieces and shirt dyes switch on the animated Robinson rig', async () => {
    const {lowerWardrobe,finishCastaway}=await import('./castaway.js');
    const kit=await loadKit(), hero=kit.getObjectByName('Robinson');
    const wear=lowerWardrobe(hero), hat=finishCastaway(hero,kit);
    const hats=new Set(), dyes=new Set();
    for(let i=0;i<4;i++){
        hat.userData.equip(111+i);
        hats.add(hat.geometry);
        wear(-1,-1,99+i);
        const colors=hero.getObjectByName('Linen').geometry.attributes.color;
        dyes.add(colors.array.join(','));
    }
    assert.equal(hats.size,4);
    assert.equal(dyes.size,4);
});

test('boarding switches between the sail and plain deck without rebuilding the scene', async () => {
    const kit = await loadKit();
    const world = { root: new Group(), height: () => 0 };
    const map = {size: 8, cells: Array.from({length: 64}, () => [6,0,0,-1])};
    const items = liveObjects(map, world, kit);
    for (const [raftArt, name] of [[138, 'sailRaft'], [94, 'southRaft'], [undefined, 'southRaft']]) {
        items.update({x:4, z:4, selected:-1, yaw:0, face:0, afloat:true, raftArt}, false);
        assert.ok(world.root.children.some(o => o.visible && o.geometry === kit.getObjectByName(name).geometry));
    }
});

test('distant foliage stays indexed, painted and inexpensive in all six batches', async () => {
    const { distantPlant } = await import('./horizon.js');
    for (const [name, budget] of Object.entries({
        canopy: 340, southPalm: 270, bamboo: 140, fern: 48, flower: 72, fronds: 72,
    })) {
        const mesh = distantPlant(name);
        const count = mesh.attributes.position.count;
        assert.ok(mesh.index.count > 0 && mesh.index.count <= 3 * budget, name);
        assert.equal(mesh.index.count % 3, 0);
        assert.ok(mesh.index.array.every(i => i < count), name);
        for (const attr of ['position','normal','color']) {
            assert.equal(mesh.attributes[attr].count, count);
            assert.ok(mesh.attributes[attr].array.every(Number.isFinite), name);
        }
        mesh.computeBoundingBox();
        assert.ok(mesh.boundingBox.min.y <= .01 && mesh.boundingBox.max.y > .4, name);
        mesh.dispose();
    }
});

test('each camera submits only the tree layers in range with one moving shadow caster', async () => {
    const { scenery, createMap } = await import('./world.js');
    const kit = await loadKit();
    growFlora(kit);
    const cells = Array.from({length: 72**2}, () => [11,0,0,-1,0]);
    cells[5*72 + 4][1] = 33;
    cells[5*72 + 5][1] = 5;
    globalThis.ANDROID_GAME = true;
    let world;
    try {
        world = scenery(createMap('island', cells), kit, {value:0}, {value:new Vector3(1,1,1)});
        const camera = new PerspectiveCamera(50, 1.8, .04, 150);
        function check(distance, aspect, expected, heroZ = 5) {
            camera.aspect = aspect;
            camera.updateProjectionMatrix();
            camera.position.set(4.5*TILE, 3, 5*TILE + distance);
            camera.updateMatrixWorld();
            world.center(4.5, heroZ, camera);
            for (const name of ['canopy','southPalm']) {
                const layers = ['', '-branches', '-leaves', '-far'].map(s => world.root.getObjectByName(name+s));
                assert.deepEqual(layers.map(m => m.count), expected, name + ' at ' + distance);
                assert.deepEqual(layers.map(m => m.castShadow), [true,false,false,false]);
                assert.ok(layers[3].geometry.index.count / 3 <= 340);
                for (const m of layers.slice(1,3)) {
                    assert.equal(m.material, layers[0].material);
                    if (m.count) assert.deepEqual(m.instanceMatrix.array, layers[0].instanceMatrix.array);
                }
            }
        }
        check(14, 1.8, [1,1,1,0]);
        check(24, 1.8, [1,1,0,0]);
        check(24, .5, [1,1,1,0]);
        check(36, .5, [1,0,0,0]);
        check(40, 1.8, [0,0,0,1], 17);
        check(156, 1.8, [0,0,0,1], 65);
        check(172, 1.8, [0,0,0,0], 71);
        check(14, 1.8, [1,1,1,0]);
    } finally {
        world?.dispose();
        delete globalThis.ANDROID_GAME;
    }
});
