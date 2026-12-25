import * as T from 'three';
import { craftLight, craftPaint, craftVertex } from './craft.js';
import { HALF_X, HALF_Z, openings, outward, placeOf } from './hut-plan.js';
import { noise } from './landscape.js';

// The light inside the hut. The sun and the moon come in through the openings by way of the
// shadow map. Here the sky is only let in where an opening can be seen, and the lantern and
// what Robinson holds up shine on the walls: worked out in the shader, without a light that
// every material of the island would have to know.
export const glow = { lampAt: { value: new T.Vector3() }, lamp: { value: 0 }, handAt: { value: new T.Vector3() }, hand: { value: 0 } };

const uniforms = {
    ...glow,
    openAt: { value: openings.map(o => new T.Vector4(...placeOf(o), 2 * o.half * (o.high - o.low))) },
    openOut: { value: openings.map(o => new T.Vector2(...outward(o.wall))) },
};
let material;
export function insideMaterial() {
    if (material) return material;
    material = new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide, fog: false });
    material.onBeforeCompile = shader => {
        Object.assign(shader.uniforms, uniforms);
        shader.vertexShader = craftVertex.head + `uniform vec4 openAt[${openings.length}]; uniform vec2 openOut[${openings.length}]; uniform vec3 lampAt, handAt;
            varying float open; varying vec3 toLamp, toHand;\n` + shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            ${craftVertex.body}
            open=0.;
            for (int i=0; i<${openings.length}; i++) {
                vec3 v=openAt[i].xyz-position;
                float d2=dot(v,v);
                v*=inversesqrt(d2+.01);
                open+=openAt[i].w*(.34+.66*max(0.,dot(objectNormal,v)))*abs(dot(v.xz,openOut[i]))/(d2+1.1);
            }
            // Shade gathers under the ridge and where the walls meet the floor.
            vec2 wall=vec2(${HALF_X.toFixed(2)},${HALF_Z.toFixed(2)})-abs(position.xz);
            float corner=smoothstep(-.1,.9,max(min(wall.x,wall.y),position.y))*smoothstep(-.1,.8,max(wall.x,wall.y));
            open=(1.0+1.9*open/(1.+.40*open))*(.60+.40*corner)*(1.-.34*smoothstep(2.7,4.5,position.y));`)
            .replace('#include <project_vertex>', `#include <project_vertex>
            toLamp=(modelViewMatrix*vec4(lampAt,1.)).xyz-mvPosition.xyz; toHand=(modelViewMatrix*vec4(handAt,1.)).xyz-mvPosition.xyz;`);
        shader.fragmentShader = 'uniform float lamp, hand; varying float open; varying vec3 toLamp, toHand, part; flat varying float kind;\n' + noise
            + shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>\n${craftPaint}`);
        craftLight(shader);
        shader.fragmentShader = shader.fragmentShader.replace('#include <lights_fragment_end>', `#include <lights_fragment_end>
            // Light that has been about the room among all the wood.
            reflectedLight.indirectDiffuse*=open*mix(vec3(1.56,1.22,.96),vec3(1.40,1.20,1.04),saturate(open-.7));
            float a=dot(toLamp,toLamp), b=dot(toHand,toHand);
            float shine1=lamp*(.30+.70*saturate(dot(normal,toLamp*inversesqrt(a))))/(1.+.16*a);
            float shine2=hand*(.30+.70*saturate(dot(normal,toHand*inversesqrt(b))))/(1.+.55*b);
            totalEmissiveRadiance+=diffuseColor.rgb*vec3(1.,.56,.22)*(shine1+shine2);`);
    };
    return material;
}

// What he carries about: see-through, green where it can be put down and red where it cannot.
const tint = { value: new T.Color() };
let ghost;
export function ghostMaterial() {
    ghost ??= Object.assign(new T.MeshLambertMaterial({ vertexColors: true, transparent: true, opacity: .62, fog: false }), {
        onBeforeCompile: shader => {
            shader.uniforms.tint = tint;
            shader.fragmentShader = 'uniform vec3 tint;\n' + shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
                diffuseColor.rgb=mix(diffuseColor.rgb,tint*(.35+1.1*dot(diffuseColor.rgb,vec3(.3,.6,.1))),.72);`)
                .replace('#include <opaque_fragment>', `float edge=1.-abs(dot(normal,normalize(vViewPosition)));
                outgoingLight+=tint*(.16+.75*edge*edge);\n#include <opaque_fragment>`);
        },
    });
    return ghost;
}
export const fitting = fits => tint.value.setHex(fits ? 0x2fd05a : 0xf0402a);

// Soft dark spots under what stands on the floor.
let dark;
export function shadeMaterial() {
    return dark ??= new T.ShaderMaterial({
        vertexShader: 'attribute vec4 spot; varying vec2 at; varying vec2 size; void main(){ at=spot.xy; size=spot.zw; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }',
        fragmentShader: `varying vec2 at, size;
            void main(){ vec2 q=max(abs(at)-size,0.); float a=exp(-dot(q,q)*26.); gl_FragColor=vec4(.055,.028,.012,.62*max(0.,a-.06)); }`,
        transparent: true, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -1, polygonOffsetUnits: -8,
    });
}
