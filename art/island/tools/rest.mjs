// How loose things come to rest: writes rest-pose.js. usage (from art/island): node tools/rest.mjs
// A thing lies still on a face of its convex hull that is under its centre of mass. The
// lower the centre, the firmer it lies. Of the firm ones the pose nearest to the drawn one is taken.
import { writeFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';
import * as T from 'three';
import { ConvexHull } from 'three/addons/math/ConvexHull.js';
import { drawItem } from '../items.js';

// Bowls, plants, packs and what else somebody sets down with care stay as they are.
export const loose = ['hatchet', 'pole', 'sextant', 'banana', 'papaya', 'pineapple', 'stick', 'brownFish', 'blueFish',
    'yellowFish', 'puffer', 'goldfish', 'spiral', 'whelk', 'conch', 'seaShell', 'knife', 'hammer', 'saw', 'anchor',
    'bow', 'machete', 'shears', 'coir', 'waterskin'];

export function poses(geometry) {
    const { position } = geometry.attributes, points = Array.from({ length: position.count }, (_, i) => new T.Vector3().fromBufferAttribute(position, i));
    const centre = new T.Vector3(), faces = [];
    let volume = 0;
    for (const face of new ConvexHull().setFromPoints(points).faces) {
        const [a, b, c] = [face.edge, face.edge.next, face.edge.next.next].map(edge => edge.head().point);
        const part = a.dot(new T.Vector3().crossVectors(b, c)) / 6;
        volume += part;
        centre.addScaledVector(a.clone().add(b).add(c), part / 4);
        faces.push({ corners: [a, b, c], normal: face.normal, constant: face.constant });
    }
    centre.divideScalar(volume);
    const stable = [];
    for (const { corners, normal, constant } of faces) {
        const height = constant - normal.dot(centre), foot = centre.clone().addScaledVector(normal, height);
        const inside = corners.every((from, i) => new T.Vector3().crossVectors(corners[(i + 1) % 3].clone().sub(from), foot.clone().sub(from)).dot(normal) >= -1e-9);
        if (inside) stable.push({ height, down: normal.clone() });
    }
    const low = Math.min(...points.map(point => point.y));
    return { height: centre.y - low, stable: stable.sort((a, b) => a.height - b.height) };
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
    const ground = new T.Vector3(0, -1, 0), lines = loose.map(name => {
        const { stable } = poses(drawItem(name)), firm = stable.filter(pose => pose.height <= 1.15 * stable[0].height);
        const { down } = firm.reduce((a, b) => b.down.angleTo(ground) < a.down.angleTo(ground) ? b : a);
        const turn = new T.Quaternion().setFromUnitVectors(down, ground).toArray().map(value => +value.toFixed(4));
        return `    ${name}: [${turn.join(', ')}],`;
    });
    writeFileSync(new URL('../rest-pose.js', import.meta.url), `// Written by tools/rest.mjs: the turn that lays a thing down as it would come to rest.
export const restPose = {
${lines.join('\n')}
};
`);
}
