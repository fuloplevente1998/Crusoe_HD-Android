import * as T from 'three';

// Model coordinates from castaway.py, Y up. Fit the details to the head in its
// bind pose so the animation and the imported bone axes stay intact.
export function finishCastaway(hero) {
    const head = hero.getObjectByName('Head');
    const details = new T.Group();
    hero.add(details);
    details.position.copy(hero.worldToLocal(head.getWorldPosition(new T.Vector3())));
    head.attach(details);

    // One mesh for the loose, tapered locks below the headscarf.
    const positions = [], colors = [], indices = [];
    const shade = new T.Color();
    for (let i = 0; i < 13; i++) {
        const angle = .16 + i * .235;
        const length = .29 + .06 * Math.sin(i * 4.1) + .08 * Math.sin(angle);
        const width = .085 + .011 * Math.cos(i * 3);
        for (let j = 0; j < 5; j++) {
            const t = j / 4;
            const a = angle + .18 * Math.sin(t * Math.PI) + .14 * t;
            const root = .215 + .088 * Math.sin(t * 2.8);
            for (let k = 0; k < 6; k++) {
                const b = k * Math.PI / 3;
                const r = width * (1 - .97 * t * t);
                const x = Math.cos(a) * root + Math.cos(b) * r;
                const z = -Math.sin(a) * (root + .13 * t * t) + Math.sin(b) * r;
                positions.push(x, .41 - t * length, z);
                shade.setHex(i % 3 === 0 ? 0x562e20 : 0x392020);
                shade.multiplyScalar(.67 + .43 * (1 - t) + .38 * Math.cos(b + a));
                colors.push(shade.r, shade.g, shade.b);
                if (j === 0) continue;
                const start = (i * 5 + j - 1) * 6;
                const u = start + k, v = start + (k + 1) % 6;
                indices.push(u, v, u + 6, v, v + 6, u + 6);
            }
        }
    }
    const hair = new T.BufferGeometry();
    hair.setAttribute('position', new T.Float32BufferAttribute(positions, 3));
    hair.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
    hair.setIndex(indices);
    hair.computeVertexNormals();
    const locks = new T.Mesh(hair, new T.MeshLambertMaterial({ vertexColors: true }));
    locks.castShadow = locks.receiveShadow = true;
    details.add(locks);

    // Rolled brim, ribbon and crown share a draw call.
    const profile = [
        [.25,.58,0x85542b], [.38,.56,0xbe813c], [.45,.53,0x89502b],
        [.456,.55,0xe6b663], [.40,.58,0xf5c371], [.32,.61,0xcd8c44],
        [.325,.62,0x71342a], [.317,.675,0xaa4125], [.312,.68,0xe8a951],
        [.29,.762,0xf6c572], [.26,.79,0xe2a451], [.19,.80,0xf1c375], [0,.786,0xb97b39],
    ];
    const straw = new T.LatheGeometry(profile.map(([r, y]) => new T.Vector2(r, y)), 24);
    const weave = [];
    for (let i = 0; i < straw.attributes.position.count; i++) {
        const [,,color] = profile[i % profile.length];
        shade.setHex(color).multiplyScalar(Math.floor(i / profile.length) % 2 ? .84 : 1);
        weave.push(shade.r, shade.g, shade.b);
    }
    straw.setAttribute('color', new T.Float32BufferAttribute(weave, 3));
    const hat = new T.Mesh(straw, new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide }));
    hat.castShadow = hat.receiveShadow = true;
    details.add(hat);
    return hat;
}
