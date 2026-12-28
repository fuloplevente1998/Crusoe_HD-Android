import * as T from 'three';
import { fireClock, fireNight } from './fire.js';

// The smoke of a fire: a few soft puffs that rise, drift and grow thin. The same is drawn by
// veil.mat in the native engine, so the two are kept alike.
export const PUFFS = 4;
let puff, shape;
function material(phase) {
    puff ??= new T.ShaderMaterial({
        name: 'smoke', transparent: true, depthWrite: false, premultipliedAlpha: true,
        uniforms: { seconds: fireClock, phase: { value: 0 }, night: fireNight },
        vertexShader: `uniform float seconds, phase; varying vec2 at; varying float age;
void main() {
    age = fract(seconds*.21+phase);
    vec4 middle = modelViewMatrix*vec4(.34*age*age+.06*sin(6.*age+phase*9.), 1.35+1.9*age, .10*sin(5.*age+phase*13.), 1.);
    // The flat square stands above the ground, so that nothing seems to sink.
    at = position.xy-vec2(0., 2.);
    middle.xy += at*(.30+.62*age)*length(modelMatrix[0].xyz);
    gl_Position = projectionMatrix*middle;
}`,
        fragmentShader: `uniform float night; varying vec2 at; varying float age;
void main() {
    float r = max(0., 1.-length(at)), a = .6*smoothstep(0., .75, r)*smoothstep(0., .16, age)*(1.-smoothstep(.45, 1., age));
    gl_FragColor = vec4(mix(vec3(.22,.20,.19), vec3(.08,.09,.13), night), 1.);
    #include <colorspace_fragment>
    gl_FragColor = vec4(gl_FragColor.rgb*a, a);
}`,
    });
    const one = puff.clone();
    // The clock and the night stay shared, the phase is its own.
    one.uniforms.seconds = fireClock;
    one.uniforms.night = fireNight;
    one.uniforms.phase.value = phase;
    return one;
}

export function smoke() {
    if (!shape) {
        shape = new T.PlaneGeometry(2, 2).translate(0, 2, 0);
        shape.boundingSphere = new T.Sphere(new T.Vector3(.2, 1.9, 0), 1.6);
    }
    const group = new T.Group();
    group.name = 'Smoke';
    for (let i = 0; i < PUFFS; i++) {
        const mesh = new T.Mesh(shape, material(i / PUFFS));
        mesh.renderOrder = 7;
        mesh.raycast = () => {};
        group.add(mesh);
    }
    return group;
}
