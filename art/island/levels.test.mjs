import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { BufferAttribute, BufferGeometry, DirectionalLight, Matrix4, PerspectiveCamera, Vector3 } from 'three';
import { BAND, levelsAt, markLevel, share, slackAt, swapLevels } from './levels.js';
import { cameraTravel } from './terrain-window.js';
import { TILE } from './landscape.js';
import { tiers } from './quality.js';
import { unitPixels } from './detail.js';
import './trees.js';
import { farPlants, horizonPlants, plantShape } from './plant-shapes.js';

async function loadKit() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    return (await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '')).scene;
}

test('two models of a plant share its pixels between them, and one always stands there', () => {
    for (const tier of Object.values(tiers)) for (const limits of Object.values(tier.detail)) {
        const [first, second] = limits;
        assert.ok(first > second * BAND * 1.1, 'never three models at once');
        for (let seen = 1; seen < 90; seen += .25) {
            const bits = levelsAt(seen, limits), shown = [1, 2, 4].map(bit => !!(bits & bit)), far = share(seen, first), horizon = share(seen, second);
            // A model that owns any pixel here has been submitted.
            assert.ok(far === 1 || shown[0], `full at ${seen}`);
            assert.ok(far === 0 || horizon === 1 || shown[1], `less at ${seen}`);
            assert.ok(horizon === 0 || shown[2], `least at ${seen}`);
            assert.ok(shown.some(Boolean) && !shown.every(Boolean));
        }
    }
    assert.ok(share(20, 20) > .999 && share(20 * BAND, 20) < .001);
    // Only the full model far from every limit: nothing is drawn twice up close.
    assert.deepEqual(levelsAt(200, [27, 12]), 1);
    assert.deepEqual(levelsAt(4, [27, 12]), 4);
});

test('the limits travel with the geometry and the shader dithers between them', () => {
    const geometry = new BufferGeometry();
    geometry.setAttribute('position', new BufferAttribute(new Float32Array(9), 3));
    markLevel(geometry, 27, 12);
    assert.deepEqual([...geometry.attributes.swap.array], [27, 12, 27, 12, 27, 12]);
    const unit = { value: 700 }, shader = { uniforms: {}, vertexShader: '#include <begin_vertex>', fragmentShader: '#include <color_fragment>' };
    swapLevels(shader, unit);
    assert.equal(shader.uniforms.unit, unit);
    assert.match(shader.vertexShader, /flat varying vec2 shown/);
    assert.match(shader.fragmentShader, /turn < shown\.x \|\| turn >= shown\.y\) discard/);
});

test('no gap opens in a plant while the camera goes on with the chosen models', () => {
    for (const { detail } of Object.values(tiers)) for (const limits of Object.values(detail)) for (let depth = 2.2; depth < 90; depth *= 1.07)
        for (const tall of [.3, .8, 2, 5]) {
            const pixels = 900 * tall, bits = levelsAt(pixels / depth, limits, slackAt(depth));
            for (const moved of [-cameraTravel, cameraTravel]) {
                const seen = pixels / (depth + moved), far = share(seen, limits[0]), horizon = share(seen, limits[1]);
                if (far < 1) assert.ok(bits & 1, `full model at ${depth}`);
                if (far > 0 && horizon < 1) assert.ok(bits & 2, `second model at ${depth}`);
                if (horizon > 0) assert.ok(bits & 4, `third model at ${depth}`);
            }
        }
});

// The outline that tells one shape from another: how far it reaches each way.
function outline(geometry, sectors = 16) {
    const { position } = geometry.attributes, reach = new Float32Array(sectors);
    let top = 0;
    for (let i = 0; i < position.count; i++) {
        const [x, y, z] = [position.getX(i), position.getY(i), position.getZ(i)], k = Math.floor((Math.atan2(z, x) / Math.PI + 1) * .4999 * sectors);
        reach[k] = Math.max(reach[k], Math.hypot(x, z));
        top = Math.max(top, y);
    }
    return { reach, top };
}

test('the far model has the outline of the full one on every side', () => {
    for (const name of farPlants) {
        const full = outline(plantShape(name, 0)), far = outline(plantShape(name, 1));
        assert.ok(Math.abs(full.top - far.top) < .12 * full.top, `${name} is ${full.top} and ${far.top} tall`);
        const wide = Math.max(...full.reach);
        full.reach.forEach((reach, k) => assert.ok(Math.abs(reach - far.reach[k]) < .3 * wide,
            `${name} reaches ${reach.toFixed(2)} and ${far.reach[k].toFixed(2)} in sector ${k}`));
    }
    for (const name of ['southPalm', 'treeFern', 'treeBanana', 'fern', 'fronds', 'flower']) assert.ok(horizonPlants.includes(name), name);
});

test('the size on the screen picks the model of a tree, wherever Robinson stands', async () => {
    const { scenery, createMap } = await import('./world.js');
    const kit = await loadKit(), size = 124, matrix = new Matrix4();
    const cells = Array.from({ length: size ** 2 }, () => [11, 0, 0, -1, 0]);
    cells[15 * size + 60][1] = 5;
    // The sun shines on the other end of the island: nothing here casts a shadow.
    const sun = new DirectionalLight();
    sun.position.set(9, 12, 6);
    sun.shadow.camera.right = 14;
    globalThis.ANDROID_GAME = true;
    let world;
    try {
        world = scenery(createMap('island', cells), kit, { value: 0 }, { value: new Vector3(1, 1, 1) });
        const height = 1264, camera = new PerspectiveCamera(50, .5, .04, 440), meshes = ['', '-far', '-speck'].map(end => world.root.getObjectByName('southPalm' + end));
        const [first, second] = tiers.medium.detail.tree;
        const at = distance => {
            camera.position.set(60 * TILE, 3, 15 * TILE + distance);
            camera.updateMatrixWorld();
            world.center(60, Math.min(120, 15 + distance / TILE), camera, sun, height);
            return meshes.map(mesh => mesh.count);
        };
        assert.deepEqual(at(10), [1, 0, 0]);
        meshes[0].getMatrixAt(0, matrix);
        const tall = Math.hypot(...matrix.elements.slice(4, 7)), distanceOf = seen => unitPixels(camera, height) * tall / seen;
        assert.deepEqual(at(distanceOf(first * 1.4)), [1, 0, 0]);
        assert.deepEqual(at(distanceOf(first * 1.08)), [1, 1, 0], 'both while one turns into the other');
        assert.deepEqual(at(distanceOf((first + second) / 2)), [0, 1, 0]);
        assert.deepEqual(at(distanceOf(second * .8)), [0, 0, 1]);
        for (const mesh of meshes.slice(1)) {
            assert.equal(mesh.material, meshes[0].material);
            assert.equal(mesh.userData.casters, 0);
        }
        assert.ok(meshes[1].receiveShadow, 'the crown keeps its shade');
        // In the light every tree casts one shadow, whichever models show it.
        sun.target.position.set(60 * TILE, 0, 15 * TILE);
        sun.position.add(sun.target.position);
        for (const seen of [first * 1.4, first * 1.08, (first + second) / 2, second * 1.08, second * .8]) {
            camera.position.set(60 * TILE, 3, 15 * TILE + distanceOf(seen));
            camera.updateMatrixWorld();
            world.center(60, 15.4 + seen * 1e-6, camera, sun, height);
            assert.equal(meshes.reduce((n, mesh) => n + mesh.userData.casters, 0), 1, `seen at ${seen}`);
            for (const mesh of meshes) assert.ok(mesh.userData.casters <= mesh.count);
        }
    } finally {
        world?.dispose();
        delete globalThis.ANDROID_GAME;
    }
});
