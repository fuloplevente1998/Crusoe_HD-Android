import * as T from 'three';
import { fireClock, fireNight } from './fire.js';

// The smoke of a fire: one column of soft, lumpy puffs that rise from the tips of the flames, drift
// off and grow thin. All of them are one mesh. The same is drawn by veil.mat (15) in the native
// engine, so the two are kept alike.
export const PUFFS = 7;
const material = new T.ShaderMaterial({
    name: 'smoke', transparent: true, depthWrite: false, premultipliedAlpha: true,
    uniforms: { seconds: fireClock, night: fireNight },
    vertexShader: `uniform float seconds; varying vec2 at; varying vec2 life;
void main() {
    // Which puff it is stands in the uv, beside the corner of its square: all of it between -8 and 8.
    float one = floor((uv.y+7.25)*.5), age = fract(seconds*.17+one/${PUFFS}.);
    at = vec2(uv.x, 2.*(uv.y-2.*one)+13.);
    life = vec2(age, one*7.3+floor(seconds*.17+one/${PUFFS}.)*3.1);
    vec4 middle = modelViewMatrix*vec4(.80*age*sqrt(age)+.07*sin(5.*age+one*2.4), 1.10+2.75*age, .10*sin(4.*age+one*4.1), 1.);
    middle.xy += at*(.26+.72*age)*length(modelMatrix[0].xyz);
    gl_Position = projectionMatrix*middle;
}`,
    fragmentShader: `uniform float night; varying vec2 at; varying vec2 life;
float hash(vec2 p) { vec3 q = fract(vec3(p.xyx)*.1031); q += dot(q, q.yzx+33.33); return fract((q.x+q.y)*q.z); }
float noise(vec2 p) {
    vec2 i = floor(p), f = p-i;
    f *= f*(3.-2.*f);
    return mix(mix(hash(i), hash(i+vec2(1., 0.)), f.x), mix(hash(i+vec2(0., 1.)), hash(i+1.), f.x), f.y);
}
void main() {
    float age = life.x, r = 1.-length(at);
    if (r <= 0.) discard;
    float lump = noise(at*1.7+vec2(life.y, -1.6*age)), fine = noise(at*3.6+vec2(-life.y, 2.*age));
    float thick = smoothstep(.0, .66, r+.75*(lump-.5)+.35*(fine-.5))*smoothstep(0., .3, r);
    float a = .80*thick*smoothstep(0., .12, age)*(1.-smoothstep(.25, 1., age));
    // Pale where the sky lights it, darker below, and the fire glows on it while it is low.
    float pale = clamp(.50+.34*at.y+.18*at.x+.7*(lump-.5), 0., 1.);
    vec3 c = mix(mix(vec3(.20,.19,.19), vec3(.66,.64,.62), pale), mix(vec3(.035,.040,.065), vec3(.15,.165,.23), pale), night);
    c += vec3(.62,.21,.045)*(.25+.75*night)*exp(-6.*age)*(.75-.5*at.y);
    gl_FragColor = vec4(c, 1.);
    #include <colorspace_fragment>
    gl_FragColor = vec4(gl_FragColor.rgb*a, a);
}`,
});

let shape;
function column() {
    const corners = [], uv = [], index = [];
    for (let i = 0; i < PUFFS; i++) {
        // The points only say where the column stands (the shader places them), within the tile of its fire.
        for (const [x, y] of [[-1, -1], [1, -1], [1, 1], [-1, 1]]) {
            corners.push(x, y < 0 ? .8 : 4.9, x * y);
            uv.push(x, 2 * i - 6.5 + y / 2);
        }
        index.push(4 * i, 4 * i + 1, 4 * i + 2, 4 * i, 4 * i + 2, 4 * i + 3);
    }
    const geometry = new T.BufferGeometry().setIndex(index);
    geometry.setAttribute('position', new T.Float32BufferAttribute(corners, 3));
    geometry.setAttribute('uv', new T.Float32BufferAttribute(uv, 2));
    geometry.boundingSphere = new T.Sphere(new T.Vector3(.4, 2.85, 0), 2.6);
    return geometry;
}

export function smoke() {
    const mesh = new T.Mesh(shape ??= column(), material);
    mesh.name = 'Smoke';
    mesh.renderOrder = 7;
    mesh.raycast = () => {};
    return mesh;
}
