import * as T from 'three';
import { TILE } from './landscape.js';

// Small things on the ground, made easy to find. The overhead map draws them
// nearly as wide as a tile, so the models grow to a similar size here. A soft
// light on the ground tells them from flowers and grass: gold where Robinson
// can pick something up, red around an animal that attacks him.
const grown = Object.entries({
    1.9: [0, 13, 20, 22, 24, 25, 26, 28, 30, 31, 32, 33, 64, 65, 70, 71, 73, 74, 80, 86, 90, 92, 98, 104, 107, 108, 109, 110],
    1.7: [3, 39, 68, 72, 75, 103, 105, 106, 114],
    1.6: [1, 12, 23, 29, 67],
    1.5: [2, 7, 27, 40, 111, 118, 119],
    1.4: [35, 45, 48, 56, 57, 58, 59, 115, 116, 120, 128],
    1.3: [6, 8, 66, 97, 99, 101, 102, 113, 121, 124, 127, 136, 139],
    1.2: [49, 76, 77, 78, 91, 96, 100, 112, 122, 125, 126, 141],
}).flatMap(([scale, ids]) => ids.map(id => [id, +scale]));
const scales = new Map(grown);
export const findScale = id => scales.get(id) ?? 1;
// AnimalThreat in GameEngine.java.
export const threats = new Set([42, 43, 48, 49]);

// Things in the grass are drawn in front of the blades around them, but still
// behind Robinson, trees and rocks. The unit is one step of the depth buffer.
export function aboveGrass(material, steps = 600) {
    material.polygonOffset = true;
    material.polygonOffsetFactor = 0;
    material.polygonOffsetUnits = -steps;
    return material;
}

const most = 96, reach = 21;
const light = () => aboveGrass(new T.ShaderMaterial({
    uniforms: { seconds: { value: 0 }, night: { value: 0 } },
    vertexShader: `
        attribute vec4 spot; // phase, danger, strength
        varying vec2 at; varying vec4 look;
        void main(){ at=uv*2.-1.; look=spot; gl_Position=projectionMatrix*viewMatrix*instanceMatrix*vec4(position,1.); }`,
    fragmentShader: `
        varying vec2 at; varying vec4 look;
        uniform float seconds, night;
        void main(){
            float r=length(at), pulse=.5+.5*sin(seconds*2.2+look.x);
            float ring=smoothstep(.60,.80,r)*(1.-smoothstep(.82,.98,r));
            float pool=1.-smoothstep(.1,.9,r);
            vec3 colour=mix(vec3(1.,.62,.12),vec3(1.,.07,.03),look.y);
            float a=(ring*(.54+.24*pulse)+pool*(.26+.10*pulse))*mix(1.,.82,night);
            gl_FragColor=vec4(mix(colour,vec3(1.,.9,.6),.4*pool*(1.-look.y)),a*look.z);
            #include <tonemapping_fragment>
            #include <colorspace_fragment>
        }`,
    transparent: true, depthWrite: false,
}), 420);

// `things` are the visible models of live.js.
export function groundLights(world) {
    const spots = new T.InstancedBufferAttribute(new Float32Array(most * 4), 4);
    const mesh = new T.InstancedMesh(new T.PlaneGeometry(1, 1).rotateX(-Math.PI / 2), light(), most);
    mesh.geometry.setAttribute('spot', spots);
    mesh.frustumCulled = false;
    // After the ground, the sea and the sky (draw-order.js).
    mesh.renderOrder = 6;
    mesh.count = 0;
    world.root.add(mesh);
    const place = new T.Matrix4();
    return {
        mesh,
        update(things, x, z, lit) {
            let count = 0;
            for (const model of things) {
                const { tx, tz, id } = model.userData, danger = threats.has(id);
                if (count === most || !(danger || lit(id))) continue;
                const far = Math.hypot(tx - x, tz - z), strength = 1 - T.MathUtils.smoothstep(far, reach * .6, reach);
                if (strength <= 0) continue;
                const wide = (danger ? (id < 48 ? 1.25 : .98) : .92) * TILE;
                const { x: px, y, z: pz } = model.position;
                place.makeScale(wide, 1, wide).setPosition(px, Math.max(y, .03) + .035, pz);
                mesh.setMatrixAt(count, place);
                spots.setXYZW(count++, tx * 1.7 + tz * 2.3, danger ? 1 : 0, strength, 0);
            }
            mesh.count = count;
            mesh.instanceMatrix.needsUpdate = spots.needsUpdate = count > 0;
        },
        shine(seconds, night) {
            mesh.material.uniforms.seconds.value = seconds;
            mesh.material.uniforms.night.value = night;
        },
    };
}
