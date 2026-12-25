import * as T from 'three';
import { craftPaint } from './craft.js';
import { groundPicture } from './ground-paint.js';
import { quality } from './quality.js';

// What the rooms are made of. She stands much closer to a floor, a mat or a wall in there than
// to anything outside, so these have a finer paint of their own next to that of craft.js: the
// numbers are the last ones of `kinds` (sculpt.js). Each pattern ends before it gets smaller
// than a pixel, so nothing shimmers.

// Half the size of the mat in the tent and of the rug in the hut.
export const MAT = [.98, 1.31], RUG = [1.10, 1.13];
const RED = 0xc2432c, TEAL = 0x23877f, LINEN = 0xf3e6c8, GOLD = 0xe0a437, BROWN = 0x8a4f2c;

// The rug from the loom, knot by knot.
export function rugColour(x, z) {
    const { abs, max, floor } = Math, a = abs(x) / RUG[0], b = abs(z) / RUG[1];
    if (max(a, b) > .93) return RED;
    if (max(a, b) > .84) return LINEN;
    const d = a * 1.05 + b;
    return b > .70 ? [TEAL, GOLD][floor(abs(x) * 7) % 2] : d < .18 ? RED : [LINEN, TEAL, GOLD, RED, BROWN, LINEN][floor(d * 5.2) % 6];
}
const KNOTS = [48, 60];
let knots;
function rugPicture() {
    if (knots) return knots;
    const [w, h] = KNOTS, data = new Uint8Array(w * h * 4), c = new T.Color();
    for (let j = 0, k = 0; j < h; j++) for (let i = 0; i < w; i++, k += 4) {
        c.setHex(rugColour(((i + .5) / w * 2 - 1) * RUG[0], ((j + .5) / h * 2 - 1) * RUG[1])).convertLinearToSRGB();
        data.set([c.r * 255 + .5, c.g * 255 + .5, c.b * 255 + .5, 255], k);
    }
    knots = new T.DataTexture(data, w, h);
    knots.colorSpace = T.SRGBColorSpace;
    knots.magFilter = T.LinearFilter;
    knots.minFilter = T.LinearMipmapLinearFilter;
    knots.generateMipmaps = true;
    knots.anisotropy = quality.leafSheet > 1024 ? 4 : 2;
    knots.needsUpdate = true;
    return knots;
}
let soil;
// The sand is that of the shore (ground-paint.js).
export const pictures = tent => tent ? { soilPicture: { value: soil ??= groundPicture() } } : { rugPicture: { value: rugPicture() } };

const colour = hex => `vec3(${new T.Color(hex).toArray().map(v => v.toFixed(4)).join()})`, pair = v => `vec2(${v.map(n => n.toFixed(4)).join()})`;
const STRANDS = 24;
export const paintHead = tent => `uniform sampler2D ${tent ? 'soilPicture' : 'rugPicture'};
// Strands over and under each other, two by two: how light it is, how high, which strand.
vec3 plaited(vec2 q, vec2 wide) {
    vec2 cell=floor(q), f=q-cell-.5;
    float m=mod(cell.x+cell.y,4.), down=step(m,1.5);
    float beside=mix(f.y,f.x,down), along=mix(m-2.+f.x,m+f.y,down)+.5, strand=mix(cell.y+.3,cell.x+57.7,down);
    float bow=sin(1.5708*along), high=(1.-3.4*beside*beside)*(.45+.55*bow);
    float seen=1.-smoothstep(.20,.62,max(wide.x,wide.y)), own=hash(vec2(strand,3.1));
    float split=noise(vec2(along*.7+strand*7.3,beside*11.))-.5;
    return vec3(mix(.80,.42+.66*high+.20*(own-.5)+.24*split,seen),high*seen,down);
}
`;

const common = `if (made==13) {
        // Sawn boards and peeled logs: long, nearly straight fibres.
        float across=part.y*42.+part.z*42.+1.7*noise(vec2(part.x*.8,part.y*3.+part.z*3.));
        float fibre=noise(vec2(part.x*1.25,across)), fine=noise(vec2(part.x*3.4,across*2.9));
        float pore=smoothstep(.70,.90,noise(vec2(part.x*2.1,across*1.6+9.)))*closeUp;
        rise=.5*fibre+.3*fine-.7*pore;
        diffuseColor.rgb*=.93+.14*broad+closeUp*(.26*(fibre-.5)+.17*(fine-.5))-.20*pore;
        shine=vec2(.05,16.);
    } else if (made==19) {
        vec3 weave=plaited(part.xy*${STRANDS}.,spread.xy*${STRANDS}.);
        diffuseColor.rgb*=1.12*weave.x;
        rise=1.2*weave.y;
    }`;
const hutOnly = ` else if (made==15) {
        // Knot by knot, with a pixel's width of blending between two colours.
        vec2 at=(part.xy/${pair(RUG)}*.5+.5)*${pair(KNOTS)}, wide=max(spread.xy/${pair(RUG)}*.5*${pair(KNOTS)},1e-4), edges=floor(at+.5);
        diffuseColor.rgb=textureGrad(rugPicture,(edges+clamp((at-edges)/wide,-.5,.5))/${pair(KNOTS)},partX.xy/${pair(RUG)}*.5,partY.xy/${pair(RUG)}*.5).rgb;
        float rib=sin(part.y*166.8), seen=1.-smoothstep(.006,.016,spread.y), row=hash(vec2(floor(at.y),5.));
        diffuseColor.rgb*=.94+.08*broad+.07*(row-.5)+seen*(.10*rib+.16*(noise(vec2(part.x*150.,floor(at.y*3.)))-.5));
        rise=.35*rib*seen;
        edge=.10;
    } else if (made==18) {
        // Thatch: straws that lie side by side down the roof.
        float lock=noise(vec2(part.x*1.6,part.y*15.)), hair=noise(vec2(part.x*3.6+lock,part.y*88.)), thin=1.-smoothstep(.006,.022,reach);
        float wisp=noise(vec2(part.x*2.3+lock*2.,part.y*37.+7.));
        diffuseColor.rgb*=.80+.28*lock+closeUp*.44*(wisp-.5)+thin*.46*(hair-.5);
        rise=(.9*hair+.5*lock)*closeUp;
    }`;
const tentOnly = ` else if (made==14) {
        // The mat of plaited grass, some of its strands dyed: bound in red, with bands of teal.
        vec2 cell=(floor(part.xy*${STRANDS}.)+.5)/${STRANDS}., wide=spread.xy*${STRANDS}.;
        vec3 weave=plaited(part.xy*${STRANDS}.,wide);
        cell=mix(cell,part.xy,smoothstep(.5,1.2,max(wide.x,wide.y)));
        vec2 rim=${pair(MAT)}-abs(cell);
        float end=${MAT[1].toFixed(2)}-abs(cell.y), zig=abs(end-.36-.17*abs(fract(cell.x*3.06)-.5)*2.), soft=.4*spread.y;
        float dyed=1.-smoothstep(.042-soft,.042+soft,zig);
        dyed=max(dyed,1.-smoothstep(.022-soft,.022+soft,abs(end-.17)));
        diffuseColor.rgb=mix(diffuseColor.rgb,${colour(TEAL)},.92*dyed);
        diffuseColor.rgb=mix(diffuseColor.rgb,${colour(RED)},1.-smoothstep(.062-soft,.062+soft,min(rim.x,rim.y)));
        diffuseColor.rgb*=1.16*weave.x*(.94+.10*broad);
        rise=1.3*weave.y;
    } else if (made==16) {
        // Sailcloth: smooth from afar, single threads close by. part.z is the height over the
        // floor: along it the cloth is dyed.
        float slub=noise(vec2(part.x*5.,part.y*120.))+noise(vec2(part.x*120.,part.y*5.))-1., near=1.-smoothstep(.0025,.0075,reach);
        float soft=max(.6*spread.z,.002), fold=noise(part.xy*1.3);
        diffuseColor.rgb=mix(diffuseColor.rgb,${colour(TEAL)},1.-smoothstep(.20-soft,.20+soft,part.z));
        diffuseColor.rgb*=1.-.45*smoothstep(.020+soft,.010,abs(part.z-.235));
        diffuseColor.rgb*=.955+.075*fold+.05*(noise(part.xy*4.7)-.5)+.11*slub*near;
        rise=.20*slub*near+.25*fold;
        edge=.06;
    } else if (made==17) {
        // Trodden sand, with the grains and crumbs of the shore.
        const mat2 askew=mat2(.8,.6,-.6,.8);
        vec4 coat=textureGrad(soilPicture,part.xy*.21,partX.xy*.21,partY.xy*.21);
        float more=textureGrad(soilPicture,askew*part.xy*.083,askew*partX.xy*.083,askew*partY.xy*.083).r-.52, crumbs=coat.a-.5;
        diffuseColor.rgb*=1.+.80*(coat.r-.52)+.42*more+.20*(fleck-.5)*closeUp;
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.18,.091,.044),.55*smoothstep(.08,.35,-crumbs)*closeUp);
        diffuseColor.rgb+=vec3(.25,.19,.11)*smoothstep(.12,.4,crumbs)*closeUp;
        rise=1.1*coat.r*closeUp;
    }`;
const chain = 'if (made==1) {';
if (!craftPaint.includes(chain)) throw Error('craft.js has changed');
export const roomPaint = tent => `vec3 spread=fwidth(part), partX=dFdx(part), partY=dFdy(part);\n`
    + craftPaint.replace(chain, common + (tent ? tentOnly : hutOnly) + ' else ' + chain)
    // Steel without the sun on it, but not blue.
    + '\nif (made==2 && diffuseColor.b>diffuseColor.r) { diffuseColor.rgb=mix(diffuseColor.rgb,vec3(1.7,1.6,1.48)*dot(diffuseColor.rgb,vec3(.3,.5,.2)),.86); edge*=.4; }';
