import * as T from 'three';
import { kinds } from './sculpt.js';
import { relief } from './glint.js';
import { quality } from './quality.js';

// What things are made of. Every vertex carries the frame of its part and a
// material number (`grain`), so timber shows grain along each beam, linen a
// weave, iron rust and brass a shine. Before this, all of them shared one
// striped wood pattern.

// The exported props have no such frame. Find their separate parts, the
// longest axis of each, and read the material from the paint.
function kindOf(r, g, b, name) {
    const high = Math.max(r, g, b), low = Math.min(r, g, b), spread = high - low, sat = high ? spread / high : 0;
    const hue = !spread ? 0 : 60 * (high === r ? ((g - b) / spread + 6) % 6 : high === g ? 2 + (b - r) / spread : 4 + (r - g) / spread);
    if (hue > 165 && hue < 215 && sat > .55 && high > .75) return kinds.glass;
    if (hue > 70 && hue < 150 && sat > .35) return kinds.leaf;
    if (hue > 150 && hue < 200 && sat > .4) return kinds.cloth;
    if (sat < .3) return high > .72 ? kinds.cloth : b > r * 1.04 ? kinds.iron : name === 'ship' || name === 'wreck' || name === 'cabin' ? kinds.wood : kinds.stone;
    if (high > .82 && sat < .47) return kinds.cloth;
    if (hue > 36 && hue < 62 && sat > .55 && high > .62) return name === 'shelter' || name === 'cabin' || name === 'hat2' ? kinds.straw : kinds.brass;
    if ((hue < 10 || hue > 330) && sat > .6 && high > .6) return kinds.cloth;
    if (high > .8 && hue < 40 && sat < .58) return kinds.straw;
    return kinds.wood;
}

function measure(geometry, name) {
    const { position, color } = geometry.attributes, count = position.count, index = geometry.index;
    const parent = Int32Array.from({ length: count }, (_, i) => i), keys = new Map();
    const find = i => { while (parent[i] !== i) i = parent[i] = parent[parent[i]]; return i; };
    for (let i = 0; i < count; i++) {
        const key = `${Math.round(position.getX(i) * 5e3)},${Math.round(position.getY(i) * 5e3)},${Math.round(position.getZ(i) * 5e3)}`;
        if (keys.has(key)) parent[find(i)] = find(keys.get(key));
        else keys.set(key, i);
    }
    const corner = i => index ? index.getX(i) : i, total = index ? index.count : count;
    for (let i = 0; i < total; i += 3) for (const k of [1, 2]) parent[find(corner(i + k))] = find(corner(i));
    const parts = new Map(), p = new T.Vector3();
    for (let i = 0; i < count; i++) {
        const root = find(i);
        if (!parts.has(root)) parts.set(root, { n: 0, mean: new T.Vector3(), m: [0, 0, 0, 0, 0, 0] });
        const part = parts.get(root);
        part.n++;
        part.mean.add(p.fromBufferAttribute(position, i));
    }
    for (const part of parts.values()) part.mean.divideScalar(part.n);
    for (let i = 0; i < count; i++) {
        const { mean, m } = parts.get(find(i));
        const { x, y, z } = p.fromBufferAttribute(position, i).sub(mean);
        m[0] += x * x; m[1] += y * y; m[2] += z * z; m[3] += x * y; m[4] += x * z; m[5] += y * z;
    }
    let number = 0;
    for (const part of parts.values()) {
        const [a, b, c, d, e, f] = part.m, axis = part.along = new T.Vector3(a + .01, b + .02, c + .015).normalize();
        for (let i = 0; i < 24; i++) axis.set(a * axis.x + d * axis.y + e * axis.z, d * axis.x + b * axis.y + f * axis.z, e * axis.x + f * axis.y + c * axis.z).normalize();
        if (!axis.lengthSq()) axis.set(1, 0, 0);
        part.side = new T.Vector3(Math.abs(axis.y) > .9 ? 1 : 0, Math.abs(axis.y) > .9 ? 0 : 1, 0).cross(axis).normalize();
        part.up = new T.Vector3().crossVectors(axis, part.side);
        part.shift = number++ * 2.37 % 9;
    }
    const grain = new Float32Array(count * 4), c = new T.Color();
    for (let i = 0; i < count; i++) {
        const { mean, along, side, up, shift } = parts.get(find(i));
        p.fromBufferAttribute(position, i).sub(mean);
        c.fromBufferAttribute(color, i).convertLinearToSRGB();
        grain.set([p.dot(along) + shift, p.dot(up) + shift * .37, p.dot(side), kindOf(c.r, c.g, c.b, name)], i * 4);
    }
    geometry.setAttribute('grain', new T.BufferAttribute(grain, 4));
}

export function crafted(geometry, name = '') {
    if (!geometry.attributes.grain) measure(geometry, name);
    return geometry;
}

export const craftVertex = {
    head: 'attribute vec4 grain; varying vec3 part; flat varying float kind;\n',
    body: 'part=grain.xyz; kind=grain.w;',
};

// Runs with `noise` in scope. Leaves `shine` (strength, sharpness) and `rise`
// (height of the painted relief) for the light.
export const craftPaint = `
    float reach=length(fwidth(part));
    float closeUp=1.-smoothstep(.018,.075,reach), thread=1.-smoothstep(.005,.016,reach);
    float broad=noise(part.xy*4.7+part.z*3.1), fleck=noise(part.xy*37.+part.z*29.);
    vec2 shine=vec2(0.,20.);
    float rise=0., edge=0.;
    int made=int(kind+.5);
    if (made==1) {
        // Timber: long fibres that wander, dark pores, a sun-bleached skin.
        float across=part.y*31.+part.z*23.+2.6*broad;
        float fibre=noise(vec2(part.x*2.1,across)), fine=noise(vec2(part.x*4.7,across*3.3));
        float pore=smoothstep(.66,.86,noise(vec2(part.x*6.,across*2.1)))*closeUp;
        rise=.6*fibre+.4*fine-.8*pore;
        diffuseColor.rgb*=.80+.28*broad+closeUp*(.42*(fibre-.5)+.26*(fine-.5))-.26*pore;
        shine=vec2(.05,16.);
    } else if (made==2) {
        float rust=smoothstep(.56,.80,.62*broad+.38*fleck);
        diffuseColor.rgb*=.80+.34*broad+.08*(fleck-.5)*closeUp;
        diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.30,.125,.05)*(.6+.8*fleck),.55*rust);
        rise=.16*fleck*closeUp;
        shine=vec2(.75*(1.-.8*rust),34.);
        edge=.30*(1.-rust);
    } else if (made==3) {
        diffuseColor.rgb*=.74+.42*broad;
        rise=.18*fleck*closeUp;
        shine=vec2(1.,30.);
        edge=.34;
    } else if (made==4) {
        float weave=sin(part.x*230.)*sin(part.y*230.+part.z*230.);
        // As relief the threads need some eight pixels each, or they turn into a chequered cloth.
        rise=.35*weave*(1.-smoothstep(.003,.007,reach))+.5*broad;
        diffuseColor.rgb*=.88+.20*broad+.10*weave*thread+.07*(fleck-.5)*closeUp;
        edge=.10;
    } else if (made==5) {
        float twist=sin(part.x*74.+(part.y+part.z)*95.), hair=noise(vec2(part.x*9.,(part.y-part.z)*120.));
        rise=(.6*twist+.5*hair)*closeUp;
        diffuseColor.rgb*=.90+.16*broad+closeUp*(.15*twist+.30*(hair-.5));
    } else if (made==6) {
        float worn=smoothstep(.52,.78,broad);
        rise=.6*fleck*closeUp;
        diffuseColor.rgb*=.82+.22*broad+.20*(fleck-.5)*closeUp;
        diffuseColor.rgb=mix(diffuseColor.rgb,diffuseColor.rgb*1.45+.02,.4*worn);
        shine=vec2(.16,14.);
    } else if (made==7) {
        float ring=sin(part.x*62.+4.*broad);
        diffuseColor.rgb*=.94+.10*broad+.07*ring*closeUp;
        rise=.3*ring*closeUp;
        shine=vec2(.55,42.);
        edge=.26;
    } else if (made==8) {
        vec2 q=part.xy*vec2(21.,25.);
        q.x+=.5*mod(floor(q.y),2.);
        vec2 cell=fract(q)-vec2(.2,.5);
        float scale=smoothstep(.75,.30,length(cell));
        diffuseColor.rgb*=.90+.12*broad+closeUp*.26*(scale-.55);
        rise=scale*closeUp;
        shine=vec2(.62,30.);
        edge=.22;
    } else if (made==9) {
        diffuseColor.rgb*=.76+.36*broad+.36*(fleck-.5)*closeUp;
        rise=1.1*fleck*closeUp;
        shine=vec2(.05,12.);
    } else if (made==10) {
        float vein=sin(part.x*44.-abs(part.y)*70.);
        diffuseColor.rgb*=.92+.18*broad+.07*vein*closeUp;
        rise=.25*vein*closeUp;
        shine=vec2(.14,18.);
    } else if (made==11) {
        diffuseColor.rgb*=.90+.18*broad;
        shine=vec2(1.3,70.);
        edge=.55;
    } else if (made==12) {
        float hair=noise(vec2(part.x*11.,(part.y+part.z)*64.+5.*broad));
        rise=hair*closeUp;
        diffuseColor.rgb*=.82+.24*broad+.50*(hair-.5)*closeUp;
        edge=.16;
    } else {
        diffuseColor.rgb*=.92+.16*broad+.10*(fleck-.5)*closeUp;
        rise=.12*fleck*closeUp;
        shine=vec2(.34,26.);
        edge=.06;
    }
`;

// Contact with the ground. `grainPoint` is the place in the model.
export const contactPaint = 'diffuseColor.rgb*=mix(vec3(.62,.57,.54),vec3(1.05,1.03,1.),smoothstep(-.04,.26,grainPoint.y+.08*(broad-.5)));';

// The bark of felled trunks. `woodPos` is the place in the model.
export const barkPaint = `
    // Object space keeps the split fibres attached to each rotated trunk.
    vec2 grain = vec2(woodPos.x,woodPos.y+.74*woodPos.z);
    float drift = noise(grain * vec2(4.,8.));
    vec2 uv = vec2(grain.x,grain.y+.079*drift);
    float ridge = noise(uv * vec2(7.,46.));
    float fibre = noise(uv * vec2(13.,115.));
    float detail = 1.-smoothstep(.013,.056,length(fwidth(grain)));
    float split = smoothstep(.57,.76,ridge+.19*(fibre-.5));
    // Not on sawn and split wood, which is pale.
    float shell = 1.-smoothstep(.27,.42,diffuseColor.r);
    diffuseColor.rgb *= mix(1.,.75+.46*drift+.49*(fibre-.5)-.55*split,detail*shell);
    diffuseColor.rgb *= mix(.72,1.08,smoothstep(.0,.44,woodPos.y));
`;

// `shadeless` parts of the light: a highlight from the sun and a sky rim.
export function craftLight(shader) {
    const raised = quality.name !== 'low';
    shader.fragmentShader = shader.fragmentShader
        .replace('void main() {', (raised ? relief : '') + 'void main() {')
        .replace('#include <normal_fragment_maps>', '#include <normal_fragment_maps>'
            + (raised ? '\nnormal=embossed(normal,.0075*rise);' : ''))
        .replace('#include <lights_fragment_begin>', `#include <lights_fragment_begin>
            vec3 halfway=normalize(directLight.direction+geometryViewDir);
            reflectedLight.directDiffuse+=directLight.color*mix(vec3(1.),diffuseColor.rgb*2.4,made==3?.8:.25)
                *shine.x*.42*pow(saturate(dot(normal,halfway)),shine.y);
            float rim=1.-saturate(dot(normal,geometryViewDir));
            reflectedLight.indirectDiffuse+=edge*rim*rim*rim*(.35+.9*diffuseColor.rgb)*vec3(.80,.94,1.08);`);
}
