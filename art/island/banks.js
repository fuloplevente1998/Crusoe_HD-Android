import * as T from 'three';
import { fireClock, fireNight } from './fire.js';

// Low banks of mist that drift over Fog Island: a few wide, soft squares turned to the camera. They thin out toward
// the ground, so that no edge shows where they meet it, and in front of Robinson. The same is drawn by veil.mat (16)
// in the native engine, so the two are kept alike.
const material = new T.ShaderMaterial({
    name: 'bank', transparent: true, depthWrite: false, premultipliedAlpha: true,
    uniforms: { seconds: fireClock, night: fireNight },
    vertexShader: `varying vec2 at; varying vec2 own;
void main() {
    vec4 middle = modelViewMatrix*vec4(0.,0.,0.,1.);
    float size = length(modelMatrix[0].xyz);
    at = uv;
    own = vec2(modelMatrix[1].y*7.3, smoothstep(13.,19.,-middle.z)*(1.-.6*smoothstep(20.,36.,-middle.z)));
    middle.xy += uv*vec2(size,.30*size);
    gl_Position = projectionMatrix*middle;
}`,
    fragmentShader: `uniform float seconds, night; varying vec2 at; varying vec2 own;
float hash(vec2 p) { vec3 q = fract(vec3(p.xyx)*.1031); q += dot(q, q.yzx+33.33); return fract((q.x+q.y)*q.z); }
float noise(vec2 p) {
    vec2 i = floor(p), f = p-i;
    f *= f*(3.-2.*f);
    return mix(mix(hash(i), hash(i+vec2(1., 0.)), f.x), mix(hash(i+vec2(0., 1.)), hash(i+1.), f.x), f.y);
}
void main() {
    float r = 1.-dot(at,at);
    if (r <= 0. || own.y <= 0.) discard;
    float lump = noise(at*vec2(2.6,1.5)+vec2(own.x+seconds*.05,own.x-seconds*.03));
    float a = .64*own.y*smoothstep(0.,1.,r)*smoothstep(.18,.95,lump+.25*r)*smoothstep(-.72,.05,at.y);
    vec3 c = mix(vec3(.62,.70,.69),vec3(.050,.070,.105),night)*(.9+.2*lump);
    gl_FragColor = vec4(c, 1.);
    #include <colorspace_fragment>
    gl_FragColor = vec4(gl_FragColor.rgb*a, a);
}`,
});

let square;
export function banks(count) {
    if (!square) {
        square = new T.BufferGeometry().setIndex([0, 1, 2, 0, 2, 3]);
        square.setAttribute('position', new T.Float32BufferAttribute([-1, -.3, 0, 1, -.3, 0, 1, .3, 0, -1, .3, 0], 3));
        square.setAttribute('uv', new T.Float32BufferAttribute([-1, -1, 1, -1, 1, 1, -1, 1], 2));
        square.boundingSphere = new T.Sphere(new T.Vector3(), 1.1);
    }
    const root = new T.Group(), wide = 30;
    const all = Array.from({ length: count }, (_, i) => {
        const mesh = new T.Mesh(square, material);
        mesh.renderOrder = 7;
        mesh.raycast = () => {};
        mesh.scale.set(7 + 2.2 * Math.sin(i * 2.7), 1 + .13 * i, 1);
        root.add(mesh);
        return mesh;
    });
    return {
        root,
        // They wander with the wind and come back on the other side, a screen away, where they are too thin to be seen.
        update(x, z) {
            const t = fireClock.value;
            all.forEach((mesh, i) => {
                const wrap = (v, about) => about + ((v - about) % wide + 1.5 * wide) % wide - wide / 2;
                const px = wrap(i * 13.7 + t * .34, x), pz = wrap(i * 21.3 + t * (.10 + .04 * i), z);
                const edge = Math.min(1, (wide / 2 - Math.max(Math.abs(px - x), Math.abs(pz - z))) / 5);
                mesh.position.set(px, this.floor(px, pz) + 1.25, pz);
                mesh.scale.x = Math.max(.01, edge) * (7 + 2.2 * Math.sin(i * 2.7));
            });
        },
        floor: () => 0,
    };
}
