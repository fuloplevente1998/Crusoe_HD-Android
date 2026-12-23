import * as T from 'three';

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
        if (tree || name === 'lianas') {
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
    // One byte per vertex keeps all silhouettes in a single instanced batch.
    // The vines use exactly the same profile as the branches they hang from.
    const species = palm ? 2 : tree || name === 'lianas' ? 1 : 0;
    geometry.setAttribute('species', new T.BufferAttribute(new Uint8Array(position.count).fill(species), 1));
    geometry.setAttribute('foliage', new T.BufferAttribute(weights, 4, true));
}

export function sway(shader, time) {
    shader.uniforms.seconds = time;
    shader.vertexShader = 'uniform float seconds; attribute vec4 foliage; attribute float species;\n' +
        shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
        vec3 rest = transformed;
        // Static habit, shared by colour, depth and all detail levels.
        // Clusters are keyed by the original trunk position, never by frame.
        if (species > .5) {
            float seed = fract(dot(instanceMatrix[3].xz, vec2(.27639,.82719)));
            float y = rest.y;
            if (species < 1.5) {
                float crown = smoothstep(1.05, 2.94, y);
                float flare = 1. + .52*(1.-smoothstep(.15,2.4,y));
                vec2 width = seed < .34 ? vec2(1.52,1.24) :
                    seed < .69 ? vec2(.94,.89) : vec2(1.36,1.05);
                transformed.xz *= mix(vec2(flare),width,crown);
                // Umbrella, upright emergent and windswept fork.
                float fork = abs(rest.x)*.46 - .27*rest.z;
                transformed.y += crown*(seed < .34 ? (3.3-y)*.47 :
                    seed < .69 ? .36*(y-1.6) : fork);
                transformed.x += crown*(seed-.5)*1.58;
                transformed.y += crown*.23*sin(3.*rest.x+1.6*rest.z);
            } else {
                float neck = smoothstep(.05,5.1,y);
                transformed.x += neck*(seed-.5)*3.2;
                transformed.z += neck*(seed-.5)*1.2;
                transformed.y += neck*(seed-.5)*2.1;
                transformed.y += foliage.w*(seed-.45)*.34*length(rest.xz-vec2(1.48,.166));
            }
        }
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

// Painted leaves are thin double-sided cards, so their own normals flicker
// between light and dark from blade to blade. Point the leaf normals out of
// the crown (an ellipsoid for broadleaf trees, a dome for low plants) so each
// plant shades as one soft volume. The shader keeps these normals on both
// faces. Trunks, stems, flowers and fruit keep their exported normals.
const crowns = new WeakSet();
export function crownNormals(geometry, name) {
    if (crowns.has(geometry) || name === 'bamboo' || name === 'lianas') return;
    crowns.add(geometry);
    const { position, color, normal } = geometry.attributes;
    const { smoothstep } = T.MathUtils;
    const blade = i => smoothstep(color.getY(i) - color.getX(i), 0, .08);
    const low = new T.Vector3(Infinity, Infinity, Infinity), high = low.clone().negate();
    const p = new T.Vector3();
    for (let i = 0; i < position.count; i++) {
        if (blade(i) < .5) continue;
        p.fromBufferAttribute(position, i);
        low.min(p);
        high.max(p);
    }
    if (low.x > high.x) return;
    const tree = name === 'canopy' || name === 'southPalm' || name === 'palm';
    const center = low.clone().add(high).multiplyScalar(.5);
    const radius = high.clone().sub(low).multiplyScalar(.5).max(new T.Vector3(.05, .05, .05));
    if (name === 'southPalm' || name === 'palm') {
        // Fronds radiate from the top of the trunk and droop toward the tips.
        center.y = high.y - .9;
        radius.y = Math.max(radius.x, radius.z) * .7;
    } else if (!tree) {
        // A dome centred below the root: brighter tops, soft rims.
        center.set(0, -.55 * high.y, 0);
        radius.set(1, 1, 1);
    }
    // Keep each broadleaf cluster's local curvature visible inside the whole crown.
    const amount = name === 'canopy' ? .42 : tree ? .8 : .72;
    const n = new T.Vector3(), out = new T.Vector3();
    for (let i = 0; i < position.count; i++) {
        const weight = blade(i) * amount;
        if (weight <= 0) continue;
        p.fromBufferAttribute(position, i);
        out.subVectors(p, center).divide(radius).divide(radius);
        if (name === 'southPalm' || name === 'palm') out.y += .35 * out.length();
        out.normalize();
        n.fromBufferAttribute(normal, i);
        // Exported cards face either way. Compare against the outward axis.
        if (n.dot(out) < 0) n.negate();
        n.lerp(out, weight).normalize();
        normal.setXYZ(i, n.x, n.y, n.z);
    }
    normal.needsUpdate = true;
}

// A clump of tapered grass blades, vertex painted from a shaded root to sunlit
// tips. Three triangles a blade, eleven blades: 33 triangles an instance.
export function meadow() {
    const positions = [], colors = [], normals = [];
    let seed = 7;
    const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
    const root = new T.Color(0x2f5a12), middle = new T.Color(0x6f9a25), tip = new T.Color(0xc9d56a);
    const shade = new T.Color();
    function vertex(p, t, warmth, up) {
        positions.push(p.x, p.y, p.z);
        shade.copy(root).lerp(middle, Math.min(1, t * 1.6));
        if (t > .6) shade.lerp(tip, (t - .6) / .4 * warmth);
        colors.push(shade.r, shade.g, shade.b);
        normals.push(up.x, up.y, up.z);
    }
    const a = new T.Vector3(), b = new T.Vector3(), c = new T.Vector3(), d = new T.Vector3(), e = new T.Vector3();
    const side = new T.Vector3(), lean = new T.Vector3(), up = new T.Vector3();
    for (let i = 0; i < 11; i++) {
        const angle = i * 2.39996 + random() * .6;
        const reach = .04 + .2 * Math.sqrt(random());
        const base = new T.Vector3(reach * Math.cos(angle), 0, reach * Math.sin(angle));
        const height = .26 + .3 * random() * (1 - reach * 1.6);
        const width = .035 + .02 * random();
        const bend = .35 + .5 * random();
        lean.set(Math.cos(angle), 0, Math.sin(angle)).multiplyScalar(bend * height);
        side.set(-Math.sin(angle + 1.1 * random()), 0, Math.cos(angle + 1.1 * random())).normalize();
        up.set(lean.x * .6, 1, lean.z * .6).normalize();
        const warmth = .4 + .6 * random();
        // Root pair, a kinked middle pair and the tip.
        a.copy(base).addScaledVector(side, -width);
        b.copy(base).addScaledVector(side, width);
        c.copy(base).addScaledVector(lean, .3).setY(height * .55).addScaledVector(side, -width * .7);
        d.copy(base).addScaledVector(lean, .3).setY(height * .55).addScaledVector(side, width * .7);
        e.copy(base).add(lean).setY(height);
        for (const [p, t] of [[a, 0], [b, 0], [c, .55], [b, 0], [d, .55], [c, .55], [c, .55], [d, .55], [e, 1]]) {
            vertex(p, t, warmth, up);
        }
    }
    // Two seed stalks rise above the blades with a pale, nodding head.
    const straw = new T.Color(0xd9c27a), stem = new T.Color(0x7f9a3a);
    for (let i = 0; i < 2; i++) {
        const angle = i * 3.1 + .7;
        const foot = new T.Vector3(.05 * Math.cos(angle), 0, .05 * Math.sin(angle));
        const top = new T.Vector3(.16 * Math.cos(angle), .62 + .1 * i, .16 * Math.sin(angle));
        const head = top.clone().add(new T.Vector3(.07 * Math.cos(angle), -.1, .07 * Math.sin(angle)));
        side.set(-Math.sin(angle), 0, Math.cos(angle)).multiplyScalar(.012);
        up.set(Math.cos(angle) * .3, 1, Math.sin(angle) * .3).normalize();
        const push = (p, color) => {
            positions.push(p.x, p.y, p.z);
            colors.push(color.r, color.g, color.b);
            normals.push(up.x, up.y, up.z);
        };
        // Thin stem, then a spindle of seeds that is wider in the middle.
        push(foot.clone().sub(side), stem); push(foot.clone().add(side), stem); push(top, stem);
        const mid = top.clone().lerp(head, .45);
        push(top, straw); push(mid.clone().addScaledVector(side, 2.6), straw); push(head, straw);
        push(top, straw); push(head, straw); push(mid.clone().addScaledVector(side, -2.6), straw);
    }
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(positions, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
    geometry.setAttribute('normal', new T.Float32BufferAttribute(normals, 3));
    return geometry;
}
