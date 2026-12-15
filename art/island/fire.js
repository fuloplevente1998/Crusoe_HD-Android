import * as T from 'three';

// One clock for all instances. Sample the flicker once per frame, not per terrain pixel.
export const fireClock = { value: 0 };
export const firePower = { value: 0 };
export function updateFirelight(daylightRed, distanceSq) {
    const seconds = fireClock.value;
    // Fade before liveObjects drops the nearest hearth at the four-tile boundary.
    const proximity = 1 - T.MathUtils.smoothstep(distanceSq, 2.5 ** 2, 3.5 ** 2);
    const night = 1 - T.MathUtils.smoothstep(daylightRed, .39, 1);
    const pulse = 1 + .095 * Math.sin(seconds * 6.7) + .055 * Math.sin(seconds * 11.6);
    firePower.value = proximity * (.24 + night * .94) * pulse;
}

export function flames() {
    const positions = [], shades = [], motion = [], indices = [];
    const color = new T.Color();
    // motion.x is height along a tongue, or a negative tag for coals (-1) and sparks (-2).
    function vertex(x, y, z, tint, lift, phase) {
        positions.push(x, y, z);
        color.setHex(tint);
        shades.push(color.r, color.g, color.b);
        motion.push(lift, phase);
    }
    const rings = [[0, .56, 0xff901c], [.24, 1, 0xffec83], [.6, .57, 0xffac20], [.88, .18, 0xff5311]];
    for (let i = 0; i < 7; i++) {
        const angle = i * Math.PI / 3, radius = i ? .21 : 0;
        const height = i ? .46 + .14 * Math.cos(i * 2.7) : .93;
        for (const [t, width, tint] of rings) {
            const r = width * (i ? .113 : .181);
            const reach = radius * (1 - .63 * t * t);
            const previous = positions.length / 3 - 8;
            for (let k = 0; k < 8; k++) {
                const b = k * Math.PI / 4;
                vertex(reach * Math.cos(angle) + r * Math.cos(b), .19 + t * height,
                    reach * Math.sin(angle) + r * Math.sin(b), tint, t, angle);
                if (!t) continue;
                const u = previous + k, v = previous + (k + 1) % 8;
                indices.push(u, u + 8, v, v, u + 8, v + 8);
            }
        }
        // A single tip per tongue leaves room for embers within the old triangle budget.
        const tip = positions.length / 3;
        vertex(.37 * radius * Math.cos(angle), .19 + height, .37 * radius * Math.sin(angle),
            0xef4111, 1, angle);
        const last = tip - 8;
        for (let k = 0; k < 8; k++) indices.push(last + k, tip, last + (k + 1) % 8);
    }

    const bed = positions.length / 3;
    vertex(0, .18, 0, 0xffb831, -1, 0);
    for (let i = 0; i < 16; i++) {
        const a = i * Math.PI / 8;
        vertex(.45 * Math.cos(a), .113, .45 * Math.sin(a), i % 2 ? 0xe94a0a : 0x681b0d, -1, a);
        indices.push(bed, bed + 1 + (i + 1) % 16, bed + 1 + i);
    }
    // Tetrahedra remain visible from any camera angle. Only the shader moves them above the fire.
    for (let i = 0; i < 4; i++) {
        const n = positions.length / 3;
        for (let k = 0; k < 3; k++) {
            const a = k * Math.PI * 2 / 3;
            vertex(.025 * Math.cos(a), .2, .025 * Math.sin(a), 0xff7c12, -2, i);
            indices.push(n + k, n + 3, n + (k + 1) % 3);
        }
        vertex(0, .28, 0, 0xffed91, -2, i);
        indices.push(n, n + 1, n + 2);
    }
    // Smoke wisps (stage 3): grey tetrahedra rising and swelling above the
    // flames, same shared geometry/material as the fire, no extra draw call.
    for (let i = 0; i < 6; i++) {
        const n = positions.length / 3;
        for (let k = 0; k < 3; k++) {
            const a = k * Math.PI * 2 / 3;
            vertex(.09 * Math.cos(a), .95, .09 * Math.sin(a), 0x9a938c, -3, i);
            indices.push(n + k, n + 3, n + (k + 1) % 3);
        }
        vertex(0, 1.12, 0, 0xb8b0a6, -3, i);
        indices.push(n, n + 1, n + 2);
    }
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(positions, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(shades, 3));
    geometry.setAttribute('motion', new T.Float32BufferAttribute(motion, 2));
    geometry.setIndex(indices);
    geometry.boundingSphere = new T.Sphere(new T.Vector3(0, 1.1, 0), 1.45);
    const material = new T.MeshBasicMaterial({ vertexColors: true });
    material.onBeforeCompile = shader => {
        shader.uniforms.seconds = fireClock;
        shader.vertexShader = 'uniform float seconds; attribute vec2 motion;\n' + shader.vertexShader.replace(
            '#include <begin_vertex>', `#include <begin_vertex>
            float phase = seconds*6.7 + dot(modelMatrix[3].xz, vec2(.71,.47));
            float t = motion.x;
            if (t >= 0.) {
                // All vertices in a ring move together, so its silhouette never tears.
                float wave = phase + motion.y*2. + t*4.;
                float lift = position.y-.19;
                transformed.y += lift*(.37 + .15*sin(wave) + .09*cos(phase*1.73+motion.y));
                transformed.xz *= 1.1 + .12*sin(wave);
                transformed.xz += lift*t*vec2(.13+.19*sin(wave), .12*cos(wave*.8));
                vColor.rgb = mix(vColor.rgb, vec3(1.,.98,.61), .82*(1.-smoothstep(.0,.68,t)));
            } else if (t == -1.) {
                vColor.rgb *= .83 + .25*sin(phase + motion.y*3.);
            } else if (t == -3.) {
                float age = fract(seconds*.16 + motion.y*.173 + modelMatrix[3].x*.05);
                float size = smoothstep(0.,.18,age)*(1.-smoothstep(.75,1.,age));
                transformed = (position-vec3(0.,1.,0.))*(.5+age*2.2)*size;
                transformed.y += 1.05 + age*2.1;
                transformed.xz += age*vec2(.55+.3*sin(phase*.3+motion.y),.25*cos(phase*.23));
                vColor.rgb = mix(vec3(.62,.6,.57),vec3(.85,.84,.82),age)*(.35+.65*size);
            } else {
                float a = motion.y*2.4;
                float age = fract(seconds*(.52+.09*sin(a)) + motion.y*.618 + modelMatrix[3].x*.1);
                float size = smoothstep(0.,.16,age)*(1.-smoothstep(.52,1.,age));
                transformed = (position-vec3(0.,.2,0.))*size;
                transformed.y += .49 + age*(1.4+.37*cos(a));
                transformed.xz += (.21+.15*age)*vec2(cos(a),sin(a));
                transformed.x += age*(.28+.13*sin(phase+a));
            }`);
    };
    const mesh = new T.Mesh(geometry, material);
    mesh.name = 'Flames';
    return mesh;
}
