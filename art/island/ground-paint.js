import { prepared } from './ahead.js';
import * as T from 'three';
import { quality } from './quality.js';

// The surface of the ground, painted once and repeated: r the soft dents of dry
// sand, g the clods and pebbles of bare earth, b blades of short grass, a the
// scattered grains, dark or bright. The colours come from the map (landscape.js).
// Nothing in it runs in one direction, so no tile shows stripes.
const { clamp, lerp } = T.MathUtils;

function painter(size) {
    let seed = 7;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    const field = Float32Array.from({ length: 4096 }, random);
    const at = (x, y, period) => field[(((x % period) + period) % period * 57 + ((y % period) + period) % period * 131 + period * 17) & 4095];
    // Value noise that closes on itself at the edge of the picture.
    const noise = (u, v, period) => {
        const x = u * period, y = v * period, i = Math.floor(x), j = Math.floor(y);
        let f = x - i, g = y - j;
        f = f * f * (3 - 2 * f);
        g = g * g * (3 - 2 * g);
        return lerp(lerp(at(i, j, period), at(i + 1, j, period), f), lerp(at(i, j + 1, period), at(i + 1, j + 1, period), f), g);
    };
    return { random, noise };
}

export function paintGround(size) {
    const { random, noise } = painter(size), picture = new Uint8Array(size * size * 4);
    const unit = size / 512, wrap = a => ((Math.round(a) % size) + size) % size;
    const sand = new Float32Array(size * size), earth = new Float32Array(size * size);
    // A round mark over the edge of the picture; `shape` gives its height from
    // the middle (0) to the rim (1).
    const stamp = (field, x, y, radius, shape) => {
        const r = Math.ceil(radius);
        for (let b = -r; b <= r; b++) for (let a = -r; a <= r; a++) {
            const d = Math.hypot(a, b) / radius;
            if (d < 1) field[wrap(y + b) * size + wrap(x + a)] += shape(d);
        }
    };
    const soft = depth => d => depth * (1 - d * d) ** 2;
    for (let n = 0; n < 150; n++)
        stamp(sand, random() * size, random() * size, (16 + 34 * random()) * unit, soft(-.05 - .2 * random()));
    for (let n = 0; n < 110; n++)
        stamp(earth, random() * size, random() * size, (12 + 30 * random()) * unit, soft(.2 * random() - .04));
    for (let n = 0; n < 520; n++) {
        const high = .14 + .24 * random();
        stamp(earth, random() * size, random() * size, (1.6 + 6.5 * random() ** 3) * unit, d => high * Math.sqrt(1 - d * d));
    }
    for (let j = 0, k = 0, n = 0; j < size; j++) for (let i = 0; i < size; i++, n++, k += 4) {
        const u = i / size, v = j / size, grain = random() - .5;
        const cloud = noise(u, v, 9) - .5, small = noise(v, u, 23) - .5, fine = noise(u, v, 61) - .5;
        picture[k] = 255 * clamp(.6 + sand[n] + .24 * cloud + .22 * small + .12 * fine + .1 * grain, 0, 1);
        picture[k + 1] = 255 * clamp(.38 + earth[n] + .2 * cloud - .3 * small + .24 * fine + .13 * grain, 0, 1);
        picture[k + 2] = 255 * clamp(.26 + .3 * small + .1 * grain, 0, 1);
        picture[k + 3] = 128;
    }
    // Blades of grass, each lighter toward its tip, lying over one another every way.
    for (let n = 0; n < 5600; n++) {
        const angle = random() * 6.283, length = (12 + 20 * random()) * unit, light = .3 + .55 * random(), bend = .05 * (random() - .5) / unit;
        let x = random() * size, y = random() * size, way = angle;
        for (let s = 0; s < length; s += .7) {
            const t = s / length, half = 1.5 * unit * (1 - t * t);
            for (let w = -half; w <= half; w += .7) {
                const k = 4 * (wrap(y + w * Math.cos(way)) * size + wrap(x - w * Math.sin(way)));
                picture[k + 2] = 255 * clamp(light * (.5 + .6 * t) + .07 * w / unit, 0, 1);
            }
            x += .7 * Math.cos(way);
            y += .7 * Math.sin(way);
            way += bend;
        }
    }
    // Crumbs of shell and of dark stone.
    for (let n = 0; n < 1000; n++) {
        const radius = (.6 + 1.5 * random() ** 3) * unit, tone = random() > .42 ? 15 + 60 * random() : 205 + 50 * random();
        const x = random() * size, y = random() * size, r = Math.ceil(radius);
        for (let b = -r; b <= r; b++) for (let a = -r; a <= r; a++) {
            const cover = clamp(radius + .5 - Math.hypot(a, b), 0, 1), k = 4 * (wrap(y + b) * size + wrap(x + a)) + 3;
            picture[k] = lerp(picture[k], tone, cover);
        }
    }
    return picture;
}

let picture;
export function groundPicture() {
    const size = quality.leafSheet / 4;
    picture ??= prepared('ground') ?? paintGround(size);
    const texture = new T.DataTexture(picture, size, size);
    texture.wrapS = texture.wrapT = T.RepeatWrapping;
    texture.magFilter = T.LinearFilter;
    texture.minFilter = T.LinearMipmapLinearFilter;
    texture.generateMipmaps = true;
    // Every step here is paid on each pixel of the ground, several times over.
    texture.anisotropy = quality.ultra ? 4 : quality.leafSheet > 1024 ? 2 : 1;
    texture.needsUpdate = true;
    return texture;
}

// `coat` is the surface under this pixel as (sand, earth, grass). Two sizes of
// the picture, one of them turned, so the repetition does not show; the mipmaps
// smooth both in the distance. `slope` is how much it turns toward the sun: ultra
// bends the normal instead (surface.js) and has no need of it.
export const groundHead = 'uniform sampler2D soilPicture; uniform vec3 sunDirection;\n';
export const readGround = (ultra = quality.ultra) => /* glsl */ `
const mat2 askew=mat2(.8,.6,-.6,.8);
vec2 nearAt=ground.xz*.21, wideAt=askew*ground.xz*.083;
vec4 nearCoat=texture2D(soilPicture,nearAt);
vec3 wideCoat=texture2D(soilPicture,wideAt).rgb;
vec3 coat=mix(nearCoat.rgb,wideCoat,vec3(.45,.4,.25));
// Lighter and darker patches as wide as a clearing.
float patches=texture2D(soilPicture,ground.zx*.016).r-.52;
vec3 slope=vec3(0.);
${ultra ? '' : `if (closeUp > 0.) {
    vec2 toSun=sunDirection.xz/max(.3,length(sunDirection.xz))*.008;
    slope=1.5*(nearCoat.rgb-texture2D(soilPicture,nearAt+toSun).rgb)*closeUp*phase.x;
}`}
// Red and brown earth is far less green than the sand of the beach.
float earthy=1.-smoothstep(.5,.68,diffuseColor.g/max(.01,diffuseColor.r));
`;
