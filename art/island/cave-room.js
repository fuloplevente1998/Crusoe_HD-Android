import * as T from 'three';
import { caveCamera } from './cave-camera.js';
import { BEAM, lightAt } from './cave-light.js';
import { caveMaterial, homeward, seconds } from './cave-material.js';
import { cave as plan, floorAt, FRONT, ROOMS } from './cave-plan.js';
import { POSTS, props } from './cave-things.js';
import { mirrored, shelling } from './cave-shell.js';
import { darkness } from './friday-place.js';
import { hiding, nearBuffer } from './hut-hide.js';
import { glow } from './hut-light.js';
import { TILE } from './landscape.js';
import { roomHero } from './room-hero.js';

// A cave from the inside (`cave` in the state, CaveRoom.java). It stands on the island where its mouth is, in front of
// everything else (hut-hide.js), so the shore is seen through the mouth. Built when he first goes in.
const { sin, max, min, floor } = Math, { damp, smoothstep } = T.MathUtils;
const CHAMBERS = [0, 1, 2, 3], gold = new T.Color(1.02, .84, .66), rain = new T.Color(.66, .74, .80), late = new T.Color(.17, .25, .42), flame = new T.Color(1.55, 1.02, .62), pale = new T.Color(.30, 1.0, .98);

export function caveRoom(scene, hero, gl) {
    const root = new T.Group(), depths = nearBuffer(gl), him = roomHero(hero, depths), view = caveCamera(), feet = new T.Vector3(), tint = new T.Color(), day = new T.Color(), l = [0, 0, 0];
    // The rock and its image, and what lies in it for every state of the finds.
    const rocks = new Map(), stuff = props(), work = shelling();
    let rock, things, world, hide, room = null, refit = 0, seen = 1, clock = 0, power = 0;
    const ready = [false, false];
    root.name = 'cave';
    root.visible = false;

    const solid = (geometry, material, order) => {
        const mesh = new T.Mesh(geometry, material);
        mesh.frustumCulled = false;
        mesh.renderOrder = order;
        return mesh;
    };
    function build() {
        rock = solid(new T.BufferGeometry(), caveMaterial(), -5);
        things = CHAMBERS.map(() => { const mesh = solid(new T.BufferGeometry(), caveMaterial(true), -4); mesh.frustumCulled = true; return mesh; });
        root.add(rock, ...things, stuff.root);
        scene.add(root);
    }
    // One step of the rock, true when it is there.
    function carve() {
        if (rocks.has(0)) return true;
        const { done, value } = work.next();
        if (done) rocks.set(0, value);
        return !!done;
    }
    function choose(flip) {
        if (!rock) build();
        while (!carve());
        if (!rocks.has(flip)) rocks.set(flip, mirrored(rocks.get(0)));
        rock.geometry = rocks.get(flip);
    }
    function own() { depths.take(root); him.take(); }
    function leave() {
        if (!room) return;
        room = null;
        glow.gap.value = 0;
        hide.leave();
        depths.end();
        him.leave();
        root.visible = false;
        glow.lamp.value = glow.hand.value = power = 0;
    }
    // What comes in from the sky: like honey while the sun is low, little and blue at night, dull in the rain.
    function under(hour, weather) {
        const low = 1 - smoothstep(sin((hour - 6.5) * Math.PI / 12), .02, .5), night = darkness(hour);
        day.setRGB(1, 1, 1).lerp(gold, low).lerp(rain, weather > 1 ? .7 : 0).lerp(late, night);
        glow.sky.value.copy(day);
        glow.lamp.value = 1 - .30 * night - (weather > 1 ? .4 * (1 - night) : 0);
    }
    return {
        root, view,
        get inside() { return !!room; },
        /** Made ahead while he comes near one (`flip`: that is a mirror image), for so many milliseconds. True once there is nothing left. */
        prepare(flip, time) {
            if (ready[flip]) return true;
            const end = performance.now() + time;
            while (performance.now() < end) if (carve() && stuff.step()) {
                choose(flip);
                stuff.of({ depth: 0, fresh: 0, flip }).forEach((shape, i) => { things[i].geometry = shape; });
                // As it will be drawn, so that the native engine can have its shapes at once.
                depths.take(root);
                return ready[flip] = true;
            }
            return false;
        },
        floorAt: (x, z) => root.position.y + floorAt((room?.flip ? -1 : 1) * (x - root.position.x), z - root.position.z),
        // For the native engine (native-room.js).
        get told() { return room && { at: root.position, tint, seen, spot: him.spot, above: false, hide }; },
        // Says whether he has just gone in or out.
        update(state, now) {
            const was = !!room;
            if (room && (!state.cave || now !== world || state.cave.tile !== room.tile)) leave();
            if (!state.cave) return was;
            const entering = !room;
            room = state.cave;
            if (entering) {
                world = now;
                choose(room.flip);
                hide = hiding(world, plan);
                const tx = room.tile % 180, tz = floor(room.tile / 180);
                root.position.set(tx * TILE, max(.025, world.height(tx, tz + 1)) + .02, tz * TILE + FRONT);
                root.visible = true;
                root.updateMatrixWorld();
                homeward.value.copy(root.matrixWorld).invert();
                hide.enter(root.position);
                depths.begin();
                view.cut();
            }
            stuff.of(room).forEach((shape, i) => { things[i].geometry = shape; });
            if (entering) own();
            under(state.hour, state.weather ?? 0);
            glow.lampAt.value.set((room.flip ? -1 : 1) * BEAM.at[0], BEAM.at[1], BEAM.at[2]);
            return entering;
        },
        // After Robinson has been moved and posed.
        animate(dt, lamp) {
            clock += dt;
            seconds.value = clock % 600;
            if (refit++ % 20 === 0) own();
            feet.copy(hero.position).sub(root.position);
            const flip = room.flip ? -1 : 1;
            // A torch or a lantern he only holds up at night outside: without its light nobody goes in here.
            power = damp(power, 2.3 + 2.0 * (lamp?.power ?? 0), 5, dt);
            glow.hand.value = power * (1 + .05 * sin(clock * 9.1) + .03 * sin(clock * 14.3));
            glow.handAt.value.set(feet.x + .55 * sin(hero.rotation.y), feet.y + 1.75, feet.z + .55 * Math.cos(hero.rotation.y));
            lightAt(l, flip * feet.x, feet.y + 1.1, feet.z);
            const beam = glow.lamp.value * (1 - smoothstep(Math.hypot(feet.x - glow.lampAt.value.x, feet.z - glow.lampAt.value.z), .6, 1.5));
            tint.copy(day).multiplyScalar(min(1.25, .10 + .62 * l[0] + 1.1 * beam)).add(own2.copy(flame).multiplyScalar(.36 + .42 * l[2])).add(own2.copy(pale).multiplyScalar(.45 * l[1]));
            him.tint(tint);
        },
        camera(camera, focus, state, moving, dt) {
            const back = view.update(camera, root.position, feet, state, room.flip ? -1 : 1, POSTS, dt);
            seen = smoothstep(back, .55, 1.15);
            him.fade(seen);
            glow.gap.value = view.gap;
            hide.update(camera.position);
        },
        leave,
    };
}
const own2 = new T.Color();
export { ROOMS };
