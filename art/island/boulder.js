import * as T from 'three';
import { noise } from './landscape.js';
import { finishStone } from './surface.js';
import { quality } from './quality.js';

// Weathered boulders. The planes of a cut stone, blended with a soft minimum:
// broad flat faces remain, but every edge between them is worn round.
const planes = [[0, 1, .1, .92], [.86, .32, .4, .94], [-.7, .45, .55, .9], [.1, .3, -.95, .93], [-.9, .1, -.42, .96],
    [.62, .2, -.76, 1], [.25, .15, .96, .95], [.5, .84, -.2, .98], [-.35, .8, -.48, .95], [0, -1, 0, .9], [.75, -.6, .3, 1], [-.7, -.65, .2, 1]]
    .map(([x, y, z, h]) => [new T.Vector3(x, y, z).normalize(), h]);

// Fills the same space as the exported stone, so paths and picks still match.
export function boulder(source, detail) {
    const { position: exported, color } = source.attributes;
    const mean = new T.Vector3(), spread = new T.Vector3(), paint = new T.Color(0, 0, 0), p = new T.Vector3(), shade = new T.Color();
    for (let i = 0; i < exported.count; i++) {
        mean.addScaledVector(p.fromBufferAttribute(exported, i), 1 / exported.count);
        shade.fromBufferAttribute(color, i);
        for (const k of ['r', 'g', 'b']) paint[k] += shade[k] / exported.count;
    }
    for (let i = 0; i < exported.count; i++) {
        p.fromBufferAttribute(exported, i).sub(mean);
        spread.addScaledVector(p.multiply(p), 1 / exported.count);
    }
    // A sphere's surface has a variance of r²/3 along each axis.
    spread.set(...spread.toArray().map(v => Math.sqrt(3 * v)));

    const sphere = new T.IcosahedronGeometry(1, detail).attributes.position;
    const positions = [], index = [], seen = new Map();
    for (let i = 0; i < sphere.count; i++) {
        p.fromBufferAttribute(sphere, i).normalize();
        const key = p.toArray().map(v => v.toFixed(4)).join();
        if (!seen.has(key)) {
            seen.set(key, positions.length / 3);
            let sum = 0;
            for (const [n, h] of planes) sum += (Math.max(0, p.dot(n)) / h) ** 8;
            const wobble = 1 + .035 * Math.sin(p.x * 4.1 + 1.3) * Math.sin(p.z * 3.7 + p.y * 2.9);
            p.multiplyScalar(sum ** (-1 / 8) * wobble).multiply(spread).add(mean);
            positions.push(p.x, p.y, p.z);
        }
        index.push(seen.get(key));
    }
    // Never wider or taller than the stone it replaces.
    const outer = new T.Box3().setFromBufferAttribute(exported), inner = new T.Box3().setFromArray(positions);
    const fit = ['x', 'y', 'z'].map(k => Math.min(.94, (outer.max[k] - mean[k]) / (inner.max[k] - mean[k]),
        (outer.min[k] - mean[k]) / (inner.min[k] - mean[k])));
    const middle = mean.toArray();
    for (let i = 0; i < positions.length; i++) positions[i] = middle[i % 3] + fit[i % 3] * (positions[i] - middle[i % 3]);

    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(positions, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(Array.from({ length: positions.length / 3 }, () => paint.toArray()).flat(), 3));
    geometry.setIndex(index);
    geometry.computeVertexNormals();
    return geometry;
}

// Soft clouds of mineral tone, moss at the foot and pale lichen on the
// shoulders. No seams or cracks: on a round stone they read as stripes.
export function stoneSurface(shader, limestone) {
    shader.uniforms.limestone = { value: limestone };
    shader.vertexShader = 'varying vec3 localPos, localNormal;\n' +
        shader.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\nlocalPos=position; localNormal=normal;');
    shader.fragmentShader = 'uniform float limestone; varying vec3 localPos, localNormal;\n' + noise +
        shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
            // Three projections, so no side of the stone smears its texture.
            vec3 side=abs(localNormal);
            side*=side*side;
            side/=side.x+side.y+side.z;
            vec3 p=localPos;
            float closeUp=1.-smoothstep(.028,.115,length(fwidth(p)));
            float broad=noise(p.xz*1.7+p.y*vec2(.9,-.6)+3.);
            float patches=dot(side,vec3(noise(p.zy*4.3+broad),noise(p.xz*4.3+broad),noise(p.xy*4.3+broad)));
            float grit=mix(.5,dot(side,vec3(noise(p.zy*27.),noise(p.xz*27.),noise(p.xy*27.))),closeUp);
            diffuseColor.rgb*=.70+.34*broad+.30*patches+.17*(grit-.5);
            diffuseColor.rgb*=mix(vec3(.50,.55,.58),vec3(1.34,1.25,1.15),
                smoothstep(.05,1.,localPos.y+.34*(broad-.5)));
            float grey=dot(diffuseColor.rgb,vec3(.3,.59,.11));
            diffuseColor.rgb=mix(diffuseColor.rgb,grey*vec3(1.,1.05,1.12),limestone);
            float moss=(1.-limestone*.73)*(1.-smoothstep(.10,.44,localPos.y+.52*(patches-.5)));
            vec3 growth=mix(vec3(.031,.094,.049),vec3(.25,.33,.07),smoothstep(0.,.45,localPos.y));
            diffuseColor.rgb=mix(diffuseColor.rgb,growth*(.62+.7*grit),.72*moss);
            float lichen=smoothstep(.56,.70,patches)*smoothstep(.34,.66,localPos.y);
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.56,.52,.33),lichen*(.42-.3*limestone));
            `);
    if (quality.ultra) finishStone(shader);
}
