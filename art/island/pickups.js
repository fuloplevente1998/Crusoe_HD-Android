import * as T from 'three';
import { TILE } from './landscape.js';
import { slopeAt } from './relief.js';

// Small things on the ground, made easy to find without making them giants: a
// soft light on the ground tells them from flowers and grass. It is pale gold where
// Robinson can pick something up, red around an animal that attacks him. Only
// the very smallest and the coiled snakes grow a little. Nothing small may pass
// a third of Robinson's height.
const grown = Object.entries({
    1.3: [28],
    1.2: [13, 48],
    1.15: [30, 31, 32, 33, 49, 70, 71, 74, 92],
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
            // Danger is a solid line with a dark edge. A find has only a thin, pale
            // line and a breath of light, so that the ground stays a ground.
            float w=fwidth(r)+.02;
            float ring=smoothstep(.70-w,.70+w,r)*(1.-smoothstep(.88-w,.88+w,r));
            float edge=smoothstep(.62-w,.62+w,r)*(1.-smoothstep(.96-w,.96+w,r));
            float pool=1.-smoothstep(.1,.72,r);
            float line=smoothstep(.75-w,.77+w,r)*(1.-smoothstep(.81-w,.84+w,r));
            float find=1.-look.y;
            vec3 colour=mix(vec3(1.,.74,.34),vec3(1.,.07,.03),look.y);
            float a=mix(max(ring*(.86+.14*pulse),max(edge*.42,pool*(.24+.10*pulse))),
                max(line*(.62+.14*pulse),pool*(.16+.06*pulse)),find);
            gl_FragColor=vec4(mix(mix(colour,vec3(.05,.03,.01),edge),colour,max(ring,find)),a*mix(1.,.88,night)*look.z);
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
    // The low camera looks through the plants: the ring of an animal that can
    // attack shows faintly through whatever stands in front of it.
    const behind = mesh.material.clone();
    behind.depthTest = false;
    behind.uniforms = { ...mesh.material.uniforms, share: { value: .42 } };
    behind.fragmentShader = behind.fragmentShader.replace('void main(){', 'uniform float share;\nvoid main(){')
        .replace('mix(1.,.88,night)*look.z', 'mix(1.,.88,night)*look.z*share');
    const warning = new T.InstancedMesh(new T.PlaneGeometry(1, 1).rotateX(-Math.PI / 2), behind, 8);
    const warned = new T.InstancedBufferAttribute(new Float32Array(8 * 4), 4);
    warning.geometry.setAttribute('spot', warned);
    warning.frustumCulled = false;
    warning.renderOrder = 7;
    warning.count = 0;
    world.root.add(warning);
    const place = new T.Matrix4(), centre = new T.Vector3();
    // The ring fits the thing and sits right below it, however it is turned.
    function fit(model, danger) {
        const { geometry, scale, userData } = model;
        const ring = userData.ring = { wide: danger ? (userData.id < 48 ? 1.25 : .9) : .6, x: 0, z: 0 };
        if (danger || !geometry) return ring;
        if (!geometry.boundingBox) geometry.computeBoundingBox();
        const { min, max } = geometry.boundingBox;
        ring.wide = T.MathUtils.clamp(1.7 * scale.x * Math.max(max.x - min.x, max.z - min.z) / TILE, .56, .96);
        centre.set((min.x + max.x) / 2, 0, (min.z + max.z) / 2).multiply(scale).applyQuaternion(model.quaternion);
        ring.x = centre.x;
        ring.z = centre.z;
        return ring;
    }
    return {
        mesh, warning,
        update(things, x, z, lit) {
            let count = 0, threatened = 0;
            for (const model of things) {
                const { tx, tz, id } = model.userData, danger = threats.has(id);
                if (count === most || !(danger || lit(id))) continue;
                const far = Math.hypot(tx - x, tz - z), strength = (1 - T.MathUtils.smoothstep(far, reach * .6, reach))
                    * (danger ? 1 : 1 - .5 * T.MathUtils.smoothstep(far, 3, 9));
                if (strength <= 0) continue;
                const { wide, x: dx, z: dz } = model.userData.ring ?? fit(model, danger), { x: px, y, z: pz } = model.position;
                // The ring lies on the slope, not level inside the hill.
                const [alongX, alongZ] = !world.height ? [0, 0] : danger ? slopeAt(world.height, px / TILE, pz / TILE, TILE)
                    : model.userData.slope ??= slopeAt(world.height, tx, tz, TILE);
                const size = wide * TILE;
                place.set(size, 0, 0, px + dx, size * alongX, 1, size * alongZ, Math.max(y, .03) + .035 + dx * alongX + dz * alongZ,
                    0, 0, size, pz + dz, 0, 0, 0, 1);
                mesh.setMatrixAt(count, place);
                spots.setXYZW(count++, tx * 1.7 + tz * 2.3, danger ? 1 : 0, strength, 0);
                if (danger && far < 7 && threatened < 8) {
                    warning.setMatrixAt(threatened, place);
                    warned.setXYZW(threatened++, tx * 1.7 + tz * 2.3, 1, 1 - far / 9, 0);
                }
            }
            mesh.count = count;
            mesh.instanceMatrix.needsUpdate = spots.needsUpdate = count > 0;
            warning.count = threatened;
            warning.instanceMatrix.needsUpdate = warned.needsUpdate = threatened > 0;
        },
        shine(seconds, night) {
            mesh.material.uniforms.seconds.value = seconds;
            mesh.material.uniforms.night.value = night;
        },
    };
}
