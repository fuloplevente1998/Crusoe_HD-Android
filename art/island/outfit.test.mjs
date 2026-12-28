import { readFile } from 'node:fs/promises';
import test from 'node:test';
import assert from 'node:assert/strict';
import * as T from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import { refineCastaway } from './refine.js';
import { trimCastaway } from './attire.js';
import { finishCastaway, groundedWalk, lowerWardrobe } from './castaway.js';
import { sculptRobinson } from './robinson.js';
import { cuts, outfits, threads } from './outfit.js';

async function castaway() {
    const bytes = await readFile(new URL('./Crusoe.glb', import.meta.url));
    const gltf = await new GLTFLoader().parseAsync(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength), '');
    const hero = gltf.scene.getObjectByName('Robinson');
    refineCastaway(hero);
    sculptRobinson(hero);
    trimCastaway(hero);
    hero.traverse(part => { if (part.isSkinnedMesh) threads(part.geometry); });
    return { hero, animations: gltf.animations };
}

test('every garment is sewn onto the figure and moves with it', async () => {
    const { hero, animations } = await castaway();
    const dress = lowerWardrobe(hero), sew = outfits(hero);
    const mixer = new T.AnimationMixer(hero);
    mixer.clipAction(T.AnimationClip.findByName(animations, 'Walk')).play();
    const slot = name => hero.getObjectByName('Sewn-' + name), seen = new Set(), point = new T.Vector3();
    for (let i = -1; i < 4; i++) {
        const [top, legs, feet] = i < 0 ? [-1, -1, -1] : [99 + i, 103 + i, 107 + i];
        dress(feet, legs, top);
        sew(top, feet, legs);
        assert.equal(slot('top').visible, i >= 0);
        assert.equal(slot('feet').visible, i >= 0);
        assert.ok(slot('legs').visible, 'the first torn shorts carry their fringe');
        for (const name of ['top', 'legs', 'feet']) {
            const mesh = slot(name), { geometry } = mesh;
            if (!mesh.visible) continue;
            assert.ok(!seen.has(geometry));
            seen.add(geometry);
            const { position, normal, grain, finish, skinWeight, skinIndex } = geometry.attributes;
            assert.ok(geometry.index.count / 3 < 7000, `${name} ${i}: ${geometry.index.count / 3}`);
            assert.equal(grain.count, position.count);
            assert.equal(finish.count, position.count);
            for (const a of [position, normal, skinWeight]) assert.ok(a.array.every(Number.isFinite), `${name} ${i}`);
            for (let v = 0; v < position.count; v++) {
                const sum = [0, 1, 2, 3].reduce((n, k) => n + skinWeight.getComponent(v, k), 0);
                assert.ok(Math.abs(sum - 1) < .01, `${name} ${i} weight ${sum}`);
                assert.ok(skinIndex.getX(v) < mesh.skeleton.bones.length);
                // Nothing floats away from the body or sinks into the sand.
                assert.ok(Math.hypot(position.getX(v), position.getZ(v)) < .72 && position.getY(v) > -.03 && position.getY(v) < 1.8, `${name} ${i}`);
            }
            for (const t of [.1, .35, .7]) {
                mixer.setTime(t);
                hero.updateMatrixWorld(true);
                mesh.skeleton.update();
                for (let v = 0; v < position.count; v += 7) {
                    mesh.getVertexPosition(v, point);
                    assert.ok(point.length() < 2.4 && point.y > -.06, `${name} ${i} leaves the body at ${t}`);
                }
            }
        }
    }
    // Garments are made once and then kept.
    const before = slot('top').geometry;
    sew(99, 107, 103);
    sew(102, 110, 106);
    assert.equal(slot('top').geometry, before);
});

test('worn cloth is pieced from colours that do not match', () => {
    for (const { dye } of cuts.tops) {
        const shades = new Set([[-.4, 1.3, 0], [.4, 1.3, 0], [0, 1.5, .2], [.1, 1.1, .2], [-.1, 1.1, .2]].map(p => new T.Color(dye(...p)).getHexString()));
        assert.ok(shades.size > 1);
    }
    for (const { dye, short } of cuts.legs) if (!short) assert.notEqual(dye(.1, .5), dye(.1, .85));
});

test('the bare body tapers to the sash and fits between the sleeves', async () => {
    const { hero } = await castaway();
    const { position } = hero.getObjectByName('Beach').geometry.attributes;
    // Dimensions in bind space, allowing for the spacing of the surface net.
    function section(at, left, right) {
        const points = [];
        for (let i = 0; i < position.count; i++) {
            const x = Math.abs(position.getX(i)), y = position.getY(i);
            if (Math.abs(y - at) < .024 && x >= left && x <= right) points.push(position.getZ(i));
        }
        return Math.max(...points) - Math.min(...points);
    }
    const chest = section(1.412, 0, .24), waist = section(1.11, 0, .22);
    const arm = section(1.285, .31, .48), calf = section(.38, 0, .32);
    assert.ok(chest > .35 && chest < .44, `chest ${chest}`);
    assert.ok(waist > .30 && waist < .37, `waist ${waist}`);
    assert.ok(arm > .19 && arm < .24, `arm ${arm}`);
    assert.ok(calf > .18 && calf < .22, `calf ${calf}`);
    for (let i = 0; i < position.count; i++) {
        const x = Math.abs(position.getX(i)), y = position.getY(i);
        if (y > 1.44) assert.ok(x < .43, `shoulder ${x}`);
        if (x < .24 && y > .7) assert.ok(y > .94, `skin below sash at ${y}`);
    }
});

test('muscles are volumes: the light finds them without any paint', async () => {
    const { hero } = await castaway();
    const { position, normal } = hero.getObjectByName('Beach').geometry.attributes;
    // How far the skin reaches between two distances from the middle, at a height.
    function reach(at, left, right, far) {
        let most = -1;
        for (let i = 0; i < position.count; i++) {
            const x = Math.abs(position.getX(i));
            if (Math.abs(position.getY(i) - at) < .014 && x >= left && x <= right) most = Math.max(most, far(x, position.getZ(i)));
        }
        return most;
    }
    const front = (x, z) => z, back = (x, z) => -z, wide = x => x;
    const over = reach(1.41, .03, .10, front) - reach(1.305, .03, .08, front), spine = reach(1.20, .02, .20, back) - reach(1.20, 0, .013, back), taper = reach(1.40, 0, .30, wide) - reach(1.12, 0, .30, wide);
    assert.ok(over > .030, `chest over the ribs ${over}`);
    assert.ok(spine > .016, `cords beside the spine ${spine}`);
    assert.ok(taper > .088, `shoulders over the waist ${taper}`);
    // And no smooth stretch on the way across the belly: it turns to one side and back.
    let turns = 0;
    for (let i = 0; i < position.count; i++) if (Math.abs(position.getY(i) - 1.186) < .012 && position.getX(i) > .005 && position.getX(i) < .11 && position.getZ(i) > 0) turns = Math.min(turns, normal.getX(i));
    assert.ok(turns < -.45, `beside the middle line ${turns}`);
});

test('the furrows between the muscles are darker in the paint too', async () => {
    const { hero } = await castaway();
    const { position, color } = hero.getObjectByName('Beach').geometry.attributes;
    // The mean brightness around a place of his front.
    function light(x, y) {
        let sum = 0, n = 0;
        for (let i = 0; i < position.count; i++) {
            if (position.getZ(i) < .05 || Math.hypot(position.getX(i) - x, position.getY(i) - y) > .020) continue;
            sum += color.getX(i) + color.getY(i) + color.getZ(i);
            n++;
        }
        assert.ok(n, `nothing at ${x} ${y}`);
        return sum / n;
    }
    for (const e of [-1, 1]) {
        assert.ok(light(e * .10, 1.325) < .75 * light(e * .10, 1.43), 'below the chest');
        assert.ok(light(0, 1.19) < .9 * light(e * .05, 1.19), 'between the muscles of the belly');
    }
});

test('the sculpted castaway keeps the rig, stands on the ground and fits the wardrobe', async () => {
    const { hero, animations } = await castaway();
    const hat = finishCastaway(hero), dress = lowerWardrobe(hero), names = ['Face', 'Bandana', 'Beach', 'Trousers_and_limbs'];
    hat.visible = false;
    let triangles = hero.getObjectByName('HairAndBeard').geometry.index.count / 3;
    for (const name of names) {
        const { geometry, skeleton } = hero.getObjectByName(name), { position, normal, skinIndex, skinWeight, finish, grain } = geometry.attributes;
        assert.ok(geometry.userData.sculpted, name);
        triangles += geometry.index.count / 3;
        assert.equal(finish.count, position.count);
        assert.equal(grain.count, position.count);
        for (let i = 0; i < position.count; i++) {
            const sum = [0, 1, 2, 3].reduce((n, k) => n + skinWeight.getComponent(i, k), 0);
            assert.ok(Math.abs(sum - 1) < .01, `${name} weight ${sum}`);
            assert.ok(skinIndex.getX(i) < skeleton.bones.length);
            assert.ok(Math.abs(Math.hypot(normal.getX(i), normal.getY(i), normal.getZ(i)) - 1) < .02, `${name} normal ${i}`);
        }
    }
    // One figure on the screen, and the only one with sculpted muscles, fingers and locks of hair.
    assert.ok(triangles < 41000, `${triangles} triangles`);
    const mixer = new T.AnimationMixer(hero), point = new T.Vector3(), beach = hero.getObjectByName('Beach');
    mixer.clipAction(groundedWalk(T.AnimationClip.findByName(animations, 'Walk'))).play();
    dress(-1, -1);
    for (let frame = 0; frame < 48; frame += 3) {
        mixer.setTime(frame / 48);
        hero.updateMatrixWorld(true);
        beach.skeleton.update();
        let sole = Infinity;
        for (let i = 0; i < beach.geometry.attributes.position.count; i++) if (beach.geometry.attributes.position.getY(i) < .3) sole = Math.min(sole, beach.getVertexPosition(i, point).y);
        assert.ok(Math.abs(sole - .012) < .03, `frame ${frame} height ${sole}`);
    }
    // Every garment hangs loose on the thigh; only long ones cover the knee.
    dress(-1, 104);
    const { position } = hero.getObjectByName('Trousers_and_limbs').geometry.attributes, bare = position.array.slice(), looser = () => {
        let thigh = 0, knee = 0;
        for (let i = 0; i < position.count; i++) {
            const move = Math.hypot(...[0, 1, 2].map(k => position.array[3 * i + k] - bare[3 * i + k])), y = bare[3 * i + 1];
            if (y > .72) thigh = Math.max(thigh, move); else if (y < .69) knee = Math.max(knee, move);
        }
        return [thigh, knee];
    };
    dress(-1, 103);
    const [thigh, below] = looser();
    assert.ok(thigh < .001 && below > .015 && below < .045, `${thigh} ${below}`);
    dress(-1, 104);
    assert.deepEqual(looser(), [0, 0]);
    // The torn blue shorts reach to just above the knee and stop there.
    dress(-1, -1);
    let hem = 0;
    for (let i = 0; i < position.count; i++) {
        const y = bare[3 * i + 1], move = Math.hypot(...[0, 1, 2].map(k => position.array[3 * i + k] - bare[3 * i + k]));
        if (y < .60) assert.equal(move, 0); else if (y < .69) hem = Math.max(hem, move);
    }
    assert.ok(hem > .02 && hem < .10, `hem ${hem}`);
    // The shirt and the boots hide only what they cover.
    for (const [shirt, shoes] of [[true, false], [true, true], [false, true], [false, false]]) {
        dress(shoes ? 107 : -1, -1, shirt ? 99 : -1);
        const { index, drawRange, attributes } = beach.geometry;
        assert.equal(beach.visible, !(shirt && shoes));
        for (let i = 0; i < index.count; i += 3) {
            const covered = attributes.position.getY(index.getX(i)) > .7 ? shirt : shoes;
            assert.equal(i >= drawRange.start && i < drawRange.start + drawRange.count, !covered);
        }
    }
});

test('his head is worn smaller, the face, the headband and the hair alike', async () => {
    const { hero } = await castaway();
    finishCastaway(hero);
    hero.updateMatrixWorld(true);
    const box = object => {
        const out = new T.Box3(), p = new T.Vector3(), { position } = object.geometry.attributes;
        object.skeleton?.update();
        for (let i = 0; i < position.count; i++) out.expandByPoint(object.isSkinnedMesh ? object.getVertexPosition(i, p).applyMatrix4(object.matrixWorld) : p.fromBufferAttribute(position, i).applyMatrix4(object.matrixWorld));
        return out;
    };
    const wide = b => b.max.x - b.min.x, face = box(hero.getObjectByName('Face')), band = box(hero.getObjectByName('Bandana')), hair = box(hero.getObjectByName('HairAndBeard')), body = box(hero.getObjectByName('Beach'));
    // From ear to ear about half of his shoulders, as nearly as the drawn one allows.
    const share = wide(face) / wide(body);
    assert.ok(share > .42 && share < .56, `head ${share}`);
    assert.ok(band.min.y > face.min.y && band.max.y < hair.max.y && wide(band) < wide(hair), 'the headband on the head, under the hair');
});

test('the trim of a sleeve comes along when he lifts his arms', async () => {
    const { hero } = await castaway();
    const dress = lowerWardrobe(hero), sew = outfits(hero), a = new T.Vector3(), b = new T.Vector3();
    hero.updateMatrixWorld(true);
    for (const [name, way] of [['ArmL', -1], ['ArmR', 1]]) hero.getObjectByName(name).quaternion.premultiply(new T.Quaternion().setFromAxisAngle(new T.Vector3(0, 0, 1), way * -2.0));
    hero.updateMatrixWorld(true);
    for (const top of [99, 100, 101, 102]) {
        dress(-1, -1, top);
        sew(top, -1, -1);
        const mesh = hero.getObjectByName('Sewn-top'), { index, attributes: { position } } = mesh.geometry;
        mesh.skeleton.update();
        let lifted = 0;
        for (let i = 0; i < index.count; i += 3) for (const k of [1, 2]) {
            const [p, q] = [index.getX(i), index.getX(i + k)], before = a.fromBufferAttribute(position, p).distanceTo(b.fromBufferAttribute(position, q));
            // In the armpit cloth and stitches give; around the arm they do not.
            if (position.getY(p) > 1.3 || position.getY(q) > 1.3) continue;
            const now = mesh.getVertexPosition(p, a).distanceTo(mesh.getVertexPosition(q, b));
            assert.ok(now < before + .14, `${top}: a thread of ${before} is drawn out to ${now}`);
            lifted = Math.max(lifted, a.y);
        }
        assert.ok(lifted > 1.6, `the arms are up: ${lifted}`);
    }
});
