import * as T from 'three';

// A small seamless pattern shared by the crowns and the fallen leaves. Red
// stores the folded blade's shade, green its coverage. No per-frame painting.
function paintLeaves(size) {
    const data = new Uint8Array(size * size * 2);
    let seed = 43;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    for (let i = 0; i < 168; i++) {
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
                const index = ((j + size) % size * size + (k + size) % size) * 2;
                const fold = Math.abs(v) < .14 ? .28 : v > 0 ? .11 : -.13;
                data[index] = 255 * T.MathUtils.clamp(tint + fold + .15 * u, 0, 1);
                data[index + 1] = 255;
            }
        }
    }
    return data;
}

const size = 128;
let pattern;
export function leafTexture() {
    pattern ??= paintLeaves(size);
    const texture = new T.DataTexture(pattern, size, size, T.RGFormat);
    texture.wrapS = texture.wrapT = T.RepeatWrapping;
    texture.magFilter = T.LinearFilter;
    texture.minFilter = T.LinearMipmapLinearFilter;
    texture.generateMipmaps = true;
    texture.needsUpdate = true;
    return texture;
}

// Four bytes per shared vertex. The colour and depth passes use exactly the
// same weights, even though the depth shader has no vertex colours.
export function prepareFoliage(geometry, name) {
    if (geometry.hasAttribute('foliage')) return;
    const { position, color } = geometry.attributes;
    const weights = new Uint8Array(position.count * 4);
    const { clamp, smoothstep } = T.MathUtils;
    const palm = name === 'southPalm';
    const tree = palm || name === 'canopy';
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
        if (tree || name === 'lianas' || name === 'bamboo') {
            const edge = palm ? smoothstep(reach, .5, 3.2) : tip;
            const crown = tree ? smoothstep(y, 1.8, 2.7) : free;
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
            : name === 'canopy' ? .26 + .51 * smoothstep(y, 2.2, 4.9) + .23 * tip
            : .5 * bend + .28 * free + .42 * tip;
        weights[4 * i + 2] = 255 * clamp(exposure, 0, 1);
        weights[4 * i + 3] = 255 * blade;
    }
    geometry.setAttribute('foliage', new T.BufferAttribute(weights, 4, true));
}

export function sway(shader, time) {
    shader.uniforms.seconds = time;
    shader.vertexShader = 'uniform float seconds; attribute vec4 foliage;\n' +
        shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
        // Project a single world-space breeze onto each rotated plant's axes.
        vec2 breeze = vec2(.94,.34);
        vec2 axis = normalize(vec2(dot(instanceMatrix[0].xz,breeze),dot(instanceMatrix[2].xz,breeze)));
        float phase = seconds*1.72 - dot(instanceMatrix[3].xz,vec2(.39,.14));
        // Slow gust envelope: calm spells, then a breeze rolls through the crowns.
        float envelope = .55 + .45*sin(seconds*.23 - dot(instanceMatrix[3].xz,vec2(.05,.02)));
        float gust = envelope*(sin(phase) + .32*sin(phase*1.63+.9));
        float flutter = sin(phase*2.35 + dot(position.xz,vec2(2.6,1.9)) + position.y);
        transformed.xz += axis*(.207*foliage.x*gust + .093*foliage.y*flutter);
        transformed.y += foliage.y*(.18*flutter + .084*gust);
        `);
}
