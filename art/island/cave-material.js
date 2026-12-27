import * as T from 'three';
import { cavePaint } from './cave-paint.js';
import { glow } from './hut-light.js';
import { paintHead, pictures, roomPaint } from './hut-paint.js';
import { craftVertex } from './craft.js';
import { noise } from './landscape.js';
import { quality } from './quality.js';

// The rock and the sand of the cave, and all that lies in it, for the page. The native engine has cave.mat.
let patterns;
const pattern = name => {
    const map = new T.TextureLoader().load(name, () => { map.ready = true; });
    map.name = name;
    map.wrapS = map.wrapT = T.RepeatWrapping;
    map.anisotropy = quality.name === 'ultra' ? 4 : 2;
    return map;
};
/** The two patterns: also for the pictures of the native engine (tools/gather.js). */
export const cavePictures = () => patterns ??= { rock: pattern('cave-rock.jpg'), sand: pattern('cave-sand.jpg') };
export const seconds = { value: 0 };

const SELF = 31, POOL = 32, FALL = 33, SKY = 34;
export const own = { SELF, POOL, FALL, SKY };
const materials = {};
// `things`: what lies and stands there, else the rock.
export function caveMaterial(things = false) {
    if (materials[things]) return materials[things];
    const material = materials[things] = new T.MeshLambertMaterial({ vertexColors: true, fog: false, side: things ? T.DoubleSide : T.FrontSide });
    const { rock, sand } = cavePictures(), uniforms = { ...glow, ...pictures(false), seconds, rockMap: { value: rock }, sandMap: { value: sand } };
    material.userData.cave = things ? 2 : 1;
    material.customProgramCacheKey = () => 'cave ' + things;
    material.onBeforeCompile = shader => {
        Object.assign(shader.uniforms, uniforms);
        shader.vertexShader = craftVertex.head + 'attribute vec3 light; varying vec3 lightIn, place, facing;\n' + shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            ${craftVertex.body} lightIn=light; place=position; facing=objectNormal;`);
        shader.fragmentShader = `uniform float lamp, hand, seconds, gap; uniform vec3 sky, lampAt, handAt; uniform sampler2D rockMap, sandMap;
            varying vec3 lightIn, place, facing, part; flat varying float kind;
            uniform mat4 homeward;
            #define ROCK(uv) texture2D(rockMap,uv).rgb
            #define SAND(uv) texture2D(sandMap,uv).rgb
            ${noise}${things ? paintHead(false) : ''}${cavePaint}
            vec3 raised(vec3 n, vec3 p, float h) {
                vec3 x=dFdx(p), y=dFdy(p), u=cross(y,n), v=cross(n,x);
                float d=dot(x,u), s=d<0.?-1.:1.;
                return normalize(max(abs(d),1e-7)*n-s*(dFdx(h)*u+dFdy(h)*v));
            }\n` + shader.fragmentShader.replace('#include <opaque_fragment>', `
            vec3 n=normalize(facing), eyeIn=(homeward*vec4(cameraPosition,1.)).xyz, view=normalize(eyeIn-place);
            // The rock itself is only seen from its open side, what stands before it from both.
            if (distance(eyeIn,place) < gap${things ? '' : '-.5'}) discard;
            if (!gl_FrontFacing) n=-n;
            vec3 sunWay=(vec4(directionalLights[0].direction,0.)*viewMatrix).xyz, sunShine=directionalLights[0].color*RECIPROCAL_PI;
            Cave c;
            ${things ? `int what=int(kind+.5);
            if (what==${POOL}) { vec3 wave; outgoingLight=poolOf(diffuseColor.rgb,part,seconds,view,wave)+vec3(1.,.6,.28)*hand*.5*pow(clamp(dot(wave,normalize(normalize(handAt-place)+view)),0.,1.),60.); }
            else if (what==${FALL}) { float run=noise(vec2(part.x*31.,part.y*2.2+seconds*4.3)); if (run<.36) discard; outgoingLight=vec3(.30,.62,.66)*(.35+.75*run); }
            else if (what==${SKY}) outgoingLight=diffuseColor.rgb*sky*1.5;
            else {
                if (what==30) c=rockOf(diffuseColor.rgb,part,n);
                else {
                    vec3 bare=diffuseColor.rgb;
                    ${roomPaint(false)}
                    c=Cave(diffuseColor.rgb,shine*.5,rise);
                }
                n=raised(n,place,(what==30?.0125:.0075)*c.rise);
                outgoingLight=caveLit(c,place,n,eyeIn,lightIn,sky,vec4(lampAt,lamp),vec4(handAt,hand),sunWay,sunShine);
                if (what==${SELF}) outgoingLight+=diffuseColor.rgb*(.55+.45*clamp(dot(n,view),0.,1.));
            }` : `c=rockOf(diffuseColor.rgb,part,n);
            n=raised(n,place,.0125*c.rise);
            outgoingLight=caveLit(c,place,n,eyeIn,lightIn,sky,vec4(lampAt,lamp),vec4(handAt,hand),sunWay,sunShine);`}
            #include <opaque_fragment>`);
        shader.uniforms.homeward = homeward;
    };
    return material;
}
/** From the island into the cave. */
export const homeward = { value: new T.Matrix4() };
