import { softenIsland } from './soft-light.js';
import { dressCastaway, refineCastaway, refineWildlife } from './refine.js';
import { trimCastaway } from './attire.js';
import { leafPicture } from './leaf-paint.js';
import { plantShape } from './plant-shapes.js';
import { quality } from './quality.js';
import { postPipeline } from './post.js';
import { atmosphere } from './air.js';
import { buildStructures } from './structures.js';
import { resolutionControl } from './resolution.js';
import { gradeRenderer } from './grade.js';
import { fireClock, updateFirelight } from './fire.js';
import { finishCastaway, groundedWalk, lowerWardrobe } from './castaway.js';
import { daylight } from './daylight.js';
import { followCamera, followFocus, travelHeading } from './follow.js';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { createMap, scenery, isPalm, decoration, randomAt } from './world.js';
import { sky, TILE } from './landscape.js';
import { overhead } from './overhead.js';
import { decodeMap, liveObjects } from './live.js';

const $ = (selector) => document.querySelector(selector);
const canvas = $('#sea'),
    flat = $('#flat'),
    panel = $('#places');
const key = new Set();
const stick = new T.Vector2();
const time = { value: 0 };
const light = daylight();
// A bluer sky and warmer bounce than before, with more of the light coming
// from the sun: shadows read as cool shade instead of a grey wash.
const fill = new T.HemisphereLight(0xd3e9ff, 0xe8bf94, 1.47);
const player = { x: 7, z: 147, step: 0, moving: false, face: 1.04 };
let yaw = 1.27,
    pitch = 0.2,
    first = false,
    tilt = 0, viewRows = 15,
    overheadMode = false,
    atWreck = false;
let map, world, renderFlat, renderer, scene, camera, hero, hat, mixer, walk, idle, sun;
const stops = [
    ['Kezdőpart', 7, 147, 1.27],
    ['Tábor', 24, 129, 2],
    ['Nyugati híd', 13, 90, 1.35],
    ['Törött tutaj', 94, 94, -0.4],
    ['Dzsungel', 36, 22, 1.3],
    ['Jaguár', 130, 126, 0.5],
    ['Kalózhajóroncs', 152, 30, 0.24],
    ['Uszadék-öböl', 12, 10, 0.12, 'cove'],
];

let post, air;
const resolution = resolutionControl(quality.scales);
let baseRatio;
function size() {
    const ratio = Math.min(devicePixelRatio, quality.pixelRatio, Math.sqrt(quality.pixels / (innerWidth * innerHeight)));
    baseRatio = ratio;
    renderer.setPixelRatio(ratio * resolution.scale);
    renderer.setSize(innerWidth, innerHeight, false);
    camera.aspect = innerWidth / innerHeight;
    camera.fov = camera.aspect < 0.82 ? 57 : 47;
    camera.updateProjectionMatrix();
    if (flat) {
        flat.width = canvas.width;
        flat.height = canvas.height;
    }
}

function controls() {
    const dial = $('#stick');
    let thumb, drag;
    function joystick(e) {
        const { left, top, width, height } = dial.getBoundingClientRect();
        const radius = width * 0.32;
        stick
            .set((e.clientX - left - width / 2) / radius, (e.clientY - top - height / 2) / radius)
            .clampLength(0, 1);
        $('#nub').style.transform = `translate(${stick.x * radius}px,${stick.y * radius}px)`;
    }
    dial.onpointerdown = (e) => {
        if (thumb != null) return;
        thumb = e.pointerId;
        dial.setPointerCapture(thumb);
        joystick(e);
    };
    dial.onpointermove = (e) => {
        if (e.pointerId === thumb) joystick(e);
    };
    dial.onlostpointercapture = () => {
        stick.set(0, 0);
        thumb = undefined;
        $('#nub').style.transform = '';
    };
    canvas.onpointerdown = (e) => {
        canvas.setPointerCapture(e.pointerId);
        drag = { id: e.pointerId, x: e.clientX, y: e.clientY };
    };
    canvas.onpointermove = (e) => {
        if (e.pointerId !== drag?.id) return;
        yaw -= (e.clientX - drag.x) * 0.006;
        pitch = T.MathUtils.clamp(pitch + (e.clientY - drag.y) * 0.005, first ? -0.95 : 0.04, 1.14);
        drag.x = e.clientX;
        drag.y = e.clientY;
    };
    canvas.onlostpointercapture = () => (drag = null);
    function switchMode() {
        overheadMode = !overheadMode;
        canvas.hidden = overheadMode;
        flat.hidden = !overheadMode;
        $('#view span').textContent = overheadMode ? '3D nézet' : 'Felülnézet';
        $('#look').hidden = $('#drag').hidden = overheadMode;
        $('#view').setAttribute('aria-pressed', String(overheadMode));
    }
    $('#view').onclick = switchMode;
    $('#look').onclick = () => {
        first = !first;
        pitch = first ? 0.07 : 0.15;
        $('#look').title = first ? 'Külső nézet' : 'Belső nézet';
        $('#look').setAttribute('aria-label', $('#look').title);
        $('#look').setAttribute('aria-pressed', String(first));
    };
    function close() {
        panel.hidden = true;
        $('#location').setAttribute('aria-expanded', 'false');
    }
    $('#location').onclick = () => {
        panel.hidden = !panel.hidden;
        $('#location').setAttribute('aria-expanded', String(!panel.hidden));
    };
    for (const place of stops) {
        const button = document.createElement('button');
        button.textContent = place[0];
        button.onclick = () => {
            visit(place);
            close();
        };
        panel.append(button);
    }
    document.addEventListener('pointerdown', (e) => {
        if (!e.target.closest('nav')) close();
    });
    addEventListener('keydown', (e) => {
        key.add(e.code);
        if (e.code === 'Escape') close();
        if (e.code === 'KeyV' && !e.repeat) switchMode();
    });
    addEventListener('keyup', (e) => key.delete(e.code));
    addEventListener('blur', () => {
        key.clear();
        dial.onlostpointercapture();
        drag = null;
    });
    addEventListener('resize', size);
}

function visit([name, x, z, angle, area = 'island']) {
    if (map?.area !== area) {
        if (world) {
            scene.remove(world.root);
            world.dispose();
        }
        map = createMap(area);
        world = scenery(map, kit, time, light.tone, light);
        scene.add(world.root);
    }
    // Always stand next to the exhibit on an actual walkable tile.
    const options = [];
    for (let dz = -6; dz <= 6; dz++)
        for (let dx = -6; dx <= 6; dx++) {
            if (map.cell(x + dx, z + dz)?.[5]) options.push([x + dx, z + dz]);
        }
    const distance = ([px, pz]) => Math.hypot(px - x, pz - z);
    options.sort((a, b) => distance(a) - distance(b));
    const [px, pz] = options[0];
    player.x = px;
    player.z = pz;
    player.face = angle - 0.35;
    yaw = distance(options[0]) > 0 ? Math.atan2(px - x, pz - z) + 0.71 : angle;
    atWreck = map.cell(x, z)[3] === 18;
    if (atWreck) yaw -= 0.37;
    pitch = first ? 0.07 : 0.15;
    $('#location span').textContent = name;
    for (const button of panel.children)
        button.setAttribute('aria-current', String(button.textContent === name));
}

function move(dt) {
    const held = (a, b) => Number(key.has(a) || key.has(b));
    const dx = stick.x + held('KeyD', 'ArrowRight') - held('KeyA', 'ArrowLeft');
    const dz = stick.y + held('KeyS', 'ArrowDown') - held('KeyW', 'ArrowUp');
    const distance = Math.min(1, Math.hypot(dx, dz));
    const direction = (overheadMode ? 0 : yaw) + Math.atan2(dx, dz);
    const x = player.x,
        z = player.z;
    if (distance > 0.11) {
        const stride = dt * distance * 1.72;
        const nx = x + stride * Math.sin(direction),
            nz = z + stride * Math.cos(direction);
        if (map.cell(nx, z)?.[5]) player.x = nx;
        if (map.cell(player.x, nz)?.[5]) player.z = nz;
        player.face = direction;
    }
    player.moving = x !== player.x || z !== player.z;
    if (player.moving) {
        player.step += dt * 12;
        atWreck = false;
    }
}

let shadowFrame = 0;
const shadowRight = new T.Vector3(), shadowUp = new T.Vector3();
// Push the wide shadow toward what the camera sees, in whole texels of the
// map, so leaf shadows hold still while Robinson walks.
function centreShadow() {
    const at = sun.target.position, reach = quality.shadowReach * .42 * tilt;
    at.x -= Math.sin(yaw) * reach;
    at.z -= Math.cos(yaw) * reach;
    const texel = 2 * quality.shadowReach / quality.shadowMap;
    shadowRight.crossVectors(T.Object3D.DEFAULT_UP, light.direction.value).normalize();
    shadowUp.crossVectors(light.direction.value, shadowRight);
    for (const axis of [shadowRight, shadowUp]) {
        const along = at.dot(axis);
        at.addScaledVector(axis, Math.round(along / texel) * texel - along);
    }
}

const focus = new T.Vector3();
const aim = new T.Vector3(),
    offset = new T.Vector3();
function update3D(dt) {
    const { x, z, face, moving } = player;
    const fireDistanceSq = (x - world.hearth.x / TILE) ** 2 + (z - world.hearth.y / TILE) ** 2;
    updateFirelight(light.tone.value.r, fireDistanceSq);
    const h = player.afloat ? (player.raftArt === 138 ? .31 : .46) : map.cell(x, z)?.[4] ? 0.43 : world.height(x, z);
    hero.position.set(x * TILE, h - 0.012, z * TILE);
    hero.visible = !first;
    hero.rotation.y = ANDROID_GAME ? player.heading : face;
    const weight = T.MathUtils.damp(walk.getEffectiveWeight(), Number(moving), 13, dt);
    walk.setEffectiveWeight(weight);
    idle.setEffectiveWeight(1 - weight);
    mixer.update(dt);
    aim.copy(hero.position);
    aim.y += first ? 1.96 : atWreck ? 2.26 : 1.18;
    offset.set(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    if (ANDROID_GAME) {
        followFocus(focus, hero.position, tilt, dt);
        followCamera(camera, focus, yaw, tilt, viewRows);
        // Preserve contrast as the camera moves farther behind the hero.
        const weatherFog = player.weather === 4 ? 2.6 : player.weather === 3 ? 1.7
            : player.weather === 2 ? 1.35 : 1;
        // Keep the clearer horizon limited to fair weather.
        const visibility = weatherFog === 1 ? quality.fairFog : Math.max(1, quality.fairFog);
        scene.fog.density = (camera.aspect < 1 ? .011 : .012) * tilt * weatherFog * visibility;
        world.focus.copy(hero.position);
        world.focus.y += 1.15;
    } else if (first) {
        camera.position.copy(aim);
        camera.lookAt(aim.sub(offset));
    } else {
        let radius = camera.aspect < 0.82 ? 5.35 : 6.25;
        if (atWreck) radius += 3.8;
        for (let d = 0.8; d < radius; d += 0.22) {
            const u = x + (offset.x * d) / TILE,
                v = z + (offset.z * d) / TILE;
            const tile = map.cell(u, v);
            if (!tile) continue;
            const [ground, plant, rock, id] = tile;
            const near = Math.hypot(u - Math.round(u), v - Math.round(v));
            // Trunks and bamboo stems are solid; only low plants may pass the lens.
            const kind = plant ? decoration(plant, ground, randomAt(Math.round(u), Math.round(v))) : null;
            const woody = kind === 'canopy' || kind === 'bamboo' || kind === 'palm';
            // Low foliage fades along the sightline (world.js), so only trees,
            // bamboo, boulders and the wreck pull the camera in.
            if (
                (woody && near < (isPalm(plant) ? 0.27 : 0.42)) ||
                (rock && near < 0.39 && aim.y + offset.y * d < world.height(u, v) + 1.55) ||
                id === 18
            ) {
                radius = Math.max(2, d - 0.35);
                break;
            }
        }
        const shoulder = camera.aspect < 0.82 ? 0.21 : 0.54;
        aim.x += shoulder * Math.cos(yaw);
        aim.z -= shoulder * Math.sin(yaw);
        camera.position.copy(aim).addScaledVector(offset, radius);
        camera.lookAt(aim);
        world.focus.copy(hero.position);
        world.focus.y += 1.15;
    }
    const qaCenterStart = qaTiming ? performance.now() : 0;
    world.center(x, z, ANDROID_GAME ? camera : null);
    if (qaTiming) qaTiming.centerMs = performance.now() - qaCenterStart;
    sun.target.position.copy(hero.position);
    if (quality.ultra) centreShadow();
    sun.position.copy(sun.target.position).addScaledVector(light.direction.value, quality.shadowDistance);
    // The low tier reuses the shadow map for every other frame.
    if (quality.shadowEvery > 1) renderer.shadowMap.needsUpdate = !(shadowFrame++ % quality.shadowEvery);
    air?.update(hero.position, time.value, dt, player.weather);
    const qaRenderStart = qaTiming ? performance.now() : 0;
    if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);
    else renderer.render(scene, camera);
    if (qaTiming) {
        // CPU-side return only; this does not prove GPU completion.
        qaTiming.renderMs = performance.now() - qaRenderStart;
        qaTiming.calls = renderer.info.render.calls;
        qaTiming.triangles = renderer.info.render.triangles;
    }
}

let last = 0;
function frame(now) {
    const dt = Math.min(0.09, (now - last) / 1000);
    last = now;
    time.value += dt;
    fireClock.value = time.value;
    move(dt);
    $('#needle').style.transform = `rotate(${overheadMode ? 0 : yaw}rad)`;
    if (overheadMode) renderFlat(map, player);
    else update3D(dt);
    requestAnimationFrame(frame);
}

let kit;
// QA measurement state; only created when a state carries qa sequence
// numbers, which only the .qatest package sends while recording.
let qaTiming = null;
let qaSamples = null;
async function start() {
    renderer = new T.WebGLRenderer({ canvas, antialias: !quality.ultra, alpha: false });
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = T.PCFSoftShadowMap;
    renderer.shadowMap.autoUpdate = quality.shadowEvery === 1;
    gradeRenderer(renderer);
    if (quality.ultra) post = postPipeline(renderer, light);
    // Last frame's draw calls and triangles, read by tools/shoot*.cjs.
    window.islandInfo = () => ({ ...renderer.info.render });
    scene = new T.Scene();
    scene.fog = new T.FogExp2(0xaedfd9, 0.026);
    camera = new T.PerspectiveCamera(47, 1, 0.04, 320);
    size();
    const loader = new GLTFLoader();
    const loading = ANDROID_GAME
        ? loader.loadAsync('./Crusoe.glb')
        : loader.parseAsync(Uint8Array.from(atob(ASSETS.models), (c) => c.charCodeAt(0)).buffer, '');
    // Prepare shared detail during the model fetch, outside the terrain reset.
    leafPicture();
    plantShape('canopy');
    plantShape('southPalm');
    const gltf = await loading;
    if (!ANDROID_GAME) renderFlat = await overhead(flat);
    kit = gltf.scene;
    softenIsland(kit);
    buildStructures(kit);
    hero = kit.getObjectByName('Robinson');
    refineCastaway(hero);
    trimCastaway(hero);
    dressCastaway(hero, light.tone);
    // Hair locks, beard and the straw hat, as in the game; the preview shows the bandana.
    hat = finishCastaway(hero, kit);
    hat.visible = false;
    refineWildlife(kit, ['jaguar', 'goat', 'peccary', 'porcupine', 'gator', 'turtle', 'iguana', 'toucan',
        'parrot', 'ibis', 'gull', 'pelican', 'crab', 'boa', 'snake', 'shark']);
    hero.traverse((mesh) => {
        if (['Linen', 'Boots', 'Rucksack'].includes(mesh.name)) mesh.visible = false;
        if (mesh.isMesh) mesh.castShadow = mesh.receiveShadow = true;
    });
    scene.add(hero);
    const shade = document.createElement('canvas');
    shade.width = shade.height = 64;
    const ctx = shade.getContext('2d');
    const shadow = ctx.createRadialGradient(32, 32, 1, 32, 32, 32);
    shadow.addColorStop(0, '#2d1602bb');
    shadow.addColorStop(1, '#371d0500');
    ctx.fillStyle = shadow;
    ctx.fillRect(0, 0, 64, 64);
    const contact = new T.Mesh(
        new T.PlaneGeometry(1.34, 0.84),
        new T.MeshBasicMaterial({
            transparent: true,
            depthWrite: false,
            map: new T.CanvasTexture(shade),
        }),
    );
    contact.rotation.x = -Math.PI * 0.5;
    contact.position.y = 0.054;
    hero.add(contact);
    mixer = new T.AnimationMixer(hero);
    const clip = (name) => mixer.clipAction(T.AnimationClip.findByName(gltf.animations, name)).play();
    idle = clip('Idle');
    walk = mixer.clipAction(groundedWalk(T.AnimationClip.findByName(gltf.animations, 'Walk'))).play().setEffectiveWeight(0);
    sun = new T.DirectionalLight(0xffe8bd, 2.95);
    sun.castShadow = true;
    sun.shadow.mapSize.set(quality.shadowMap, quality.shadowMap);
    Object.assign(sun.shadow.camera, {
        left: -quality.shadowReach, right: quality.shadowReach,
        top: quality.shadowReach, bottom: -quality.shadowReach, near: 1, far: quality.shadowDistance + 36,
    });
    sun.shadow.normalBias = 0.014;
    sun.shadow.bias = -0.00015;
    scene.add(sky(time, light), sun, sun.target, fill);
    if (quality.ultra) {
        air = atmosphere(light);
        scene.add(air.root);
    }
    if (ANDROID_GAME) {
        connectGame();
        return;
    }
    // Preview another time of day or weather: Crusoe.html?hour=18.6&weather=1
    const query = new URLSearchParams(location.search);
    if (query.has('hour')) light.update(+query.get('hour'), sun, fill, scene.fog, +(query.get('weather') ?? 0));
    controls();
    visit(stops[0]);
    frame(performance.now());
    $('#error').hidden = true;
}
function connectGame() {
    let items;
    const dressBody = lowerWardrobe(hero);
    const bandana = hero.getObjectByName('Bandana');
    function dress([head, top, feet, legs]) {
        dressBody(feet, legs, top);
        hat.userData.equip(head);
        bandana.visible = !hat.visible;
    }
    addEventListener('resize', size);
    canvas.addEventListener('webglcontextlost', () => {
        window.islandStatus = -1;
    });
    window.pickIsland = (x, y) => items?.pick(camera, x, y) ?? -1;
    window.qaMeasure = () => {
        if (!qaSamples) return '';
        const n = qaSamples.length;
        const avg = (key) => n ? qaSamples.reduce((a, s) => a + s[key], 0) / n : 0;
        const max = (key) => qaSamples.reduce((a, s) => Math.max(a, s[key]), 0);
        const f = (v) => Math.round(v * 100) / 100;
        const live = items?.stats ?? {};
        const elapsed = n > 1 ? qaSamples[n-1].time - qaSamples[0].time : 0;
        const rate = elapsed > 0 ? f((n - 1) * 1000 / elapsed) : '-';
        return `WebGL rajzolás ${rate}/s; JS minták ${n}, túlcsordulás ${qaOverflow}; items.update átlag ${f(avg('items'))} max ${f(max('items'))} ms; `
            + `world.center átlag ${f(avg('center'))} max ${f(max('center'))} ms; `
            + `renderer.render CPU átlag ${f(avg('render'))} max ${f(max('render'))} ms; `
            + `rajzolási hívás átlag ${Math.round(avg('calls'))} max ${max('calls')}, háromszög átlag ${Math.round(avg('triangles'))} max ${max('triangles')}; `
            + `rajzpuffer ${canvas.width}x${canvas.height}, resolution.scale ${resolution.scale}, váltás ${qaScaleChanges}; `
            + `tárgyréteg-dekódolás ${live.decodeCount ?? 0}x átlag ${live.decodeCount ? f(live.decodeMs / live.decodeCount) : '-'} max ${f(live.decodeMaxMs ?? 0)} ms; `
            + `glide-interpoláció ${live.animateCount ?? 0}x átlag ${live.animateCount ? f(live.animateMs / live.animateCount) : '-'} max ${f(live.animateMaxMs ?? 0)} ms; `
            + `terep-reset ${qaResets}x max ${f(qaResetMaxMs)} ms`;
    };
    let qaOverflow = 0, qaScaleChanges = 0, qaResets = 0, qaResetMaxMs = 0, qaLastScale = resolution.scale;
    window.drawIsland = (state) => {
        if (window.islandStatus !== 1) return false;
        const qaStart = state.qa ? performance.now() : 0;
        if (state.qa && (!qaSamples || state.qa === 1)) {
            qaSamples = [];
            qaOverflow = qaScaleChanges = qaResets = qaResetMaxMs = 0;
            qaLastScale = resolution.scale;
            if (items) for (const key of Object.keys(items.stats)) items.stats[key] = 0;
        }
        if (state.terrain) {
            if (world) {
                scene.remove(world.root);
                world.dispose();
            }
            focus.set(Infinity, Infinity, Infinity);
            map = decodeMap(state.terrain, state.area);
            world = scenery(map, kit, time, light.tone, light);
            items = liveObjects(map, world, kit);
            scene.add(world.root);
            if (state.qa) { qaResets++; qaResetMaxMs = Math.max(qaResetMaxMs, performance.now() - qaStart); }
        }
        fireClock.value = time.value;
        const qaItemsStart = state.qa ? performance.now() : 0;
        items.update(state, camera.aspect < 1);
        const qaItemsMs = state.qa ? performance.now() - qaItemsStart : 0;
        dress(state.wear);
        ({ yaw, tilt, viewRows } = state);
        light.update(state.hour, sun, fill, scene.fog, state.weather ?? 0);
        player.weather = state.weather ?? 0;
        const now = performance.now();
        // Change only the WebGL drawing buffer. HUD and touch coordinates stay native.
        if (resolution.sample(now-last)) renderer.setPixelRatio(baseRatio * resolution.scale);
        const dt = Math.min(0.1, (now - last) / 1000);
        last = now;
        player.heading = travelHeading(player, state, dt);
        player.x = state.x;
        player.z = state.z;
        player.face = state.face;
        player.moving = state.moving;
        player.afloat = state.afloat;
        player.raftArt = state.raftArt;
        // Seek the GLB walk cycle directly so skipped WebView calls cannot
        // change its cadence. The idle clip and crossfade still run on time.
        walk.paused = state.stride !== undefined;
        if (walk.paused) walk.time = state.stride * walk.getClip().duration;
        time.value += dt;
        if (state.qa) {
            if (resolution.scale !== qaLastScale) { qaScaleChanges++; qaLastScale = resolution.scale; }
            qaTiming = {};
        }
        update3D(dt);
        if (state.qa && qaSamples) {
            if (qaSamples.length >= 20000) qaOverflow++;
            else qaSamples.push({ time: qaStart, seq: state.qa, items: qaItemsMs,
                center: qaTiming.centerMs ?? 0, render: qaTiming.renderMs ?? 0,
                calls: qaTiming.calls ?? 0, triangles: qaTiming.triangles ?? 0 });
            qaTiming = null;
        }
        return true;
    };
    window.islandStatus = 1;
}
start().catch((error) => {
    if (ANDROID_GAME) window.islandStatus = -1;
    else $('#error').textContent = 'A nézet betöltése sikertelen. ' + error.message;
    console.error(error);
});
