import * as T from 'three';
import { fridayReady } from './friday-figure.js';
import { darkness, warm } from './friday-place.js';
import { obstacles, roomCamera } from './hut-camera.js';
import { flameOf, furnish, makeAll, LAMP, pieceOf, pieceShape, placed, SHELF, STOOL } from './hut-furniture.js';
import { hiding, nearBuffer } from './hut-hide.js';
import { dusk, fitting, ghostMaterial, glow, insideMaterial, shadeMaterial, veilMaterial, veilShape } from './hut-light.js';
import { hutMore } from './hut-more.js';
import { hut, planOf } from './hut-plan.js';
import { leafShape, shellShape, swung } from './hut-shell.js';
import { DROP, shuttersShape } from './hut-shutters.js';
import { leaveOut } from './hut-walls.js';
import { roomHero } from './room-hero.js';
import { TILE } from './landscape.js';
import { seated } from './raft-mate.js';
import { tentMore } from './tent-more.js';
import { tentShape } from './tent-shell.js';

// Robinson's hut and his tent from the inside (`room` in the state, HutRoom.java). A room
// stands on the island where the hut or the tent is, so its openings look out on the real shore, sea and sky. Built
// when he first goes in, kept from then on, and nothing of it is there while he is outside.
const { sin, max, min, floor, atan2, hypot } = Math, { damp, smoothstep, lerp } = T.MathUtils;

// The floor lies over all the ground in the room. Where a cliff comes in the rock stays behind the wall.
export function floorAt(height, tx, tz, plan = hut) {
    let top = -Infinity;
    const x = plan.reachX / TILE, z = plan.reachZ / TILE;
    for (let i = 0; i <= 10; i++) for (let j = 0; j <= 8; j++) top = max(top, height(tx + x * (i / 5 - 1), tz + z * (j / 4 - 1)));
    return max(.34, min(top, height(tx, tz) + 1.1)) + .07;
}

export function hutRoom(scene, hero, gl) {
    const root = new T.Group(), depths = nearBuffer(gl), him = roomHero(hero, depths), view = roomCamera(), feet = new T.Vector3(), matrix = new T.Matrix4();
    const shade = (mesh, part = 0) => {
        // The sun sees the simpler shape behind the full one.
        mesh.castShadow = mesh.receiveShadow = true;
        mesh.onBeforeShadow = () => { const { geometry: g } = mesh; g.setDrawRange(g.index.count - g.userData.shade, g.userData.shade); };
        mesh.onAfterShadow = () => { const { geometry: g } = mesh; g.setDrawRange(0, mesh.userData.open ? g.userData.open : g.index.count - g.userData.shade); };
        mesh.frustumCulled = false;
        // Before everything else, so what the walls hide is not painted at all.
        mesh.renderOrder = -5 + part;
        return mesh;
    };
    // The shell of each room, once it has been seen.
    const shells = new Map();
    let plan = hut, shell, walls, more, goesOn, stuff, dark, ghost, flame, veil, leaf, boards, dusks, swing = 0, barred = 0, guest, world, hide, room = null, layout, seconds = 0, power = 0, refit = 0, blocks = [], hanging = null;
    root.name = 'hut room';
    root.visible = false;

    function build() {
        stuff = shade(new T.Mesh(new T.BufferGeometry(), insideMaterial()), 1);
        dark = new T.Mesh(new T.BufferGeometry(), shadeMaterial());
        ghost = new T.Mesh(pieceShape(SHELF), ghostMaterial());
        flame = warm(() => 0, 0, 0, .1, .42).air;
        veil = new T.Mesh(new T.BufferGeometry(), veilMaterial());
        // Over all of the island, below the light of the lantern.
        veil.renderOrder = 60;
        flame.renderOrder = 61;
        dark.frustumCulled = ghost.frustumCulled = flame.frustumCulled = veil.frustumCulled = false;
        ghost.matrixAutoUpdate = ghost.visible = veil.visible = false;
        leaf = new T.Mesh(leafShape().open, insideMaterial());
        leaf.receiveShadow = true;
        leaf.matrixAutoUpdate = leaf.visible = false;
        leaf.renderOrder = -5;
        boards = new T.Mesh(shuttersShape(), insideMaterial());
        boards.receiveShadow = boards.castShadow = true;
        boards.frustumCulled = boards.visible = false;
        const { drawRange: seenOf, userData: { from, sun, shade: all } } = boards.geometry, kept = { start: 0, count: 0 };
        boards.onBeforeShadow = () => { Object.assign(kept, seenOf); boards.geometry.setDrawRange(from, swing === 1 ? all : sun); };
        boards.onAfterShadow = () => boards.geometry.setDrawRange(kept.start, kept.count);
        boards.renderOrder = -5;
        root.add(stuff, dark, ghost, flame, veil, leaf, boards);
        scene.add(root);
    }
    function choose(next) {
        if (!stuff) build();
        for (const own of shells.values()) own.shell.visible = own.walls.visible = own.more.visible = next === own.plan;
        if (!shells.has(next)) {
            const { core, walls } = next.tent ? tentShape() : shellShape(), own = { plan: next, veil: veilShape(next), shell: shade(new T.Mesh(core, insideMaterial(next, next.tent && 'cloth'))), walls: new T.Mesh(walls, insideMaterial(next, next.tent && 'frame')) };
            own.walls.receiveShadow = true;
            own.more = new T.Mesh(new T.BufferGeometry(), insideMaterial(next, 'more'));
            own.more.frustumCulled = own.more.visible = false;
            own.more.renderOrder = -5;
            own.goesOn = next.tent ? tentMore : hutMore;
            own.walls.frustumCulled = false;
            own.walls.renderOrder = -5;
            // Where it is closed there is no dusk to be seen.
            const dusky = left => veilShape({ ...next, openings: next.openings.filter(left) });
            own.dusk = next.tent ? own.veil : dusky(o => !o.door);
            own.gap = next.tent ? own.veil : dusky(o => o.door);
            shells.set(next, own);
            root.add(own.shell, own.walls, own.more);
        }
        plan = next;
        dusks = shells.get(next);
        ({ shell, walls, more, goesOn } = dusks);
        stuff.material = insideMaterial(next);
    }
    // Made before he first goes in, while the island is: done at the door, it held the picture up.
    function prepare() {
        if (room) return;
        for (const own of [planOf({ tent: true }), planOf({})]) choose(own);
        makeAll();
    }
    // Everything he does not carry is one mesh, made again when something has been moved.
    function arrange({ things, held, guest: cell, letters, medals, keeps }) {
        const next = JSON.stringify([plan.name, things.filter(([thing]) => thing !== held), cell, letters, medals, keeps]);
        if (next === layout) return;
        layout = next;
        const standing = things.filter(([thing]) => thing !== held), lamp = standing.find(([thing]) => thing === LAMP);
        for (const mesh of [stuff, dark]) mesh.geometry.dispose();
        const made = furnish(cell >= 0 ? [...standing, [STOOL, cell % plan.wide, floor(cell / plan.wide), 0]] : standing, { letters, medals, keeps }, plan);
        stuff.geometry = made.geometry;
        dark.geometry = made.shade;
        stuff.visible = dark.visible = !!made.geometry.attributes.position;
        blocks = obstacles(standing, SHELF, plan);
        hanging = lamp ? [...plan.middle(lamp[1], lamp[2]), flameOf(plan, lamp[1])] : null;
    }
    // Robinson is drawn with the room, and grows faint where the camera has no other place to be.
    function own() {
        depths.take(root);
        him.take();
        world?.root.traverse(o => { if (o.userData.company) depths.take(o); });
    }
    function leave() {
        if (!room) return;
        room = null;
        hide.leave();
        depths.end();
        him.leave();
        root.visible = false;
        if (guest) guest.model.visible = false;
        glow.lamp.value = glow.hand.value = power = 0;
    }
    // The leaf of the door swings open or closed, `k` of the way, the shutters `w` of theirs.
    function turn(k, w) {
        const { open, closed } = leafShape();
        swing = k;
        barred = w;
        boards.position.y = -DROP * (1 - smoothstep(w, 0, 1));
        leaf.geometry = k ? closed : open;
        // Closed it keeps the sun out too.
        leaf.castShadow = k > 0;
        if (k && k < 1) swung(leaf.matrix, smoothstep(k, 0, 1)); else leaf.matrix.identity();
        leaf.matrixWorldNeedsUpdate = true;
        hide.close(k === 1, w === 1);
        veil.geometry = w === 1 ? dusks.gap : k === 1 ? dusks.dusk : dusks.veil;
    }
    // What comes in from the sky: like honey while the sun is low, little and blue at night, dull in the rain.
    function under(hour, weather) {
        const low = 1 - smoothstep(sin((hour - 6.5) * Math.PI / 12), .02, .5);
        const night = darkness(hour);
        glow.sky.value.setRGB(1, 1, 1).lerp(gold, low).lerp(rain, weather > 1 ? .7 : 0).lerp(late, night).multiplyScalar(1 - .16 * swing - .54 * barred);
        // On him it falls the same way. The low sun has coloured him already.
        plain.setScalar(1 - .12 * low).lerp(late, .7 * night).multiply(skin);
        dim = dusk(hour);
    }
    const gold = new T.Color(.85, .74, .66), rain = new T.Color(.70, .76, .80), late = new T.Color(.23, .30, .44);
    const tinted = new T.Color(), lantern = new T.Color(1.62, 1.12, .74), skin = new T.Color(1.52, 1.33, 1.06), plain = new T.Color();
    let dim = 0, seen = 1, above = false;
    return {
        root, view,
        get inside() { return !!room; },
        get floor() { return root.position.y; },
        floorAt: () => root.position.y,
        // For the native engine (native-room.js).
        get told() { return room && { at: root.position, tint: tinted, seen, spot: him.spot, above, hide }; },
        // Says whether he has just gone in or out. `now` is the world the state belongs to.
        update(state, now) {
            const was = !!room;
            if (room && (!state.room || now !== world || state.room.tile !== room.tile || !state.room.tent !== !room.tent)) leave();
            if (!state.room) return was;
            const entering = !room;
            room = state.room;
            if (entering) {
                world = now;
                choose(planOf(room));
                hide = hiding(world, plan);
                const tx = room.tile % 180, tz = floor(room.tile / 180);
                root.position.set(tx * TILE, floorAt(world.height, tx, tz, plan), tz * TILE);
                root.visible = true;
                root.updateMatrixWorld();
                hide.enter(root.position);
                turn(room.shut ? 1 : 0, room.shutters ? 1 : 0);
                depths.begin();
                own();
                view.cut();
                power = room.lit ? 1 : 0;
            }
            under(state.hour, state.weather ?? 0);
            arrange(room);
            const held = room.held >= 0 && room.things.find(([thing]) => thing === room.held);
            ghost.visible = !!held;
            if (held) {
                ghost.geometry = pieceShape(pieceOf(plan, held[0], held[1]), room);
                placed(ghost.matrix, pieceOf(plan, held[0], held[1]), ...held.slice(1, 4), plan);
                ghost.matrixWorldNeedsUpdate = true;
                fitting(room.fits);
            }
            if (room.guest >= 0 && !guest && fridayReady()) {
                guest = seated(world, hero);
                guest.mesh.castShadow = guest.mesh.receiveShadow = true;
                guest.mesh.frustumCulled = false;
                root.add(guest.model);
                depths.take(guest.model);
            }
            if (guest) guest.model.visible = room.guest >= 0;
            return entering;
        },
        // After Robinson has been moved and posed.
        animate(dt, lamp) {
            seconds += dt;
            const door = room.shut ? 1 : 0, windows = room.shutters ? 1 : 0, by = dt / .45;
            if (swing !== door || barred !== windows) turn(door ? min(1, swing + by) : max(0, swing - by), windows ? min(1, barred + by) : max(0, barred - by));
            if (refit++ % 20 === 0) own();
            if (refit % 6 === 0) goesOn.prepare();
            feet.copy(hero.position).sub(root.position);
            power = damp(power, room.lit ? 1 : 0, 5, dt);
            const flicker = 1 + .03 * sin(seconds * 5) + .02 * sin(seconds * 11.3);
            glow.lamp.value = (plan.tent ? 1.05 : 1.7) * power * flicker;
            if (hanging) glow.lampAt.value.set(hanging[0], hanging[2], hanging[1]);
            flame.visible = power > .02 && !!hanging;
            if (flame.visible) { flame.position.copy(glow.lampAt.value); flame.material.uniforms.power.value = .75 * power * flicker; }
            glow.hand.value = 5.2 * (lamp?.power ?? 0);
            glow.handAt.value.set(feet.x + .5 * sin(hero.rotation.y), 1.75, feet.z + .5 * Math.cos(hero.rotation.y));
            // The lantern on his skin and clothes.
            const near = hanging ? power / (1 + .05 * ((feet.x - hanging[0]) ** 2 + (feet.z - hanging[1]) ** 2)) : 0;
            tinted.copy(plain).lerp(lantern, max(near, min(.7, 3 * (lamp?.power ?? 0))));
            him.tint(tinted);
            if (guest?.model.visible) {
                const [x, z] = plan.middle(room.guest % plan.wide, floor(room.guest / plan.wide));
                // He sits toward the middle of the room, and looks up at his friend.
                const face = atan2(-x, .6 - z), way = atan2(feet.x - x, feet.z - z) - face;
                guest.model.position.set(x, 0, z);
                guest.sit(dt, face, .455, { friend: T.MathUtils.clamp(atan2(sin(way), Math.cos(way)), -1.2, 1.2), shin: 1.46, swing: .012, foot: .06 });
                guest.fire.at.value.copy(glow.lampAt.value).add(root.position);
                guest.fire.glow.value = .55 * power;
            }
        },
        camera(camera, focus, state, moving, dt) {
            view.update(camera, root.position, feet, focus, state, { moving, held: room.held >= 0, blocks, lamp: hanging, plan, shut: !!room.shut, shutters: !!room.shutters }, dt);
            leaveOut(walls.geometry, view.out);
            leaf.visible = !plan.tent && !view.out[2];
            boards.visible = barred > 0;
            if (barred) leaveOut(boards.geometry, view.out);
            const { x, y, z } = camera.position;
            above = state.tilt < 1;
            const rest = above ? null : goesOn.of(view.out);
            more.visible = !!rest;
            if (rest) more.geometry = rest;
            veil.visible = dim > 0 && !above && !(swing === 1 && barred === 1);
            veil.material.uniforms.night.value = dim;
            for (let i = 0; i < 4; i++) veil.material.uniforms.there.value.setComponent(i, view.out[i] ? 0 : 1);
            shell.userData.open = above && y - root.position.y > plan.top;
            shell.geometry.setDrawRange(0, shell.userData.open ? shell.geometry.userData.open : shell.geometry.userData.full);
            seen = above ? 1 : smoothstep(hypot(x - hero.position.x, z - hero.position.z), .50, 1.05) * lerp(1, 0, smoothstep(view.peek, .25, .7));
            him.fade(seen);
            hide.update(camera.position, above);
        },
        leave, prepare,
    };
}
