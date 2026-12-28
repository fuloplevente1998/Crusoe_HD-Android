import * as T from 'three';
import { noise } from './landscape.js';
import { finishStone } from './surface.js';
import { quality } from './quality.js';

// Weathered boulders. The planes of a cut stone, blended with a soft minimum:
// broad flat faces remain, and only the edges between them are worn.
const planes = [[0, 1, .1, .92], [.86, .32, .4, .94], [-.7, .45, .55, .9], [.1, .3, -.95, .93], [-.9, .1, -.42, .96],
    [.62, .2, -.76, 1], [.25, .15, .96, .95], [.5, .84, -.2, .98], [-.35, .8, -.48, .95], [0, -1, 0, .9], [.75, -.6, .3, 1], [-.7, -.65, .2, 1],
    // Corners that broke off.
    [.8, .62, .1, .9], [-.2, .72, .7, .89], [-.86, .5, -.1, .9], [.45, .55, -.72, .92], [.72, .1, .72, .92], [-.55, .2, -.85, .93]]
    .map(([x, y, z, h]) => [new T.Vector3(x, y, z).normalize(), h]);

const WORN = 14;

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
            for (const [n, h] of planes) sum += (Math.max(0, p.dot(n)) / h) ** WORN;
            const wobble = 1 + .05 * Math.sin(p.x * 4.1 + 1.3) * Math.sin(p.z * 3.7 + p.y * 2.9)
                + .022 * Math.sin(p.x * 9.7 - p.y * 7.1) * Math.sin(p.z * 10.3 + p.y * 6.1);
            p.multiplyScalar(sum ** (-1 / WORN) * wobble).multiply(spread).add(mean);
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

// Broken stone in the light: the painted relief (stone-paint.js) tilts the
// normal, darkens the hollows and gives the moss and lichen a ragged edge.
export function stoneSurface(shader, limestone, relief) {
    shader.uniforms.limestone = { value: limestone };
    shader.uniforms.relief = { value: relief };
    shader.vertexShader = 'varying vec3 localPos, localNormal, stoneSize; varying vec2 turned, spot;\n' +
        shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            localPos=position;
            localNormal=normal;
            // Chips keep their size: a cliff has more of them than a pebble.
            mat4 stand=modelMatrix;
            #ifdef USE_INSTANCING
                stand=stand*instanceMatrix;
            #endif
            stoneSize=vec3(length(stand[0].xyz),length(stand[1].xyz),length(stand[2].xyz));
            turned=normalize(stand[0].xz);
            spot=stand[3].xz;`);
    shader.fragmentShader = `uniform float limestone; uniform sampler2D relief;
        varying vec3 localPos, localNormal, stoneSize; varying vec2 turned, spot;\n` + noise +
        shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
            // Three projections, so no side of the stone smears its texture.
            vec3 side=abs(localNormal);
            side*=side*side;
            side/=side.x+side.y+side.z;
            vec3 q=localPos*stoneSize*.36+fract(spot.x*.37+spot.y*.61);
            vec3 onX=texture2D(relief,q.zy).rgb, onY=texture2D(relief,q.xz).rgb, onZ=texture2D(relief,q.xy).rgb;
            float chip=dot(side,vec3(onX.b,onY.b,onZ.b));
            onX=onX*2.-1.; onY=onY*2.-1.; onZ=onZ*2.-1.;
            vec3 slope=side.x*vec3(0.,onX.g,onX.r)+side.y*vec3(onY.r,0.,onY.g)+side.z*vec3(onZ.r,onZ.g,0.);
            slope=vec3(turned.x*slope.x-turned.y*slope.z,slope.y,turned.y*slope.x+turned.x*slope.z);
            float broad=noise(q.xz*3.1+q.y*vec2(1.7,-1.1)+3.);
            float patches=.5*broad+.5*noise(q.xz*7.3-q.y*vec2(3.1,4.7));
            // No two neighbours share a tone: cool basalt to warm sandstone.
            float kind=fract(sin(dot(spot,vec2(12.99,78.23)))*437.58);
            diffuseColor.rgb*=mix(vec3(.80,.87,.96),vec3(1.10,1.,.86),kind);
            diffuseColor.rgb*=(.66+.42*broad)*(.55+1.02*chip);
            diffuseColor.rgb*=mix(vec3(.50,.55,.58),vec3(1.34,1.25,1.15),
                smoothstep(.05,1.,localPos.y+.34*(broad-.5)));
            float grey=dot(diffuseColor.rgb,vec3(.3,.59,.11));
            diffuseColor.rgb=mix(diffuseColor.rgb,grey*vec3(1.,1.05,1.12),limestone);
            // Moss climbs from the foot and settles in the hollows on top.
            float ragged=patches+.9*(.5-chip);
            float foot=1.-smoothstep(.0,.42,localPos.y+.5*(.5-ragged));
            float top=smoothstep(.62,.93,localNormal.y)*smoothstep(.55,.72,ragged+.22*kind);
            float moss=(1.-limestone*.73)*max(foot,.85*top);
            vec3 growth=mix(vec3(.031,.094,.049),vec3(.20,.29,.05),smoothstep(0.,.6,localPos.y+.3*(chip-.5)));
            diffuseColor.rgb=mix(diffuseColor.rgb,growth*(.55+.9*chip),.86*moss);
            float lichen=smoothstep(.62,.68,patches+.35*(chip-.5))*smoothstep(.3,.6,localPos.y)*(1.-moss);
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.56,.52,.33)*(.6+.8*chip),lichen*(.42-.3*limestone));
            `).replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>
            normal=normalize(normal-(viewMatrix*vec4(slope,0.)).xyz*(.95-.35*moss));`);
    if (quality.ultra) finishStone(shader);
}
