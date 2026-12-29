import { softenIsland } from './soft-light.js';
import { dressCastaway, refineCastaway } from './refine.js';
import { trimCastaway } from './attire.js';
import { leafPicture } from './leaf-paint.js';
import { plantShape } from './plant-shapes.js';
import { quality } from './quality.js';
import { SAMPLES, postPipeline } from './post.js';
import { perf } from './perf.js';
import { trials } from './trials.js';
import { walkTrial, LEGS } from './walk-trial.js';
import { callHelpers, waiting } from './ahead.js';
import { atmosphere } from './air.js';
import { resolutionControl } from './resolution.js';
import { gradeRenderer } from './grade.js';
import { fireClock, updateFirelight } from './fire.js';
import { heldLight } from './lamp.js';
import { arms } from './arms.js';
import { deeds } from './deeds.js';
import { marks } from './marks.js';
import { strands } from './strands.js';
import { minigames } from './field.js';
import { fights } from './fight.js';
import { discoveries } from './discoveries.js';
import { hazeOf, islets, mood } from './islets.js';
import { homestead } from './homestead.js';
import { expansion } from './expansion.js';
import { withoutBridges } from './expansion-plan.js';
import { panModel } from './salt-pan.js';
import { novaModels } from './items-nova.js';
import { skySigns } from './sky-signs.js';
import { caveRoom } from './cave-room.js';
import { hutRoom } from './hut-room.js';
import { TILES } from './cave-plan.js';
import { shadowTrail } from './shadow-trail.js';
import { finishCastaway, groundedWalk, lowerWardrobe } from './castaway.js';
import { satchel } from './satchel.js';
import { outfits } from './outfit.js';
import { sculptRobinson } from './robinson.js';
import { presence } from './presence.js';
import { daylight } from './daylight.js';
import { clearLift, fitBoth, followCamera, followFocus, travelHeading } from './follow.js';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { rawOf } from './cooked.js';
import { animals, campIds, createMap, decoration, finds, isLandmark, isPalm, randomAt, scenery } from './world.js';
import { sky, TILE } from './landscape.js';
import { gait } from './gait.js';
import { waymarks } from './waymarks.js';
import { nativeLink } from './native.js';
import { fetchStones } from './soils.js';
import { mirror } from './glint.js';
import { footprints, settleShadow } from './footprints.js';
import { overhead } from './overhead.js';
import { decodeMap, liveObjects, makeObject } from './live.js';

const $ = (selector) => document.querySelector(selector);
const canvas = $('#sea'),
    flat = $('#flat'),
    panel = $('#places');
const key = new Set();
const stick = new T.Vector2();
const time = { value: 0 };
const light = daylight(), indoors = new T.Color(1, 1, 1);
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
const resolution = resolutionControl(quality.scales, quality.custom);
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

let shadowFrame = 0, shadowHeld = false;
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
// The camera height the player chose, and the one that looks over the hills.
let drawnBack = 0;
const crownTop = new T.Vector3();
let lift = 1, raised = 1, zoom = 1, head = false, sudden = true;
// His legs, the marks they leave, the shadow under him and how far he is up on a footbridge.
let legs, living, alone = 0, prints, contact, lamp, places, relics, home, more, hut, rooms, caves, carry, deck = 0;
const groundAt = (x, z) => hut?.inside ? hut.floorAt(x, z) : T.MathUtils.lerp(more.floorAt(x, z, world.height(x / TILE, z / TILE)), 0.43, deck);
const sceneTop = (x, z) => world.height(x / TILE, z / TILE) + (map.cell(x / TILE, z / TILE)?.[2] ? .5 : 0);
// What is about him, for the way he stands.
const about = { hat: false, dressed: false, lamp: false, bird: false, inside: false, wet: false, hour: 12 };
const here = new T.Vector3(), aim = new T.Vector3(),
    offset = new T.Vector3();
function update3D(dt) {
    const { x, z, face, moving } = player;
    const fireDistanceSq = (x - world.hearth.x / TILE) ** 2 + (z - world.hearth.y / TILE) ** 2;
    updateFirelight(light.tone.value.r, fireDistanceSq);
    deck = T.MathUtils.damp(deck, map.cell(x, z)?.[4] ? 1 : 0, 16, dt);
    const h = player.afloat ? (player.raftArt === 138 ? .31 : .38) : groundAt(x * TILE, z * TILE);
    hero.position.set(x * TILE, h - 0.012, z * TILE);
    hero.visible = !first;
    hero.rotation.y = ANDROID_GAME ? player.heading : face;
    // The camera stays where he is for the game, also when he steps toward something.
    here.copy(hero.position);
    hands?.stand(dt, moving, hero);
    const weight = T.MathUtils.damp(walk.getEffectiveWeight(), Number(moving), 13, dt);
    walk.setEffectiveWeight(weight);
    idle.setEffectiveWeight(1 - weight);
    // The arms and the back follow the legs, whatever the frame rate.
    walk.time = legs.clip() * walk.getClip().duration;
    living.rest();
    mixer.update(dt);
    // While he only stands he has his own ways (stances.js), but not in the middle of something, nor while something ails him.
    const asked = !!play || first || hands?.kind > 0;
    if (asked) alone = hands?.ails ? 11 : 1;
    else alone -= dt;
    about.lamp = !!lamp?.on;
    about.inside = !!hut?.inside;
    about.hour = scenePart.hour;
    about.wet = player.weather > 1;
    living.stand(dt, moving, !player.afloat, alone < 0, about);
    hands?.bend(dt);
    legs.sit = hands?.sit ?? 0;
    legs.update(dt, moving, !player.afloat, player.running);
    living.live(dt, asked);
    lamp?.update(dt, world.hearth, groundAt);
    if (play) act(dt);
    if (hands) {
        // For what one hand can do he keeps it in the other.
        if (lamp && hands.both) lamp.lent = true;
        else if (lamp && !play) lamp.lent = false;
        hands.hold(dt, lamp?.on && !hands.both);
    }
    if (hut?.inside) hut.animate(dt, lamp);
    perf.lap('Crusoe és minijáték');
    home?.animate(dt);
    more?.animate(dt);
    perf.lap('társak és tábor');
    settleShadow(contact, hero, groundAt, player.afloat);
    prints.shine(time.value, hut?.inside ? indoors : light.ground.value, hut?.inside ? 0 : mirror.rain.value, contact);
    aim.copy(here);
    aim.y += first ? 1.96 : atWreck ? 2.26 : 1.18;
    offset.set(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    if (ANDROID_GAME) {
        followFocus(focus, here, tilt, dt);
        // Rise over a hill or a boulder at once, come back down slowly.
        const needed = clearLift(focus, yaw, lift, camera.aspect < 1, sceneTop, zoom);
        raised = sudden ? needed : T.MathUtils.damp(raised, needed, needed > raised ? 5.5 : 1.6, dt);
        sudden = false;
        if (hut?.inside) hut.camera(camera, focus, { yaw, tilt, viewRows, lift, zoom, head }, player.moving, dt);
        else followCamera(camera, focus, yaw, tilt, viewRows, raised, zoom, head);
        // Throwing at coconuts: the whole crown has to be on the screen, and he below it.
        const palm = scenePart.field?.tool === 3 && play?.game.top();
        drawnBack = Math.abs(drawnBack - Number(!!palm)) < .004 ? Number(!!palm) : T.MathUtils.damp(drawnBack, Number(!!palm), 5, dt);
        if (palm) crownTop.copy(palm);
        fitBoth(camera, focus, crownTop, drawnBack * tilt);
        // Preserve contrast as the camera moves farther behind the hero.
        const weatherFog = player.weather === 4 ? 2.6 : player.weather === 3 ? 1.7
            : player.weather === 2 ? 1.35 : 1;
        // Keep the clearer horizon limited to fair weather.
        const visibility = weatherFog === 1 ? quality.fairFog : Math.max(1, quality.fairFog);
        scene.fog.density = (camera.aspect < 1 ? .011 : .012) * tilt * weatherFog * visibility * (player.weather === 4 ? 1 : hazeOf(map.area));
        world.focus.copy(hero.position);
        world.focus.y += 1.15;
        // The minigames and fights (act) have put theirs already.
        if (!scenePart.field && !hut?.inside) dots?.draw(time.value, camera, hero.position);
        aloft.update(scenePart, camera, scene);
        signs?.flush();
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
    sun.target.position.copy(hero.position);
    if (quality.ultra) centreShadow();
    sun.position.copy(sun.target.position).addScaledVector(light.direction.value, quality.shadowDistance);
    perf.lap('kamera');
    // A ground check can reuse the index buffer. Count only actual rewrites.
    const indexBefore = perf.on && world.ground.geometry.index.version;
    yields = link && !paint && fits();
    // With another engine the page translates its own shaders only once it has to draw after all.
    held = link && !yields && translating();
    if (held) return;
    if (yields) {
        items?.detail(camera, renderer.domElement.height);
        air?.update(hero.position, time.value, dt, player.weather);
        linked = link.step(world, built, time.value, mirror.rain.value, hut?.told);
        perf.lap('átadás');
        return;
    }
    const plantGroups = world.center(x, z, ANDROID_GAME ? camera : null, sun, renderer.domElement.height, scene.fog.density);
    // All but the medium tier reuse the shadow map for every other frame.
    const every = quality.shadowEvery;
    renderer.shadowMap.autoUpdate = every === 1 && !shadowHeld;
    if (every > 1) {
        renderer.shadowMap.needsUpdate = !(shadowFrame++ % every) && !shadowHeld;
        // three.js numbers its frames between sorting the scene and drawing the shadows. Without
        // the shadows it takes the bones for fresh, and the body trails its hair by a step.
        if (!renderer.shadowMap.needsUpdate) renderer.info.render.frame++;
    }
    const { autoUpdate, needsUpdate } = renderer.shadowMap, freshShadows = autoUpdate || needsUpdate;
    trail.before(freshShadows, hat.parent);
    perf.lap('növények és talaj');
    items?.detail(camera, renderer.domElement.height);
    perf.lap('tárgyak finomítása');
    air?.update(hero.position, time.value, dt, player.weather);
    perf.drawing();
    if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);
    else renderer.render(scene, camera);
    // Where every picture has its own shadows nothing needs to be kept.
    if (freshShadows && every > 1) trail.after(hero.getObjectByName('Beach').skeleton, hat.parent);
    perf.drawn();
    perf.lap('kirajzolás');
    if (perf.on) perf.view(camera.matrixWorld.elements, world.ground.geometry.index.version !== indexBefore, plantGroups);
}

// The minigames and the fights (field.js, fight.js) with the arms they need.
const trail = shadowTrail();
let play, hands, limbs, scenePart = {};
const aloft = skySigns();
const armsOf = () => limbs ??= arms(hero);
// The signs over the island are one draw call, whoever puts them there.
let signs, dots;
function signsOf() {
    if (!signs) scene.add((signs = marks()).mesh);
    return signs;
}
function act(dt) {
    const { field, fight } = scenePart, { game, war, strand, arms } = play;
    const pose = field ? game.pose(field) : fight ? war.pose(fight) : null;
    if (lamp) lamp.lent = !!pose;
    // He looks up at a crown, and along the arrow.
    arms.update(dt, pose, field?.tool === 3 ? .52 : 0, fight?.swing);
    game.update(field, world);
    war.update(field ? null : fight, world);
    strand.flush();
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
async function start() {
    renderer = new T.WebGLRenderer({ canvas, antialias: !quality.ultra, alpha: false });
    // Asking after every shader for its errors makes the page wait for each in turn.
    renderer.debug.checkShaderErrors = !ANDROID_GAME || location.search.includes('check');
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = T.PCFSoftShadowMap;
    renderer.shadowMap.autoUpdate = quality.shadowEvery === 1;
    gradeRenderer(renderer);
    if (quality.ultra) post = postPipeline(renderer, light, quality.shades);
    // Last frame's draw calls and triangles, read by tools/shoot*.cjs.
    window.islandInfo = () => ({ ...renderer.info.render });
    scene = new T.Scene();
    scene.fog = new T.FogExp2(0xaedfd9, 0.026);
    camera = new T.PerspectiveCamera(47, 1, 0.05, 440);
    size();
    const loader = new GLTFLoader();
    const loading = ANDROID_GAME
        ? loader.loadAsync('./Crusoe.glb')
        : loader.parseAsync(Uint8Array.from(atob(ASSETS.models), (c) => c.charCodeAt(0)).buffer, '');
    // Prepare shared detail during the model fetch, outside the terrain reset.
    if (ANDROID_GAME) callHelpers('./helper.js' + location.search);
    if (!waiting()) {
        leafPicture();
        plantShape('southPalm');
    }
    const [gltf] = await Promise.all([loading, ANDROID_GAME && fetchStones(quality)]);
    if (!ANDROID_GAME) renderFlat = await overhead(flat);
    kit = gltf.scene;
    kit.add(panModel(), ...novaModels());
    softenIsland(kit);
    hero = kit.getObjectByName('Robinson');
    refineCastaway(hero);
    sculptRobinson(hero);
    trimCastaway(hero);
    const cloth = dressCastaway(hero, light.tone, trail);
    // Hair locks, beard and the straw hat, as in the game; the preview shows the bandana.
    hat = finishCastaway(hero, kit, cloth);
    hat.visible = false;
    hero.traverse((mesh) => {
        if (['Linen', 'Boots', 'Rucksack'].includes(mesh.name)) mesh.visible = false;
        if (mesh.isMesh) mesh.castShadow = mesh.receiveShadow = true;
    });
    carry = satchel(hero);
    carry(0);
    scene.add(hero);
    const shade = document.createElement('canvas');
    shade.width = shade.height = 64;
    const ctx = shade.getContext('2d');
    const shadow = ctx.createRadialGradient(32, 32, 1, 32, 32, 32);
    shadow.addColorStop(0, '#3f290a99');
    shadow.addColorStop(1, '#3f290a00');
    ctx.fillStyle = shadow;
    ctx.fillRect(0, 0, 64, 64);
    contact = new T.Mesh(
        new T.PlaneGeometry(1.34, 0.84),
        new T.MeshBasicMaterial({
            transparent: true,
            depthWrite: false,
            map: new T.CanvasTexture(shade),
            polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -80,
        }),
    );
    hero.add(contact);
    legs = gait(hero, groundAt, true);
    living = presence(hero, legs);
    prints = footprints();
    scene.add(prints.mesh);
    legs.landed = (px, pz, heading, side) => hut?.inside || prints.press(map, groundAt, px, pz, heading, side, time.value);
    mixer = new T.AnimationMixer(hero);
    const clip = (name) => mixer.clipAction(T.AnimationClip.findByName(gltf.animations, name)).play();
    idle = clip('Idle');
    walk = mixer.clipAction(groundedWalk(T.AnimationClip.findByName(gltf.animations, 'Walk'))).play().setEffectiveWeight(0);
    walk.paused = true;
    sun = new T.DirectionalLight(0xffe8bd, 2.95);
    sun.castShadow = true;
    sun.shadow.mapSize.set(quality.shadowMap, quality.shadowMap);
    Object.assign(sun.shadow.camera, {
        left: -quality.shadowReach, right: quality.shadowReach,
        top: quality.shadowReach, bottom: -quality.shadowReach, near: 1, far: quality.shadowDistance + 36,
    });
    sun.shadow.normalBias = 0.014;
    sun.shadow.bias = -0.00015;
    const dome = sky(time, light);
    scene.add(dome, sun, sun.target, fill);
    own.push(dome);
    if (quality.ultra) {
        air = atmosphere(light);
        scene.add(air.root);
        own.push(air.root);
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
// Another engine draws (native.js): the page only says what there is to see. What that engine
// does not know yet is drawn here as always, and for a second longer, so that it does not flicker.
// `paint`: the game wants the picture from the page. `why` is for the measurements.
let link, linked, held = false, yields = false, paint = false, why = '', strangeAt = -1e9;
const own = [], drew = { native: 0, page: 0, whys: new Map() };
function fits() {
    const odd = link.strange(world);
    if (odd) { why = odd; strangeAt = time.value; }
    if (time.value - strangeAt < 1) return false;
    why = '';
    return true;
}
let tried;
function variants() {
    const without = pick => () => {
        const gone = [];
        world.root.traverse(mesh => { if (mesh.isMesh && pick(mesh)) gone.push([mesh, mesh.layers.mask]); });
        for (const [mesh] of gone) mesh.layers.mask = 0;
        return () => { for (const [mesh, mask] of gone) mesh.layers.mask = mask; };
    };
    // All at full resolution: below it the phone keeps up with its screen and hides the savings.
    const sized = factor => () => {
        renderer.setPixelRatio(baseRatio * factor);
        return () => renderer.setPixelRatio(baseRatio);
    };
    const whole = () => {}, list = [['teljes kép', sized(1)], ['teljes kép, álló kamera', whole, true]];
    list.push(['árnyék frissítése nélkül', () => {
        const { autoUpdate } = renderer.shadowMap;
        renderer.shadowMap.autoUpdate = renderer.shadowMap.needsUpdate = false;
        shadowHeld = true;
        return () => { shadowHeld = false; renderer.shadowMap.autoUpdate = autoUpdate; renderer.shadowMap.needsUpdate = true; };
    }]);
    if (post) list.push(['élsimítás nélkül', () => { post.smooth(0); return () => post.smooth(SAMPLES); }],
        ...quality.shades ? [['sarkok árnyéka és napsugarak nélkül', () => { post.shades(false); return () => post.shades(true); }]] : [],
        ['fényhatások és élsimítás nélkül', () => { const kept = post; post = null; return () => { post = kept; }; }]);
    list.push(['teljes kép újra', whole], ['növények és sziklák nélkül', without(mesh => mesh.isInstancedMesh)],
        ['talaj és víz nélkül', without(mesh => mesh === world.ground || mesh.name === 'sea' || mesh.renderOrder === 4)],
        ['tárgyak nélkül', without(mesh => !mesh.isInstancedMesh && mesh !== world.ground && mesh.renderOrder !== 4)],
        ['80% felbontás', sized(.8)], ['50% felbontás', sized(.5)],
        // The last way back returns to the resolution of the game.
        ['teljes kép a végén', () => () => renderer.setPixelRatio(baseRatio * resolution.scale)]);
    return list;
}
// Everything that lies, stands or walks on the tiles (live.js).
let items, built = {};
const warmUp = model => link ? link.prepare(model, world) : post ? post.prepare(model, camera, scene) : renderer.compile(model, camera, scene);
// The first thing of its kind can hold a phone up for a tenth of a second. Behind the title
// screen, the 2D view or an open panel nobody sees that, so the rest is built there.
// All shaders of the first picture, translated side by side where the phone can do that.
let shaders;
function translating() {
    if (!shaders) {
        shaders = 'busy';
        const done = () => { shaders = 'done'; };
        setTimeout(done, 8000);
        (post ? post.prepare(scene, camera, scene) : renderer.compileAsync(scene, camera)).then(done, done);
    }
    return shaders === 'busy';
}
let idler;
function whileIdle() {
    idler = undefined;
    const now = performance.now();
    if (now - last < 250) idler = setTimeout(whileIdle, 300);
    else {
        while (performance.now() - now < 60) if (!items.prepareNext()) return;
        idler = setTimeout(whileIdle, 40);
    }
}
function connectGame() {
    if (new URLSearchParams(location.search).has('native')) link = nativeLink({ scene, camera, hero, sun, fill, light, own });
    const dressBody = lowerWardrobe(hero), sewOn = outfits(hero);
    const bandana = hero.getObjectByName('Bandana');
    function dress([head, top, feet, legs]) {
        dressBody(feet, legs, top);
        hat.userData.equip(head);
        sewOn(top, feet, legs);
        bandana.visible = !hat.visible;
    }
    // Built when the first minigame or fight begins.
    function stage() {
        const tools = { hero, mark: signsOf(), strand: strands(), arms: armsOf(), make: id => makeObject(id, kit, world) };
        scene.add(tools.strand.mesh);
        return { ...tools, game: minigames(scene, tools), war: fights(scene, tools) };
    }
    addEventListener('resize', size);
    canvas.addEventListener('webglcontextlost', () => {
        window.islandStatus = -1;
    });
    // Only the test app asks for these (PerfReport.java).
    window.startPerf = () => { drew.native = drew.page = 0; drew.whys.clear(); return perf.start(renderer.getContext()); };
    // Who drew the pictures of the measurement, and what the native engine could not.
    const engines = () => !link ? '' : `, új motor: ${drew.native} kép` + (drew.page ? `, régi: ${drew.page} (${[...drew.whys].map(([k, n]) => `${k} ${n}`).join(', ')})` : '');
    window.stopPerf = () => perf.stop(`${canvas.width}×${canvas.height}, ${quality.label ?? quality.name}${engines()}`);
    window.startTrials = () => { tried = trials(variants()); };
    window.trialReport = () => tried?.report() ?? '';
    window.startWalk = path => {
        tried = walkTrial(path, { start: window.startPerf, stop: window.stopPerf });
    };
    window.trialLeg = () => tried?.leg ?? '';
    window.trialSparing = () => !!tried?.sparing;
    window.endWalk = () => { if (tried?.lead) { window.stopPerf(); tried = undefined; } };
    window.nativeWhy = () => why;
    window.pickIsland = (x, y) => tried?.lead && !tried.done ? -1 : hut?.inside ? -1 : items?.pick(camera, x, y) ?? -1;
    // The picture on the screen once more, for the time another page needs to get ready.
    window.islandPicture = () => {
        if (!world || yields) return '';
        const { shadowMap } = renderer, { autoUpdate } = shadowMap;
        shadowMap.autoUpdate = false;
        if (post) post.render(scene, camera, sun, time.value, hero.position, player.weather);
        else renderer.render(scene, camera);
        shadowMap.autoUpdate = autoUpdate;
        return renderer.domElement.toDataURL('image/jpeg', .9);
    };
    // `beat`: milliseconds from one picture to the next (FramePace.java). `own`: the page shall draw, whatever else could.
    // How long each answer took the page, since it was last asked (PerfReport.java).
    let worked = [];
    window.drawTimes = () => {
        const all = worked.sort((a, b) => a - b);
        worked = [];
        if (!all.length) return '';
        const mean = all.reduce((sum, ms) => sum + ms, 0) / all.length;
        return `átlag ${mean.toFixed(1)}, p95 ${all[Math.floor(all.length * .95)].toFixed(1)}`;
    };
    window.drawIsland = (state, beat, own = false) => {
        paint = own;
        if (window.islandStatus !== 1) return false;
        const begun = performance.now();
        if (world) lamp?.release(world.hearth);
        if (tried?.lead && !tried.done) state = tried.lead(state);
        perf.begin(state.x, state.z);
        if (state.terrain) state.terrain = withoutBridges(state.terrain, state.area);
        // The page is made ready before the 3D button is pressed, with the island as
        // it is then. The same ground does not have to be built twice.
        if (state.terrain && state.terrain === built.terrain && state.area === built.area) {
            focus.set(Infinity, Infinity, Infinity);
            sudden = true;
        } else if (state.terrain) {
            built = { area: state.area, terrain: state.terrain };
            if (world) {
                hut?.leave();
                scene.remove(world.root);
                world.dispose();
            }
            focus.set(Infinity, Infinity, Infinity);
            sudden = true;
            prints.clear();
            map = decodeMap(state.terrain, state.area);
            world = scenery(map, kit, time, light.tone, light);
            items = liveObjects(map, world, kit, warmUp);
            places = discoveries(map, world, kit);
            relics = islets(map, world);
            home = homestead(map, world, hero);
            more = expansion(map, world);
            scene.add(world.root);
        }
        // The ground stands, the helpers are still at the models. The game asks again soon with
        // the whole state (IslandRenderer.java), rather than have everything made twice.
        if (waiting()) return 'wait';
        fireClock.value = time.value;
        perf.lap('új terület');
        // The inside of his hut and tent takes a while the first time: made once, while the island is.
        if (state.terrain && !rooms) {
            rooms = hutRoom(scene, hero, renderer.getContext());
            rooms.prepare();
            warmUp(rooms.root);
        }
        // In or out of his hut the picture changes at once: no gliding from one to the other.
        if (state.room || state.cave) {
            const next = state.cave ? caves ??= caveRoom(scene, hero, renderer.getContext()) : rooms ??= hutRoom(scene, hero, renderer.getContext());
            if (hut !== next) hut?.leave();
            hut = next;
        }
        // The rock and all that is in it take a while: made in small steps on his way to a cave.
        else if (built.area === 'island' && !hut?.inside && !tried) {
            const near = TILES.findIndex(([x, z]) => Math.hypot(x - state.x, z - state.z) < 26);
            if (near >= 0) {
                caves ??= caveRoom(scene, hero, renderer.getContext());
                const flip = near & 1;
                if (!caves.made?.[flip] && caves.prepare(flip, 4)) { (caves.made ??= [])[flip] = true; warmUp(caves.root); }
            }
        }
        if (hut?.update(state, world)) {
            focus.set(Infinity, Infinity, Infinity);
            sudden = true;
            player.course = undefined;
            legs?.placed();
        }
        items.update(state, camera.aspect < 1);
        perf.lap('tárgyak és állatok');
        places.update(state);
        relics.update(state.x, state.z, state.beacon, state.beaconOut);
        home.update(state);
        more.update(state);
        perf.lap('társak és tábor');
        dress(state.wear);
        carry(state.satchel, state.wear[1] >= 0);
        about.hat = state.wear[0] >= 0;
        about.dressed = state.wear[1] >= 0;
        about.bird = state.parrot !== undefined;
        ({ yaw, tilt, viewRows, lift = 1, zoom = 1, head = false } = state);
        if (tried?.turn && !tried.done) yaw += tried.turn;
        if ((state.field || state.fight) && !play) play = stage();
        // What his hands are doing. In a minigame and in a fight they have something else to do.
        if (state.deed && !hands) hands = deeds(scene, { hero, arms: armsOf() }, {
            make: id => makeObject(id, kit, world), shown: id => !campIds.has(id) && !isLandmark(id) && !animals.has(finds[rawOf(id)]), meat: id => animals.has(finds[rawOf(id)]),
        });
        if (state.field || state.fight?.draw || state.fight?.swing !== undefined) hands?.stop();
        else hands?.update(state.deed, world);
        if (state.way?.length) dots ??= waymarks(signsOf());
        dots?.update(state.way, map, world);
        scenePart = state;
        light.update(state.hour, sun, fill, scene.fog, state.weather ?? 0);
        mood(built.area, light, sun, fill, scene.fog);
        player.weather = state.weather ?? 0;
        if (!link && translating()) return 'wait';
        if (state.lamp) lamp ??= heldLight(hero, kit);
        lamp?.carry(state.lamp ?? 0);
        const now = performance.now();
        // Change only the WebGL drawing buffer. HUD and touch coordinates stay native.
        if (tried?.frame && !tried.done) tried.frame();
        else if (!yields && resolution.sample(now-last, beat)) {
            perf.lap('Crusoe és minijáték');
            renderer.setPixelRatio(baseRatio * resolution.scale);
            perf.lap('felbontás váltása');
        }
        const dt = Math.min(0.1, (now - last) / 1000);
        last = now;
        player.heading = travelHeading(player, state, dt);
        player.x = state.x;
        player.z = state.z;
        player.face = state.face;
        player.moving = state.moving;
        player.running = state.running === true;
        player.afloat = state.afloat;
        player.raftArt = state.raftArt;
        time.value += dt;
        update3D(dt);
        if (held) return 'wait';
        perf.end(renderer.info.render, resolution.scale);
        idler ??= setTimeout(whileIdle, 300);
        if (link) {
            drew[yields ? 'native' : 'page']++;
            if (!yields) drew.whys.set(why, (drew.whys.get(why) ?? 0) + 1);
        }
        if (worked.length < 20000) worked.push(performance.now() - begun);
        return yields ? linked : true;
    };
    window.islandStatus = 1;
}
start().catch((error) => {
    if (ANDROID_GAME) window.islandStatus = -1;
    else $('#error').textContent = 'A nézet betöltése sikertelen. ' + error.message;
    console.error(error);
});
