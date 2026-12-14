import { Vector3 } from 'three';

// The GLB splits vertices at painted faces. Blend just their lighting normals
// once at load time, keeping pigment, rig weights and draw indices intact.
function softenNormals(geometry, amount) {
    const { position, normal } = geometry.attributes;
    // Short chains in a temporary spatial hash avoid per-vertex string keys.
    // Compare exact coordinates below, including in the event of a collision.
    const heads = new Int32Array(2 * position.count).fill(-1);
    const next = new Int32Array(position.count);
    for (let i = 0; i < position.count; i++) {
        const key = Math.imul(position.getX(i) * 65536, 73856093)
            ^ Math.imul(position.getY(i) * 65536, 19349663)
            ^ Math.imul(position.getZ(i) * 65536, 83492791);
        const bucket = (key >>> 0) % heads.length;
        next[i] = heads[bucket];
        heads[bucket] = i;
    }
    const original = normal.clone();
    const face = new Vector3(), neighbour = new Vector3(), sum = new Vector3();
    for (const first of heads) {
        if (first < 0 || next[first] < 0) continue;
        for (let i = first; i >= 0; i = next[i]) {
            face.fromBufferAttribute(original, i);
            sum.copy(face);
            for (let j = first; j >= 0; j = next[j]) {
                if (i === j || position.getX(i) !== position.getX(j)
                    || position.getY(i) !== position.getY(j) || position.getZ(i) !== position.getZ(j)) continue;
                neighbour.fromBufferAttribute(original, j);
                // Keep folds and opposing leaf surfaces separate.
                const dot = face.dot(neighbour);
                if (dot > .4) sum.addScaledVector(neighbour, Math.min(1, (dot - .4) * 4));
            }
            face.lerp(sum.normalize(), amount).normalize();
            normal.setXYZ(i, face.x, face.y, face.z);
        }
    }
    normal.needsUpdate = true;
}

export function softenIsland(kit) {
    kit.getObjectByName('Robinson').traverse(part => {
        if (part.isMesh) softenNormals(part.geometry, .84);
    });
    for (const name of ['canopy', 'southPalm']) {
        softenNormals(kit.getObjectByName(name).geometry, .72);
    }
}
