import { Vector3 } from 'three';

// The GLB splits vertices at painted faces, so every face carries its own
// flat normal and flat pigment: that is what makes the kit look angular.
// Blend coincident vertices' normals AND pigment once at load time, on
// every model, keeping positions, rig weights and draw indices intact.
// Per-frame cost is zero; draw calls and geometry are unchanged.
const HARD = new Set(['bridge', 'wreck', 'ship', 'raft', 'brokenRaft', 'sailRaft',
    'cabin', 'tent', 'southTent', 'chest', 'southChest', 'barrel', 'powder',
    'anchor', 'hammer', 'saw', 'knife', 'machete', 'plane', 'shears', 'needle',
    'sextant', 'compass', 'wheel', 'weavingFrame', 'bed', 'doubleBed', 'spit',
    'dryingRack', 'improvedChest', 'rainCollector', 'signalPart', 'lens']);
const ORGANIC = new Set(['canopy', 'southPalm', 'palm', 'bamboo', 'fern', 'fronds',
    'flower', 'tuft', 'groundcover', 'strandGrass', 'rock', 'log', 'giantLog',
    'branch', 'root', 'vine', 'moss', 'parrot', 'toucan', 'ibis', 'gull', 'pelican',
    'goat', 'jaguar', 'peccary', 'porcupine', 'iguana', 'gator', 'turtle', 'boa',
    'snake', 'crab', 'shark']);

// Laplacian rounding of unique positions: split vertices at one point move
// together, so silhouettes round off without tearing painted faces apart.
function roundPositions(geometry, lambda, iterations) {
    const { position } = geometry.attributes;
    const index = geometry.index?.array;
    if (!index || lambda <= 0) return;
    const ids = new Int32Array(position.count);
    const points = [];
    const seen = new Map();
    for (let i = 0; i < position.count; i++) {
        const key = position.getX(i) + ',' + position.getY(i) + ',' + position.getZ(i);
        let id = seen.get(key);
        if (id === undefined) {
            id = points.length / 3;
            seen.set(key, id);
            points.push(position.getX(i), position.getY(i), position.getZ(i));
        }
        ids[i] = id;
    }
    const neighbours = Array.from({ length: points.length / 3 }, () => new Set());
    for (let t = 0; t < index.length; t += 3) {
        const a = ids[index[t]], b = ids[index[t + 1]], c = ids[index[t + 2]];
        neighbours[a].add(b).add(c);
        neighbours[b].add(a).add(c);
        neighbours[c].add(a).add(b);
    }
    let current = Float32Array.from(points);
    for (let pass = 0; pass < iterations; pass++) {
        const moved = Float32Array.from(current);
        for (let id = 0; id < neighbours.length; id++) {
            const set = neighbours[id];
            if (!set.size || current[id * 3 + 1] < .02) continue;
            let x = 0, y = 0, z = 0;
            for (const other of set) {
                x += current[other * 3];
                y += current[other * 3 + 1];
                z += current[other * 3 + 2];
            }
            moved[id * 3] += (x / set.size - current[id * 3]) * lambda;
            moved[id * 3 + 1] += (y / set.size - current[id * 3 + 1]) * lambda;
            moved[id * 3 + 2] += (z / set.size - current[id * 3 + 2]) * lambda;
        }
        current = moved;
    }
    for (let i = 0; i < position.count; i++) {
        const id = ids[i];
        position.setXYZ(i, current[id * 3], current[id * 3 + 1], current[id * 3 + 2]);
    }
    position.needsUpdate = true;
    geometry.computeBoundingSphere();
}

function softenGeometry(geometry, normalAmount, pigmentAmount, round = 0) {
    roundPositions(geometry, round, 2);
    const { position, normal, color } = geometry.attributes;
    if (!position || !normal || geometry.userData.softened) return;
    geometry.userData.softened = true;
    // Short chains in a temporary spatial hash avoid per-vertex string keys.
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
    const pigment = color?.clone();
    const face = new Vector3(), neighbour = new Vector3(), sum = new Vector3();
    for (const first of heads) {
        if (first < 0 || next[first] < 0) continue;
        for (let i = first; i >= 0; i = next[i]) {
            face.fromBufferAttribute(original, i);
            sum.copy(face);
            let r = pigment?.getX(i) ?? 0, g = pigment?.getY(i) ?? 0, b = pigment?.getZ(i) ?? 0;
            let weight = 1;
            for (let j = first; j >= 0; j = next[j]) {
                if (i === j || position.getX(i) !== position.getX(j)
                    || position.getY(i) !== position.getY(j) || position.getZ(i) !== position.getZ(j)) continue;
                neighbour.fromBufferAttribute(original, j);
                // Blend across shallow folds too, keep opposing surfaces apart.
                const dot = face.dot(neighbour);
                if (dot <= .05) continue;
                const w = Math.min(1, (dot - .05) * 2.2);
                sum.addScaledVector(neighbour, w);
                if (pigment) {
                    // Only neighbouring paint blends; strong pigment edges
                    // (eyes, stripes, patches) stay readable.
                    const dr = pigment.getX(j) - pigment.getX(i);
                    const dg = pigment.getY(j) - pigment.getY(i);
                    const db = pigment.getZ(j) - pigment.getZ(i);
                    const cw = w * Math.max(0, 1 - (dr * dr + dg * dg + db * db) * 5);
                    r += pigment.getX(j) * cw;
                    g += pigment.getY(j) * cw;
                    b += pigment.getZ(j) * cw;
                    weight += cw;
                }
            }
            face.lerp(sum.normalize(), normalAmount).normalize();
            normal.setXYZ(i, face.x, face.y, face.z);
            if (pigment && weight > 1) {
                const k = pigmentAmount;
                color.setXYZ(i,
                    pigment.getX(i) + (r / weight - pigment.getX(i)) * k,
                    pigment.getY(i) + (g / weight - pigment.getY(i)) * k,
                    pigment.getZ(i) + (b / weight - pigment.getZ(i)) * k);
            }
        }
    }
    normal.needsUpdate = true;
    if (color) color.needsUpdate = true;
}

export function softenIsland(kit) {
    kit.traverse(part => {
        if (!part.isMesh) return;
        const hero = part.name === 'Face' || part.name === 'Bandana'
            || part.name === 'Beach' || part.name === 'Boots' || part.name === 'Linen'
            || part.name === 'Rucksack' || part.name.startsWith('Trousers');
        if (hero) softenGeometry(part.geometry, .92, .55, .18);
        else if (ORGANIC.has(part.name)) softenGeometry(part.geometry, .88, .5, .10);
        else if (HARD.has(part.name)) softenGeometry(part.geometry, .5, .28, .05);
        else softenGeometry(part.geometry, .76, .42, .12);
    });
}
