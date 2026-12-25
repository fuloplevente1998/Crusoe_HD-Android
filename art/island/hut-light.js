import * as T from 'three';
import { craftLight, craftPaint, craftVertex } from './craft.js';
import { hut, outward } from './hut-plan.js';
import { noise } from './landscape.js';

// The light inside the hut and the tent. The sun and the moon come in through the openings by way of the
// shadow map. Here the sky is only let in where an opening can be seen, and the lantern and
// what Robinson holds up shine on the walls: worked out in the shader, without a light that
// every material of the island would have to know.
export const glow = { lampAt: { value: new T.Vector3() }, lamp: { value: 0 }, handAt: { value: new T.Vector3() }, hand: { value: 0 }, sky: { value: new T.Color(1, 1, 1) } };

// The sun or the moon on the other side of the cloth, without any shadow.
const through = `if (made==4) {
                float lit=max(0.,-dot(normal,directionalLights[0].direction));
                reflectedLight.directDiffuse+=directionalLights[0].color*(.05+.26*lit)*sky*vec3(1.,.93,.78)*BRDF_Lambert(diffuseColor.rgb);
            }`;
// `canvas` is what the tent is made of: it lets some of the light through.
const materials = new Map();
// (`cloth` one-sided, `frame` with all that belongs to it).
export function insideMaterial(plan = hut, canvas = '') {
    const key = plan.name + canvas, { openings, wallX, wallZ, tent } = plan;
    if (materials.has(key)) return materials.get(key);
    const uniforms = {
        ...glow,
        openAt: { value: openings.map(o => new T.Vector4(...plan.placeOf(o), 2 * o.half * (o.high - o.low))) },
        openOut: { value: openings.map(o => new T.Vector2(...outward(o.wall))) },
    };
    const material = new T.MeshLambertMaterial({ vertexColors: true, side: canvas === 'cloth' ? T.FrontSide : T.DoubleSide, shadowSide: T.DoubleSide, fog: false });
    materials.set(key, material);
    material.customProgramCacheKey = () => 'inside ' + key;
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
            vec2 wall=vec2(${wallX.toFixed(2)},${wallZ.toFixed(2)})-abs(position.xz);
            float corner=smoothstep(-.1,.9,max(min(wall.x,wall.y),position.y))*smoothstep(-.1,.8,max(wall.x,wall.y));
            ${tent ? 'open=(1.55+1.25*open/(1.+.40*open))*(.66+.34*corner);' : 'open=(1.0+1.9*open/(1.+.40*open))*(.60+.40*corner)*(1.-.34*smoothstep(2.7,4.5,position.y));'}`)
            .replace('#include <project_vertex>', `#include <project_vertex>
            toLamp=(modelViewMatrix*vec4(lampAt,1.)).xyz-mvPosition.xyz; toHand=(modelViewMatrix*vec4(handAt,1.)).xyz-mvPosition.xyz;`);
        shader.fragmentShader = 'uniform float lamp, hand; uniform vec3 sky; varying float open; varying vec3 toLamp, toHand, part; flat varying float kind;\n' + noise
            + shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>\n${canvas ? craftPaint.replace('+.10*weave', '+.05*weave') : craftPaint}`);
        craftLight(shader);
        shader.fragmentShader = shader.fragmentShader.replace('#include <lights_fragment_end>', `#include <lights_fragment_end>
            // Light that has been about the room, among all the wood or below the canvas.
            reflectedLight.indirectDiffuse*=open*${tent ? 'sky*vec3(1.62,1.22,.98)' : 'mix(vec3(1.56,1.22,.96),vec3(1.40,1.20,1.04),saturate(open-.7))'};
            ${canvas ? through : ''}
            float a=dot(toLamp,toLamp), b=dot(toHand,toHand);
            float shine1=lamp*(.30+.70*saturate(dot(normal,toLamp*inversesqrt(a))))/(1.+.16*a);
            float shine2=hand*(.30+.70*saturate(dot(normal,toHand*inversesqrt(b))))/(1.+.55*b);
            totalEmissiveRadiance+=diffuseColor.rgb*vec3(1.,.56,.22)*(shine1+shine2);
            // The glass around the flame.
            if (made==11) totalEmissiveRadiance+=vec3(1.15,.62,.20)*min(1.,lamp)*(1.-smoothstep(.03,.05,a));`);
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
