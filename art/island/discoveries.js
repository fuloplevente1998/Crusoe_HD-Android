import * as T from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { TILE } from './landscape.js';
import './mist.js';
import { boulder } from './boulder.js';
import { crafted } from './craft.js';
import { Sculpt, mix } from './sculpt.js';

// The places to find on the main island (Discoveries.java): the mouth of a
// cave in a wall of rock, a stash under piled stones, and the cross that the
// finished map leads to. Where they are and what is left comes from the game.
const CAVE = 1, STASH = 2, CROSS = 3;
// Tiles from Robinson at which a place is built, and at which it goes out of sight.
const SEEN = 44;

const { sin, cos, PI } = Math;
const STONE = 0x9a9182, PALE = 0xb9b09c, WOOD = 0x8a5a34, RAG = 0xc2402f;

// Three to five stones on top of each other, and a stick with a red rag.
function pile(s, emptied) {
    const stones = emptied
        ? [[-.42, .11, .22, .24, .12], [.36, .10, .34, .22, .11], [.10, .08, -.40, .19, .09], [-.52, .07, -.26, .15, .08], [.56, .07, -.12, .14, .07]]
        : [[-.10, .13, .04, .40, .16], [.10, .38, .0, .32, .14], [-.03, .59, .03, .25, .11], [.05, .76, 0, .18, .09], [.0, .89, .02, .11, .07], [.44, .08, .24, .17, .09], [-.48, .08, -.12, .15, .08]];
    stones.forEach(([x, y, z, wide, high], i) => s.at([x, y, z], [.10 * sin(i * 2.3), i * 1.9, .10 * cos(i * 1.7)], 1, r =>
        r.ball([0, 0, 0], [wide, high, wide * .82], (a, b, c) => mix(STONE, PALE, .5 + .5 * sin(a * 9 + i) + b), 'stone', { nu: 16, nv: 10, bump: (u, v) => 1 + .07 * sin(u * 17 + i * 3) * sin(v * 9) })));
    if (emptied) {
        // The hollow under them, freshly opened.
        s.ball([0, .015, 0], [.34, .03, .28], 0x3a2a1c, 'skin', { nu: 16, nv: 6 });
        s.tube([[-.30, .05, .52], [.10, .06, .60], [.52, .05, .50]], .022, WOOD, 'wood', { sides: 6, steps: 6 });
        return;
    }
    s.tube([[-.34, 0, -.16], [-.30, .60, -.15], [-.35, 1.32, -.17]], .024, WOOD, 'wood', { sides: 7, steps: 8 });
    s.sheet((u, v) => [-.34 + .40 * u, 1.27 - .26 * v - .10 * u * u, -.17 + .05 * sin(u * 7) * u], 8, 5, RAG, 'cloth');
}

// Two weathered planks over a spot of turned sand; a dug hole afterwards.
function cross(s, emptied) {
    if (emptied) {
        s.ball([0, .01, 0], [.78, .03, .62], 0x4a3626, 'skin', { nu: 20, nv: 6 });
        for (let i = 0; i < 16; i++) {
            const a = i / 16 * 2 * PI;
            s.ball([.86 * cos(a), .05, .70 * sin(a)], [.22 + .05 * sin(i * 5), .11 + .03 * cos(i * 3), .18], 0xb48f5e, 'skin', { nu: 10, nv: 7 });
        }
        return;
    }
    for (const turn of [PI / 4, -PI / 4]) s.at([0, turn > 0 ? .07 : .12, 0], [0, turn, 0], 1, p =>
        p.box([0, 0, 0], [1.62, .07, .24], (x, y, z) => mix(0xb98a58, 0xe6c08a, .5 + .4 * sin(x * 7 + z * 20)), 'wood', { worn: .3 }));
    s.tube([[-.10, .20, -.10], [.02, .23, .02], [.11, .20, .10]], .03, 0xd8ae70, 'straw', { sides: 6, steps: 6 });
    s.tube([[.10, .20, -.10], [-.02, .24, .02], [-.11, .20, .10]], .03, 0xd8ae70, 'straw', { sides: 6, steps: 6 });
}

const shapes = new Map();
function shape(name, draw) {
    if (!shapes.has(name)) {
        const model = new Sculpt(name.length * 31 + 7);
        draw(model);
        shapes.set(name, crafted(model.geometry(), name));
    }
    return shapes.get(name);
}

// The dark behind the mouth: a hollow that loses the light within a step.
const WIDE = .84, HIGH = 1.92;
// The paint of a boulder (boulder.js) counts from its foot: moss below, bare stone above.
const GROWN = 1.9;
let hollow;
function dark() {
    if (hollow) return hollow;
    const outline = new T.Shape();
    outline.moveTo(-WIDE, -.4);
    outline.lineTo(-WIDE, HIGH * .55);
    outline.bezierCurveTo(-WIDE, HIGH * .9, -WIDE * .5, HIGH, 0, HIGH);
    outline.bezierCurveTo(WIDE * .5, HIGH, WIDE, HIGH * .9, WIDE, HIGH * .55);
    outline.lineTo(WIDE, -.4);
    const geometry = new T.ShapeGeometry(outline, 14);
    hollow = new T.Mesh(geometry, new T.ShaderMaterial({
        name: 'hollow', fog: true, uniforms: T.UniformsUtils.clone(T.UniformsLib.fog),
        vertexShader: `varying vec2 at;
            #include <fog_pars_vertex>
            void main(){
                at=position.xy;
                vec4 mvPosition=modelViewMatrix*vec4(position,1.);
                gl_Position=projectionMatrix*mvPosition;
                #include <fog_vertex>
            }`,
        fragmentShader: `varying vec2 at;
            #include <fog_pars_fragment>
            void main(){
                // A last grey of the stone at the rim, blackness further in.
                float rim=smoothstep(.45,1.05,length(vec2(at.x/${WIDE.toFixed(2)},(at.y-.8)/1.12)));
                float ground=1.-smoothstep(-.05,.42,at.y);
                gl_FragColor=vec4(mix(vec3(.006,.007,.010),vec3(.060,.052,.044),max(rim*.55,ground*.8)),1.);
                #include <colorspace_fragment>
                #include <fog_fragment>
            }`,
    }));
    return hollow;
}

// Boulders around the mouth: [x, y, z, width, height, depth, turn]. z runs into the wall.
const FRAME = [[-1.26, .52, -.10, 1.0, 1.25, 1.05, .4], [1.28, .50, -.12, 1.05, 1.2, 1.1, 2.1], [-1.18, 1.42, -.22, .92, 1.0, 1.0, 1.2], [1.20, 1.40, -.24, .95, 1.05, 1.0, 3.9],
    [-.62, 2.26, -.24, 1.12, .80, 1.05, 5.1], [.60, 2.30, -.26, 1.15, .84, 1.05, .9], [0, 2.86, -.62, 1.35, .85, 1.1, 2.7], [-1.72, .95, -.85, 1.15, 1.7, 1.2, 4.4], [1.76, .95, -.90, 1.15, 1.75, 1.25, 1.6],
    [-1.02, 2.62, -1.05, 1.2, 1.1, 1.2, 3.3], [1.06, 2.66, -1.10, 1.2, 1.1, 1.2, .2], [-1.02, .10, .42, .42, .34, .42, .7], [1.10, .08, .50, .36, .28, .38, 2.4]];
function mouth(kit, world) {
    if (!shapes.has('mouth')) {
        const rock = boulder(kit.getObjectByName('rock').geometry, 4);
        rock.computeBoundingBox();
        const size = rock.boundingBox.getSize(new T.Vector3()), centre = rock.boundingBox.getCenter(new T.Vector3());
        shapes.set('mouth', mergeGeometries(FRAME.map(([x, y, z, w, h, d, turn]) => rock.clone().translate(-centre.x, -centre.y, -centre.z)
            .rotateY(turn).scale(w / size.x, h / size.y, d / size.z).translate(x, y, z).scale(1 / GROWN, 1 / GROWN, 1 / GROWN))));
    }
    const model = new T.Group(), hole = dark().clone();
    hole.position.z = -.30;
    const stones = new T.Mesh(shapes.get('mouth'), world.stone);
    stones.scale.setScalar(GROWN);
    model.add(stones, hole);
    return model;
}

export function discoveries(map, world, kit) {
    const root = new T.Group(), shown = new Map();
    world.root.add(root);
    let places = [];
    const heightAt = (x, z) => Math.max(.025, world.height(x, z));

    function build(kind, tile, emptied) {
        const tx = tile % 180, tz = Math.floor(tile / 180);
        let model;
        if (kind === CAVE) {
            model = mouth(kit, world);
            // He stands on the tile below. The mouth is where the ground before the wall ends.
            const floor = heightAt(tx, tz + 1);
            let z = tz + 1;
            while (z > tz + .45 && heightAt(tx, z - .05) < floor + .22) z -= .05;
            model.position.set(tx * TILE, floor, z * TILE);
        } else {
            const name = (kind === STASH ? 'pile' : 'cross') + (emptied ? ' emptied' : '');
            model = new T.Group();
            model.add(new T.Mesh(shape(name, s => (kind === STASH ? pile : cross)(s, emptied)), world.weathered));
            model.position.set(tx * TILE, heightAt(tx, tz), tz * TILE);
            model.rotation.y = kind === STASH ? .3 * sin(tile) : 0;
            model.scale.setScalar(kind === STASH ? 1.45 : 1.25);
        }
        model.traverse(o => { o.castShadow = o.receiveShadow = true; });
        Object.assign(model.userData, { tx, tz });
        root.add(model);
        return model;
    }
    return {
        update({ finds, x, z }) {
            if (finds) {
                const now = new Set(finds.map(String));
                for (const [key, model] of shown) if (!now.has(key)) { root.remove(model); shown.delete(key); }
                places = finds;
            }
            for (const place of places) {
                const [kind, tile, emptied] = place, key = String(place);
                const near = Math.hypot(tile % 180 - x, Math.floor(tile / 180) - z) < SEEN;
                if (near && !shown.has(key)) shown.set(key, build(kind, tile, emptied));
                if (shown.has(key)) shown.get(key).visible = near;
            }
        },
    };
}
