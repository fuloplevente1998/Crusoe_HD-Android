import * as T from 'three';
import { TILE } from './landscape.js';

// A small seamless pattern shared by the crowns and the fallen leaves. Red
// stores the folded blade's shade, green its coverage. The remaining channels
// carry premultiplied sand detail and its coverage, sampled by the same fetch.
function paintLeaves(size) {
    const data = new Uint8Array(size * size * 4);
    let seed = 43;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    for (let i = 0; i < 104; i++) {
        const x = random() * size, y = random() * size;
        const angle = random() * Math.PI * 2, dx = Math.cos(angle), dy = Math.sin(angle);
        const length = 4 + random() * 7, width = length * (.24 + random() * .23);
        const tint = .22 + .49 * random();
        for (let j = Math.floor(y - length); j <= y + length; j++) {
            for (let k = Math.floor(x - length); k <= x + length; k++) {
                const u = ((k - x) * dx + (j - y) * dy) / length;
                const span = 1 - u * u;
                const v = ((j - y) * dx - (k - x) * dy) / width - .22 * span;
                if (Math.abs(v) >= span) continue;
                const index = ((j + size) % size * size + (k + size) % size) * 4;
                const fold = Math.abs(v) < .14 ? .28 : v > 0 ? .11 : -.13;
                data[index] = 255 * T.MathUtils.clamp(tint + fold + .15 * u, 0, 1);
                data[index + 1] = 255;
            }
        }
    }
    // Tiny shell fans, pebbles and their contact shadows. Paint across the
    // wrap boundary and keep this pattern independent of the leaf channels.
    function fleck(x, y, radius, angle, shell) {
        const c = Math.cos(angle), s = Math.sin(angle), extent = Math.ceil(1.6*radius);
        for (let j = Math.floor(y)-extent; j <= y+extent; j++) {
            for (let i = Math.floor(x)-extent; i <= x+extent; i++) {
                const u = ((i-x)*c + (j-y)*s)/radius;
                const v = ((j-y)*c - (i-x)*s)/radius;
                const width = shell ? .61+.35*T.MathUtils.clamp(v,-1,1) : .68;
                const r2 = u*u/(width*width)+v*v;
                const k = 4*((j+size)%size*size+(i+size)%size);
                if (r2 < 1) {
                    const rib = shell ? .14*Math.cos(12*u/width) : 0;
                    data[k+2] = 255*T.MathUtils.clamp((shell ? .94 : .48)-.23*r2+rib,0,1);
                    data[k+3] = 255;
                } else if (r2 < 1.94 && !data[k+3]) {
                    data[k+3] = 115*(1.94-r2);
                }
            }
        }
    }
    for (let i=0; i<10; i++) {
        const x = random()*size, y = random()*size;
        fleck(x,y,2.1+random()*1.7,random()*6.28,i%2===0);
        for (let j=0; j<5; j++) {
            fleck(x+random()*21-10,y+random()*14-7,.8+random()*1.16,random()*6.28,false);
        }
    }
    return data;
}

// Paint overlapping sprays once, then let mipmaps blend them in the distance.
// Red carries the folded leaf's value and green the warm edge and midrib.
// Wrapping each stroke keeps the pattern continuous across the tile boundary.
let sprays;
function paintSprays(size) {
    const data = new Uint8Array(size * size * 2);
    let seed = 127;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    for (let i = 0; i < 142; i++) {
        const x = random() * size, y = random() * size, angle = random() * Math.PI * 2;
        const length = 11 + random() * 12, tint = .34 + .36 * random();
        for (let j = -2; j <= 2; j++) {
            const a = angle + j * .65, dx = Math.cos(a), dy = Math.sin(a);
            const reach = length * (1 - .11 * Math.abs(j));
            const width = reach * (.29 + .14 * random());
            const cx = x + dx * reach, cy = y + dy * reach;
            const light = tint + .14 * random() - .055 * Math.abs(j);
            for (let row = Math.floor(cy - reach); row <= cy + reach; row++) {
                for (let col = Math.floor(cx - reach); col <= cx + reach; col++) {
                    const u = ((col - cx) * dx + (row - cy) * dy) / reach;
                    const span = 1 - u * u;
                    const v = ((row - cy) * dx - (col - cx) * dy) / width + j * .14 * span;
                    if (Math.abs(v) >= span) continue;
                    const k = 2 * (((row + size) % size) * size + (col + size) % size);
                    const edge = Math.abs(v) > span - .13;
                    const rib = Math.abs(v) < .085;
                    const value = light + .19 * u + (v > 0 ? .09 : -.09) - .1 * Math.abs(v);
                    data[k] = 255 * T.MathUtils.clamp(value, 0, 1);
                    data[k+1] = rib || (edge && v > 0) ? 210 : 0;
                }
            }
        }
    }
    return data;
}

export function crownTexture() {
    const size = 256;
    sprays ??= paintSprays(size);
    return repeatingTexture(sprays, size, T.RGFormat);
}

const size = 128;
let pattern;
export function leafTexture() {
    pattern ??= paintLeaves(size);
    return repeatingTexture(pattern, size, T.RGBAFormat);
}

function repeatingTexture(data, size, format) {
    const texture = new T.DataTexture(data, size, size, format);
    texture.wrapS = texture.wrapT = T.RepeatWrapping;
    texture.magFilter = T.LinearFilter;
    texture.minFilter = T.LinearMipmapLinearFilter;
    texture.generateMipmaps = true;
    texture.needsUpdate = true;
    return texture;
}

// Four bytes per shared vertex. The colour and depth passes use exactly the
// same weights, even though the depth shader has no vertex colours.
// Each low plant ends somewhere beyond two fifths of its range, a tree in the last
// tenth, by its own place, and grows in from nothing there. The shader below
// uses the same numbers.
export const reachOf = (x, z, tree) => 1 - (tree ? .1 : .6) * ((x * .27639 + z * .82719) % 1);

export function prepareFoliage(geometry, name, range = 255) {
    if (geometry.hasAttribute('foliage')) return;
    const { position, color } = geometry.attributes;
    const weights = new Uint8Array(position.count * 4);
    const { clamp, smoothstep } = T.MathUtils;
    const palm = name === 'southPalm';
    // Grass keeps the light of the ground it grows from.
    const grass = ['turf', 'meadow', 'tuft', 'groundcover', 'strandGrass', 'straw'].includes(name);
    const tree = palm || /^tree|Tree$/.test(name);
    for (let i = 0; i < position.count; i++) {
        const x = position.getX(i), y = position.getY(i), z = position.getZ(i);
        // The coastal palm crown is offset by its curved trunk (flora.py).
        const reach = palm ? Math.hypot(x - 1.48, z - .166) : Math.hypot(x, z);
        const blade = smoothstep(color.getY(i) - color.getX(i), 0, .08);
        const free = smoothstep(y, .02, .38);
        const tip = palm ? smoothstep(reach, .35, 3.2) : smoothstep(reach, .08, 1.4);
        const bend = palm ? smoothstep(y, 0, 4.7) : smoothstep(y, 0, 3.9);
        // Keep the wood rigid even high in the crown. The curved palm's
        // attachment point and its coconuts sit inside the inner half metre.
        if (tree) {
            const edge = palm ? smoothstep(reach, .5, 3.2) : tip;
            const crown = smoothstep(y, 1.8, 2.7);
            const leaf = blade * edge * crown;
            weights[4 * i] = 255 * .10 * leaf;
            weights[4 * i + 1] = 255 * .075 * leaf;
        } else {
            weights[4 * i] = 255 * (.78 * bend + .19 * free);
            weights[4 * i + 1] = 255 * free * tip * blade * .42;
        }
        // The old height ramp saturated most of the crown. Bake a cool interior
        // and sunlit tips into the existing tint byte, including the distant mesh.
        const exposure = palm ? .34 + .41 * smoothstep(y, 3.4, 6.7) + .25 * tip
            : tree ? .36 + .51 * smoothstep(y, 2.2, 4.9) + .23 * tip
            : grass ? .66 + .5 * smoothstep(y, 0, .3)
            : .5 * bend + .28 * free + .42 * tip;
        weights[4 * i + 2] = 255 * clamp(exposure, 0, 1);
        weights[4 * i + 3] = 255 * blade;
    }
    // One byte per vertex keeps all silhouettes in a single instanced batch.
    const species = palm ? 2 : tree ? 1 : 0;
    geometry.setAttribute('range', new T.BufferAttribute(new Uint8Array(position.count).fill(range), 1));
    geometry.setAttribute('species', new T.BufferAttribute(new Uint8Array(position.count).fill(species), 1));
    geometry.setAttribute('foliage', new T.BufferAttribute(weights, 4, true));
}

export function sway(shader, time, focus) {
    shader.uniforms.seconds = time;
    shader.uniforms.focus = { value: focus };
    shader.vertexShader = 'uniform float seconds; uniform vec3 focus; attribute vec4 foliage; attribute float species, range;\n' +
        shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
        vec3 rest = transformed;
        // Static habit, shared by colour, depth and all detail levels.
        // Keyed by the original trunk position, never by frame.
        if (species > .5) {
            float seed = fract(dot(instanceMatrix[3].xz, vec2(.27639,.82719)));
            float y = rest.y;
            if (species < 1.5) {
                // Each species keeps its own outline: a slight lean is all.
                transformed.x += .05*(seed-.5)*y*y;
            } else {
                float neck = smoothstep(.05,5.1,y);
                transformed.x += neck*(seed-.5)*3.2;
                transformed.z += neck*(seed-.5)*1.2;
                transformed.y += neck*(seed-.5)*2.1;
                transformed.y += foliage.w*(seed-.45)*.34*length(rest.xz-vec2(1.48,.166));
            }
        }
        // Grow in at the edge of the range (reachOf).
        float limit = range*${TILE.toFixed(2)}*(1.-(species>.5 ? .1 : .6)*fract(dot(instanceMatrix[3].xz,vec2(.27639,.82719))));
        transformed *= 1.-smoothstep(.84,1.,distance(instanceMatrix[3].xz,focus.xz)/limit);
        // Project a single world-space breeze onto each rotated plant's axes.
        vec2 breeze = vec2(.94,.34);
        vec2 axis = normalize(vec2(dot(instanceMatrix[0].xz,breeze),dot(instanceMatrix[2].xz,breeze)));
        float phase = seconds*1.72 - dot(instanceMatrix[3].xz,vec2(.39,.14));
        float gust = sin(phase) + .32*sin(phase*1.63+.9);
        float flutter = sin(phase*2.35 + dot(position.xz,vec2(2.6,1.9)) + position.y);
        transformed.xz += axis*(.207*foliage.x*gust + .093*foliage.y*flutter);
        transformed.y += foliage.y*(.18*flutter + .084*gust);
        `);
}
