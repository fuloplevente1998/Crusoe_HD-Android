import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { TILE } from './landscape.js';
import { DOT, RING, ALERT } from './marks.js';
import { bend } from './strands.js';

// The minigames on the island itself: coconuts in the crown of the real palm,
// a rod and a net over the real water. The rules run in the native engine
// (HarvestGame.java, SceneFrame.java), here is only what they look like.
const COCONUT = 3, ROD = 14, NET = 83;
const FOAM = 0xfff3cf, GOLD = 0xffc85e, ROPE = 0xe6d3a5, WOOD = 0xa8713f, CANE = 0xc9924f;
// The heart of a crown to the edge of the coconuts, and one coconut.
const REACH = .98, NUT = .235, FISH = .95;
const V = (x = 0, y = 0, z = 0) => new T.Vector3(x, y, z);

function painted(geometry, paint) {
    const g = geometry.index ? geometry.toNonIndexed() : geometry, at = g.attributes.position, colours = new Float32Array(at.count * 3), c = new T.Color();
    for (let i = 0; i < at.count; i++) c.set(paint(at.getX(i), at.getY(i), at.getZ(i))).toArray(colours, 3 * i);
    g.setAttribute('color', new T.BufferAttribute(colours, 3));
    g.deleteAttribute('uv');
    return g;
}
function coconut() {
    const husk = new T.SphereGeometry(1, 18, 13), at = husk.attributes.position;
    for (let i = 0; i < at.count; i++) {
        const x = at.getX(i), y = at.getY(i), z = at.getZ(i), f = 1 + .035 * Math.sin(9 * Math.atan2(x, z)) * (1 - y * y);
        at.setXYZ(i, x * f, y * 1.08, z * f);
    }
    husk.computeVertexNormals();
    const parts = [painted(husk, (x, y, z) => Math.sin(23 * Math.atan2(x, z) + 3 * y) > .55 ? 0x7a4a26 : y > .35 ? 0xb98652 : 0x9a653a)];
    // The three eyes look at the player.
    for (const [x, y] of [[-.24, .20], [.24, .20], [0, -.16]]) parts.push(painted(new T.SphereGeometry(.10, 8, 6).translate(x, y, .97), () => 0x21100a));
    return mergeGeometries(parts);
}
function bobber() {
    return mergeGeometries([
        painted(new T.SphereGeometry(.17, 18, 12), (x, y) => y > .002 ? 0xe23a28 : 0xfdfaf0),
        painted(new T.CylinderGeometry(.022, .022, .2, 7).translate(0, .23, 0), () => 0xf4e6c0),
    ]);
}
// Seen from above, the head along +x.
function fish() {
    const s = new T.Shape();
    s.moveTo(.50, 0);
    s.quadraticCurveTo(.18, .24, -.28, .05);
    s.lineTo(-.55, .19);
    s.quadraticCurveTo(-.46, 0, -.55, -.19);
    s.lineTo(-.28, -.05);
    s.quadraticCurveTo(.18, -.24, .50, 0);
    return new T.ShapeGeometry(s, 8).rotateX(-Math.PI / 2);
}

export function minigames(scene, kit) {
    const { mark, strand } = kit, matte = new T.MeshLambertMaterial({ vertexColors: true });
    // For native.js: no shadow falls on them.
    matte.userData.free = true;
    const root = new T.Group();
    root.visible = false;
    scene.add(root);
    const add = (geometry, material, count = 0) => {
        const mesh = count ? new T.InstancedMesh(geometry, material, count) : new T.Mesh(geometry, material);
        mesh.frustumCulled = false;
        root.add(mesh);
        return mesh;
    };
    // The coconuts hang among the leaves, yet every one of them is to be seen: they
    // are drawn as if they were `nearer` metres closer. That is behind Robinson, or
    // well above him.
    const nearer = { value: 0 }, hanging = matte.clone();
    hanging.userData.nearer = nearer;
    hanging.onBeforeCompile = shader => {
        shader.uniforms.nearer = nearer;
        shader.vertexShader = 'uniform float nearer;\n' + shader.vertexShader.replace('#include <project_vertex>', `#include <project_vertex>
            vec4 front = projectionMatrix * vec4(mvPosition.xy, mvPosition.z + nearer, 1.);
            gl_Position.z = front.z / front.w * gl_Position.w;`);
    };
    const nuts = add(coconut(), hanging, 7), bob = add(bobber(), matte);
    const stone = add(painted(new T.IcosahedronGeometry(.085, 1), y => 0x8b9088), matte);
    nuts.castShadow = true;
    const flat = (colour, opacity) => new T.MeshBasicMaterial({ name: 'flat', color: colour, transparent: true, opacity, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -8 });
    // The fish on his line, when it is out of the water: the same as it lies in the backpack (items.js).
    const catches = new Map();
    let shown;
    function creature(id) {
        if (!catches.has(id)) {
            const made = kit.make?.(id) ?? null;
            if (made) { made.visible = false; root.add(made); }
            catches.set(id, made);
        }
        return catches.get(id);
    }
    const shoal = add(fish(), flat(0x08324a, .74), 12);
    const ripples = Array.from({ length: 3 }, () => add(new T.RingGeometry(.93, 1, 40).rotateX(-Math.PI / 2), flat(0xffffff, .5)));
    const web = add(new T.CircleGeometry(1, 40).rotateX(-Math.PI / 2), flat(0xffffff, .16));
    for (const mesh of [shoal, web, ...ripples]) mesh.renderOrder = 6;

    const matrix = new T.Matrix4(), turn = new T.Quaternion(), size = V(), at = V(), right = V(), ahead = V(), crown = V(), hand = V(), tip = V(), end = V(), knee = V(), a = V(), b = V();
    const Y = V(0, 1, 0), lean = new T.Euler();
    let world;
    const water = (x, z) => Math.max(0, world.height(x, z)) + .05;
    const over = (x, z, y, out) => out.set(x * TILE, y, z * TILE);

    function ripple(i, x, y, z, r, alpha) {
        ripples[i].visible = alpha > .01;
        ripples[i].position.set(x, y, z);
        ripples[i].scale.setScalar(r);
        ripples[i].material.opacity = alpha;
    }
    function swim(i, x, z, angle, scale, y = water(x, z)) {
        turn.setFromAxisAngle(Y, -angle);
        shoal.setMatrixAt(i, matrix.compose(over(x, z, y, at), turn, size.set(scale, 1, scale)));
    }

    // ---- the palm

    function coconuts(game) {
        const palm = world.crown(game.palm % 180, Math.floor(game.palm / 180), crown), reach = REACH * (.62 + .43 * palm);
        const place = (u, v, out) => out.copy(crown).addScaledVector(right, u * reach).setY(crown.y + v * reach);
        nuts.count = game.nuts.length;
        world.sight?.value.set(crown.x, crown.y, crown.z, 1);
        hand.copy(kit.arms.left);
        nearer.value = Math.max(3.3, Math.min(6, a.copy(crown).sub(hand).dot(ahead) - .8));
        game.nuts.forEach(([u, v, hits, fall, left, marked, shake], i) => {
            place(u + shake * .07, v, at);
            // In front of the trunk and the ribs of the leaves.
            at.addScaledVector(ahead, -.42);
            if (fall > 0) {
                const ground = Math.max(0, world.height(at.x / TILE, at.z / TILE)) + NUT * .9;
                at.addScaledVector(right, u * .5 * fall);
                if (fall < 1) strand.add(a.copy(at).setY(at.y + (ground - at.y) * fall + .35), b.copy(a).setY(a.y + .45), .012, 0xffffff);
                at.y += (ground - at.y) * fall;
            }
            turn.setFromEuler(lean.set(.5 * Math.sin(i * 2.3) - 2.2 * fall, game.look + 1.1 + i * 2.4, .4 * Math.sin(i * 4.1) + .3 * shake));
            nuts.setMatrixAt(i, matrix.compose(at, turn, size.setScalar(NUT)));
            if (marked) mark.add(RING, at, NUT * 1.75, GOLD);
            else if (hits === 1) mark.add(RING, at, NUT * 1.75, FOAM, left);
        });
        nuts.instanceMatrix.needsUpdate = true;
        if (game.pull) {
            const [u, v, dx, dy] = game.pull;
            mark.dots(hand, place(u, v, end), .5, 16);
            sling(dx, dy);
        } else if (game.stone) sling(0, 0);
        stone.visible = !!game.stone;
        if (!game.stone) return;
        const [u, v, flight] = game.stone, t = Math.min(1, flight), past = Math.max(0, flight - 1);
        place(u, v, end);
        stone.position.lerpVectors(hand, end, t + past * .35);
        stone.position.y += 4 * .5 * t * (1 - t) - past * past * 7;
    }
    function sling(dx, dy) {
        const fork = side => (t, out) => bend(a.copy(hand).setY(hand.y - .02), knee.copy(hand).addScaledVector(right, side * .16).setY(hand.y + .05), b.copy(hand).addScaledVector(right, side * .12).setY(hand.y + .27), t, out);
        strand.add(end.copy(hand).setY(hand.y - .20), at.copy(hand), .026, WOOD);
        end.copy(hand).addScaledVector(right, dx * .34).addScaledVector(ahead, -.30 * Math.hypot(dx, dy)).setY(hand.y + .22 - dy * .24);
        const pouch = tip.copy(end);
        for (const side of [-1, 1]) {
            strand.curve(fork(side), 5, .021, WOOD);
            strand.add(at.copy(hand).addScaledVector(right, side * .12).setY(hand.y + .26), pouch, .008, ROPE);
        }
    }

    // ---- the rod

    function rod(game) {
        const [bx, bz, cast, dip] = game.bob, [fx, fz, swimming] = game.fish, [reeled, tension] = game.line, landing = game.phase === 4, reeling = game.phase === 3 || landing, side = game.side ?? -1;
        const leap = game.jump === undefined ? 0 : 4 * game.jump * (1 - game.jump), up = landing ? T.MathUtils.smoothstep(game.lift ?? 0, 0, .8) : 0;
        const strain = landing ? .55 - .35 * up : reeling ? .3 + .7 * tension : game.phase === 2 ? .35 : .08;
        hand.copy(kit.arms.left).lerp(kit.arms.right, .5);
        const near = kit.hero.position;
        let x = bx, z = bz;
        if (reeling) {
            // The fish comes in along the line, to the edge of the water at his feet.
            const foot = Math.min(1, reeled) * .72;
            x = fx + (near.x / TILE - fx) * foot;
            z = fz + (near.z / TILE - fz) * foot;
        }
        const y = water(x, z);
        over(x, z, y, end);
        // The rod leans aside, to the side of the water, out of the way of the view.
        tip.copy(hand).addScaledVector(ahead, 1.35 + .25 * strain).addScaledVector(right, .95 * side).setY(hand.y + 1.62 - .95 * strain);
        knee.copy(hand).lerp(tip, .5).setY(hand.y + .72 + .30 * strain);
        a.copy(hand).addScaledVector(ahead, -.30).setY(hand.y - .22);
        strand.add(a, hand, .040, 0x5d3a1e);
        strand.curve((t, out) => bend(hand, knee, tip, t, out), 11, t => .036 - .024 * t, CANE);
        // Out of the water it swings to him on the short line; a leap goes high and falls back.
        if (landing) end.lerp(at.copy(tip).addScaledVector(ahead, -.35).setY(tip.y - 1.15), up).addScaledVector(right, .12 * up * Math.sin(game.seconds * 5));
        else end.y += 1.25 * leap;
        const body = leap > 0 || landing ? creature(game.catch) : null;
        if (shown && shown !== body) shown.visible = false;
        shown = body;
        if (body) {
            body.visible = true;
            const head = Math.atan2(near.x - end.x, near.z - end.z);
            // Head first out of the water and head first back; on the line it hangs by the mouth and beats its tail.
            body.rotation.set(1, head - Math.PI / 2 + .35 * Math.sin(game.seconds * 21) * (landing ? up : 1), landing ? 1.35 * up : 1.1 * (1 - 2 * game.jump), 'YZX');
            body.position.copy(end);
            body.scale.setScalar(FISH * (1 + .3 * (game.puff ?? 0)));
        }
        bob.visible = !reeling;
        bob.position.copy(end);
        if (cast < 1) {
            bob.position.lerpVectors(tip, end, cast);
            bob.position.y += 4 * 1.5 * cast * (1 - cast);
        } else bob.position.y += .035 * Math.sin(game.seconds * 2.6) - .20 * dip;
        bob.rotation.set(.25 * Math.sin(game.seconds * 1.9), 0, .22 * Math.sin(game.seconds * 2.3) + .6 * dip);
        const sag = reeling ? .02 : .35 * cast;
        const line = b.copy(bob.visible ? bob.position : end).setY((bob.visible ? bob.position.y + .24 : end.y));
        const middle = knee.copy(tip).lerp(line, .5).setY((tip.y + line.y) / 2 - sag);
        strand.curve((t, out) => bend(tip, middle, line, t, out), 12, .011, 0xffffff);
        const busy = dip > .3;
        for (let i = 0; i < 3; i++) {
            const t = (game.seconds * (busy ? 1.5 : .5) + i / 3) % 1;
            ripple(i, x * TILE, y, z * TILE, .18 + .75 * t, cast < 1 || landing && up > .7 ? 0 : (busy ? .85 : .4) * (1 - t));
        }
        shoal.count = 0;
        if (game.phase === 1 || reeling && !landing) {
            shoal.count = 1;
            const toward = Math.atan2(z - near.z / TILE, x - near.x / TILE);
            if (reeling) swim(0, x, z, toward + .5 * Math.sin(game.seconds * 9), (1.05 + .45 * (game.puff ?? 0)) * (1 - .45 * leap), y + .01);
            else swim(0, fx, fz, swimming + Math.PI / 2, .85);
            shoal.instanceMatrix.needsUpdate = true;
        }
        if (game.phase === 2) mark.add(ALERT, at.copy(end).setY(end.y + 1.05), .56 + .06 * Math.sin(game.seconds * 14), 0xffe08a);
    }

    // ---- the net

    const around = (centre, r, i, n, out) => out.set(centre.x + r * Math.cos(i / n * 2 * Math.PI), centre.y, centre.z + r * Math.sin(i / n * 2 * Math.PI));
    function mesh(centre, r, thick, colour) {
        for (let i = 0; i < 28; i++) strand.add(around(centre, r, i, 28, a), around(centre, r, i + 1, 28, b), thick, colour);
        for (let i = -2; i <= 2; i++) {
            const off = i * r / 2.6, half = Math.sqrt(r * r - off * off);
            strand.add(a.set(centre.x + off, centre.y, centre.z - half), b.set(centre.x + off, centre.y, centre.z + half), thick * .45, ROPE);
            strand.add(a.set(centre.x - half, centre.y, centre.z + off), b.set(centre.x + half, centre.y, centre.z + off), thick * .45, ROPE);
        }
        web.visible = true;
        web.position.copy(centre);
        web.scale.setScalar(r);
    }
    function net(game) {
        let i = 0;
        for (const [x, z, angle] of game.shoal) swim(i++, x, z, angle + .22 * Math.sin(game.seconds * 9 + i * 2), .82);
        hand.copy(kit.arms.left).lerp(kit.arms.right, .5);
        web.visible = false;
        ripple(0, 0, 0, 0, 1, 0);
        if (game.net) {
            const [x, z, r] = game.net;
            over(x, z, water(x, z) + .04, end);
            mesh(end, r * TILE, .032, FOAM);
            mark.dots(hand, end, .7, 13);
        } else if (game.cast) {
            const [x, z, r, flight, hauled, caught] = game.cast, t = Math.min(1, flight), near = kit.hero.position;
            over(x, z, water(x, z) + .04, end);
            at.lerpVectors(hand, end, t).setY(hand.y + (end.y - hand.y) * t + 4 * .9 * t * (1 - t));
            const centre = knee.copy(at);
            centre.x += (near.x + ahead.x * .8 - centre.x) * hauled * .85;
            centre.z += (near.z + ahead.z * .8 - centre.z) * hauled * .85;
            const wide = r * TILE * (.25 + .75 * t) * (1 - .7 * hauled);
            mesh(centre, wide, .032, FOAM);
            strand.add(hand, centre, .012, ROPE);
            if (t === 1) for (let k = 0; k < Math.min(6, caught) && i < 12; k++)
                swim(i++, (centre.x + Math.cos(k * 2.4) * wide * .5) / TILE, (centre.z + Math.sin(k * 2.4) * wide * .5) / TILE, k * 2.4 + game.seconds * 3, .55, centre.y + .02);
            const splash = (flight - 1) / .8;
            if (splash > 0 && splash < 1) ripple(0, end.x, end.y, end.z, r * TILE * (1 + .5 * splash), .8 * (1 - splash));
        }
        shoal.count = i;
        shoal.instanceMatrix.needsUpdate = true;
    }

    const draws = { [COCONUT]: coconuts, [ROD]: rod, [NET]: net };
    return {
        // The top of the crown he throws at, for the camera (fitBoth in follow.js).
        top: () => end.copy(crown).setY(crown.y + 1.1),
        // What his arms do in the game.
        pose: game => game.tool === ROD ? 'rod' : game.tool === NET ? (game.net || game.cast && game.cast[3] < 1 ? 'net' : null) : game.pull || game.stone ? 'draw' : null,
        update(game, ground) {
            root.visible = !!game;
            ground?.sight?.value.setW(0);
            if (!game) return;
            world = ground;
            // Right and ahead on the screen (FieldView.java turns the camera to `look`).
            right.set(Math.cos(game.look), 0, -Math.sin(game.look));
            ahead.set(-Math.sin(game.look), 0, -Math.cos(game.look));
            nuts.visible = game.tool === COCONUT;
            stone.visible = false;
            if (shown) shown.visible = false;
            bob.visible = game.tool === ROD;
            shoal.visible = game.tool !== COCONUT;
            web.visible = false;
            for (const ring of ripples) ring.visible = false;
            draws[game.tool](game);
        },
    };
}
