import assert from 'node:assert/strict';
import { test } from 'node:test';
globalThis.ANDROID_GAME = true;
const T = await import('three');
const { roomCamera } = await import('./hut-camera.js');
const { hutMore } = await import('./hut-more.js');
const { hut, tent } = await import('./hut-plan.js');
const { shellShape } = await import('./hut-shell.js');
const { tentMore } = await import('./tent-more.js');
const { tentShape } = await import('./tent-shell.js');
const { CASES, leaveOut } = await import('./hut-walls.js');
const ROOMS = [[hut, shellShape, hutMore, 2.5], [tent, tentShape, tentMore, 2.1]];
const SPOTS = process.env.ALL ? [[3.5, 2.5], [6.5, 4.4], [.5, .6], [6.4, .5], [.6, 4.4], [3.5, 4.5], [3.5, .5], [6.6, 2.5], [.5, 2.5]] : [[6.5, 4.4], [.5, .6]], TURNS = process.env.ALL ? 16 : 4;

test('what goes on behind a missing wall is light', () => {
    for (const [, , more] of ROOMS) for (const gone of CASES) {
        const g = more.of([0, 1, 2, 3].map(i => gone.includes(i)));
        for (const { array } of Object.values(g.attributes)) assert.ok(array.every(Number.isFinite));
        assert.ok(g.index.count / 3 < 12500, `${gone}: ${g.index.count / 3}`);
    }
    assert.equal(hutMore.of([false, false, false, false]), null);
});

for (const [plan, shell, goesOn, least] of ROOMS) test(`in the corners of the ${plan.name} she stands far enough away, and sees nothing but the room`, () => {
    const { core, walls } = shell(), side = new T.MeshBasicMaterial({ side: plan.tent ? T.FrontSide : T.DoubleSide }), both = new T.MeshBasicMaterial({ side: T.DoubleSide }), ray = new T.Raycaster(), misses = [];
    // Only the triangles that are drawn, by where they are: a ray meets few of them.
    const solid = g => { const own = new T.BufferGeometry(); own.setAttribute('position', g.attributes.position); own.setIndex(Array.from(g.index.array.subarray(g.drawRange.start, Math.min(g.index.count, g.drawRange.start + g.drawRange.count)))); return own; };
    const cached = new Map(), room = out => {
        const key = out.join();
        if (!cached.has(key)) { leaveOut(walls, out); const more = goesOn.of(out); cached.set(key, [new T.Mesh(solid(core), side), new T.Mesh(solid(walls), both), ...more ? [new T.Mesh(more, both)] : []]); }
        return cached.get(key);
    };
    for (const aspect of [.45, 2.22]) for (const [x, z] of SPOTS.map(([x, z]) => [x * plan.wide / 7, z * plan.deep / 5])) for (let k = 0; k < TURNS; k++) {
        const camera = new T.PerspectiveCamera(50, aspect, .05, 400), view = roomCamera(), yaw = (k + .3) * 2 * Math.PI / TURNS;
        const feet = new T.Vector3((x - plan.wide / 2) * 1.28, 0, (z - plan.deep / 2) * 1.28);
        view.cut();
        view.update(camera, new T.Vector3(), feet, new T.Vector3(), { yaw, tilt: 1, viewRows: 15, lift: .3, zoom: 1, head: true }, { moving: true, held: false, blocks: [], lamp: null, plan }, .03);
        const away = Math.hypot(camera.position.x - feet.x, camera.position.z - feet.z);
        assert.ok(away > least, `${aspect} ${x},${z} ${yaw.toFixed(2)}: ${away}`);
        for (let i = 0; i < 7; i++) for (let j = 0; j < 7; j++) {
            ray.setFromCamera(new T.Vector2((i - 3) / 3.02, (j - 3) / 3.02), camera);
            const hits = ray.intersectObjects(room(view.out), false), { origin: o, direction: d } = ray.ray;
            if (hits.length) continue;
            const through = plan.openings.some(p => { const [px, , pz] = plan.placeOf(p), east = p.wall % 2, t = east ? (px - o.x) / d.x : (pz - o.z) / d.z, y = o.y + d.y * t, a = east ? o.z + d.z * t : o.x + d.x * t; return t > 0 && y > p.low - .1 && y < p.high + .1 && Math.abs(a - p.along) < p.half + .1; });
            if (!through) misses.push(`${aspect} ${x},${z} yaw ${yaw.toFixed(2)} out ${view.out.map(Number).join('')} at ${i},${j} from ${o.toArray().map(q => q.toFixed(2))}`);
        }
    }
    assert.deepEqual(misses, []);
});
