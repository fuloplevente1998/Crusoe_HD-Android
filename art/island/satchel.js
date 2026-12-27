import * as T from 'three';
import { Sculpt, mix } from './sculpt.js';

const CANVAS = 0xb58a52, HIDE = 0x80552f, CORD = 0xc49961;
const DEPTH = [.085, .16, .255];
const signedRoot = n => Math.sign(n) * Math.sqrt(Math.abs(n));

function cut(level, dressed) {
    const s = new Sculpt(13), depth = DEPTH[level], seam = dressed ? -.232 : -.196;
    const profile = [
        [1.01, 0, 0], [1.035, .185, .67], [1.09, .235, 1],
        [1.30, .239, .93], [1.45, .218, .69], [1.477, .18, .43], [1.485, 0, 0],
    ];
    const middle = y => seam - .032 * T.MathUtils.smoothstep(y, 1.06, 1.46) - depth / 2;
    s.sheet((u, v) => {
        const [y, wide, fullness] = profile[Math.round(v * (profile.length - 1))], a = u % 1 * 2 * Math.PI;
        return [wide * signedRoot(Math.sin(a)) - .025, y, middle(y) + depth * .5 * fullness * signedRoot(Math.cos(a))];
    }, 16, profile.length - 1, (x, y, z, u) => mix(CANVAS, HIDE,
        .14 + .26 * (1 - T.MathUtils.smoothstep(y, 1.035, 1.20)) + .07 * Math.cos(u * 54 + y * 31)), 'cloth');

    // The flap rolls over the rim and hangs over the outer face.
    const bottom = u => 1.24 + .031 * Math.abs(2 * u - 1) ** 3;
    const flap = (u, v, lift = 0) => {
        const y = bottom(u) + (1.486 - bottom(u)) * v;
        const x = -.025 + (2 * u - 1) * (.227 - .039 * v);
        const fold = .021 * Math.cos((2 * u - 1) * 1.6) * (1 - v);
        const thickness = T.MathUtils.lerp(.47, .28, T.MathUtils.smoothstep(y, 1.33, 1.486));
        return [x, y, middle(y) - thickness * depth - .023 - fold - lift];
    };
    s.sheet(flap, 8, 6, (x, y, z, u, v) => mix(0xc9a571, HIDE, .1 + .21 * (1 - Math.sin(Math.PI * u)) + .045 * Math.cos(v * 18 + u * 11)),
        'cloth', { flip: true });
    const edge = Array.from({ length: 10 }, (_, i) => flap(i / 9, 0, .003));
    s.tube(edge, .010, HIDE, 'leather', { sides: 5, steps: 10 });
    s.tube(Array.from({ length: 9 }, (_, i) => flap(.1 + i * .1, .05, .006)),
        .0038, CORD, 'straw', { sides: 4, steps: 8 });

    // A loop and a short driftwood toggle close the flap.
    const [x, y, z] = flap(.49, .08, .018);
    s.tube([[x, y + .048, z], [x + .026, y + .008, z], [x, y - .038, z + .009],
        [x - .026, y + .008, z]], .008, CORD, 'straw', { sides: 5, steps: 10, closed: true });
    s.tube([[x - .04, y - .025, z], [x + .04, y - .013, z]], .012, HIDE, 'wood', { sides: 6, steps: 2 });

    // The strap passes from the right shoulder diagonally across the chest
    // and around the opposite side. Give the sewn coats extra room.
    const room = dressed ? .041 : 0;
    const route = new T.CatmullRomCurve3([
        [.135, 1.38, seam - .045], [.195, 1.543 + room * .65, -.126 - room],
        [.221, 1.594 + room, .015], [.180 + room * .74, 1.504 + room * .50, .154 + room * 1.35],
        [.125 + room * .37, 1.409, .209 + room * 1.20], [.033, 1.292, .217 + room],
        [-.092, 1.176, .190 + room], [-.196, 1.10, .131 + room],
        [-.242 - room, 1.075, .018], [-.233 - room, 1.07, -.127],
        [-.186, 1.085, seam - .080],
    ].map(p => new T.Vector3(...p)));
    s.sheet((u, v) => {
        const p = route.getPoint(v), tangent = route.getTangent(v);
        const outward = new T.Vector3(p.x, Math.max(0, p.y - 1.48) * 2.8, p.z).normalize();
        const width = new T.Vector3().crossVectors(tangent, outward).normalize();
        const a = u % 1 * 2 * Math.PI;
        return p.addScaledVector(width, .033 * Math.cos(a)).addScaledVector(outward, .010 * Math.sin(a)).toArray();
    }, 6, 25, (x, y, z, u, v) => mix(HIDE, CORD, .49 + .30 * Math.cos(v * 176 + Math.sin(u * 18) * 2)), 'straw',
    { flip: true, grain: (u, v) => [v, .2 * u, 0] });
    return s.geometry();
}

/** One skinned piece, also picked up by native.js when its geometry changes. */
export function satchel(hero) {
    const beach = hero.getObjectByName('Beach'), pieces = new Map();
    const mesh = new T.SkinnedMesh(new T.BufferGeometry(), beach.material);
    const chest = beach.skeleton.bones.findIndex(bone => bone.name === 'Chest');
    mesh.name = 'Satchel';
    mesh.castShadow = mesh.receiveShadow = true;
    mesh.frustumCulled = false;
    beach.parent.add(mesh);
    mesh.bind(beach.skeleton, beach.bindMatrix);
    return (fullness, dressed = false) => {
        const level = DEPTH[fullness] === undefined ? 0 : fullness;
        const key = level + (dressed ? DEPTH.length : 0);
        if (!pieces.has(key)) {
            const shape = cut(level, dressed), count = shape.attributes.position.count;
            const joints = new Uint16Array(count * 4), weights = new Float32Array(count * 4);
            for (let i = 0; i < count; i++) {
                joints[i * 4] = chest;
                weights[i * 4] = 1;
            }
            shape.setAttribute('skinIndex', new T.BufferAttribute(joints, 4));
            shape.setAttribute('skinWeight', new T.BufferAttribute(weights, 4));
            shape.setAttribute('finish', new T.Float32BufferAttribute(new Float32Array(count * 2), 2));
            pieces.set(key, shape);
        }
        mesh.geometry = pieces.get(key);
    };
}
