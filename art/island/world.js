import * as T from 'three';
import { landscape, TILE, isWater, noise, southBeach } from './landscape.js';

// Same IDs as ItemArtMap. 95 is the unused native placeholder.
export const finds = {
    0: 'mango',
    1: 'coconut',
    2: 'silverFish',
    3: 'pebbles',
    4: 'goat',
    5: 'hatchet',
    6: 'vine',
    7: 'dryGrass',
    8: 'branch',
    9: 'tent',
    10: 'cabin',
    11: 'log',
    12: 'canvas',
    13: 'nails',
    14: 'pole',
    15: 'bed',
    16: 'hearth',
    17: 'flag',
    18: 'wreck',
    19: 'ship',
    20: 'clay',
    21: 'rock',
    22: 'sextant',
    23: 'map',
    24: 'banana',
    25: 'papaya',
    26: 'potato',
    27: 'pineapple',
    28: 'berry',
    29: 'hide',
    30: 'capFFF1CE',
    31: 'capE04228',
    32: 'capE2B36E',
    33: 'capF88736',
    34: 'weavingFrame',
    35: 'root',
    36: 'stick',
    37: 'planks',
    38: 'bamboo',
    39: 'moss',
    40: 'brownFish',
    41: 'crab',
    42: 'gator',
    43: 'jaguar',
    44: 'peccary',
    45: 'quiver',
    46: 'porcupine',
    47: 'turtle',
    48: 'snake',
    49: 'boa',
    50: 'barrel',
    51: 'parrot',
    52: 'gull',
    53: 'pelican',
    54: 'sail',
    55: 'shark',
    56: 'blueFish',
    57: 'yellowFish',
    58: 'puffer',
    59: 'goldfish',
    60: 'rug',
    61: 'iguana',
    62: 'toucan',
    63: 'ibis',
    64: 'spiral',
    65: 'whelk',
    66: 'oyster',
    67: 'clam',
    68: 'conch',
    69: 'fur',
    70: 'seaShell',
    71: 'mussel',
    72: 'scallop',
    73: 'star',
    74: 'urchin',
    75: 'egg',
    76: 'knife',
    77: 'hammer',
    78: 'saw',
    79: 'anchor',
    80: 'compass',
    81: 'bow',
    82: 'spit',
    83: 'net',
    84: 'brokenRaft',
    85: 'doubleBed',
    86: 'needle',
    87: 'clayPot',
    88: 'wheel',
    89: 'plane',
    90: 'worm',
    91: 'rope',
    92: 'powder',
    93: 'giantLog',
    94: 'raft',
    96: 'machete',
    97: 'shears',
    98: 'cotton',
    99: 'top0',
    100: 'top1',
    101: 'top2',
    102: 'top3',
    103: 'pants0',
    104: 'pants1',
    105: 'pants2',
    106: 'pants3',
    107: 'shoes0',
    108: 'shoes1',
    109: 'shoes2',
    110: 'shoes3',
    111: 'hat0',
    112: 'hat1',
    113: 'hat2',
    114: 'hat3',
    115: 'woolYarn',
    116: 'cottonYarn',
    117: 'loom',
    118: 'fabric',
    119: 'wool',
};

const campIds = new Set([9, 10, 15, 16, 34, 50, 60, 82, 85, 87, 88, 117]);
export function itemScale(id) {
    if (campIds.has(id) || id === 94) return 1;
    return ({ 21: 1.71, 38: 0.5, 54: 1.54, 93: 2 })[id] ?? 1.18;
}
const palms = [5, 13, 18, 21, 22, 49];
export const animals = new Set(
    [4, 41, 42, 43, 44, 46, 47, 48, 49, 51, 52, 53, 55, 61, 62, 63].map((id) => finds[id]),
);
export const isPalm = (plant) => palms.includes(plant);

export function decoration(plant, terrain, variation) {
    if (isPalm(plant)) return 'palm';
    if (plant === 35) return 'bamboo';
    if ([68, 69].includes(plant)) return 'chest';
    if ([50, 51, 52].includes(plant)) return 'log';
    if ([55, 56, 57, 58, 62, 63, 65].includes(plant)) return 'rock';
    // Keep the generic low vegetation at the tideline out of the dry-land tree pool.
    if (isWater(terrain)) return 'fronds';
    if (variation > 0.57 && terrain !== 7) return 'canopy';
    return variation > 0.28 ? 'flower' : 'fern';
}

function random(x, z) {
    const n = Math.sin(38.1 * x + 73.79 * z) * 43758.5453;
    return n - Math.floor(n);
}

export function createMap(area, cells = ASSETS.areas[area]) {
    const size = Math.sqrt(cells.length);
    const cell = (x, z) => {
        x = Math.round(x);
        z = Math.round(z);
        if (x >= 0 && z >= 0 && x < size && z < size) return cells[z * size + x];
    };
    return { area, cells, size, cell };
}

export function scenery(map, kit, time, tone) {
    const { size, cells } = map;
    const { ground, sea, height, field, hearth } = landscape(map, time, tone);
    const root = new T.Group();
    root.add(ground, sea);
    const instances = new Map();
    const transform = new T.Object3D();
    const meshes = new Map();
    const focus = new T.Vector3();
    const plantMat = new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide });
    const stillMat = plantMat.clone();
    const weathered = stillMat.clone();
    weathered.onBeforeCompile = shader => {
        shader.vertexShader = 'varying vec3 grainPoint;\n' + shader.vertexShader.replace(
            '#include <begin_vertex>', '#include <begin_vertex>\ngrainPoint=position;');
        shader.fragmentShader = 'varying vec3 grainPoint;\n' + noise + shader.fragmentShader.replace(
            '#include <color_fragment>', `#include <color_fragment>
            // One material for sun-bleached canvas, weathered timber and iron.
            vec2 p=grainPoint.xy+grainPoint.z*vec2(.42,.75);
            float closeUp=1.-smoothstep(.026,.092,length(fwidth(grainPoint)));
            float cloth=smoothstep(.41,.72,diffuseColor.g);
            float fleck=noise(p*59.);
            float weather=noise(p*5.2);
            float stripe=noise(vec2(p.x*6.,p.y*65.+3.9*weather));
            float weave=.5+.23*sin(p.x*125.)+.23*sin(p.y*123.);
            float finish=mix(stripe,weave,cloth);
            diffuseColor.rgb*=.79+.41*weather+closeUp*(.55*(finish-.5)+.39*(fleck-.5));
            diffuseColor.rgb*=mix(vec3(.54,.44,.36),vec3(1.09,1.05,.96),
                smoothstep(-.06,.53,grainPoint.y+.1*weather));
            diffuseColor.rgb+=vec3(.094,.082,.065)*smoothstep(.62,.85,weather);
            `);
    };
    const breathing = stillMat.clone();
    breathing.onBeforeCompile = (shader) => {
        shader.uniforms.seconds = time;
        shader.vertexShader =
            'uniform float seconds;\n' +
            shader.vertexShader.replace(
                '#include <begin_vertex>',
                `#include <begin_vertex>
            float cycle = seconds * 2.71 + modelMatrix[3].x;
            transformed.y += sin(cycle)*.029*max(position.y,0.);
            float angle = .18 * sin(.6*cycle)*smoothstep(.15,.43,position.z);
            transformed.xz = mat2(cos(angle),sin(angle),-sin(angle),cos(angle))*transformed.xz;
            `,
            );
    };
    const walking = stillMat.clone();
    const stride = { value: 0 };
    walking.onBeforeCompile = shader => {
        shader.uniforms.stride = stride;
        shader.vertexShader = 'uniform float stride;\n' + shader.vertexShader.replace(
            '#include <begin_vertex>', `#include <begin_vertex>
            // The four feet move in diagonal pairs, anchored at the shoulders.
            float stepOffset = stride * sign(position.x*position.z) * (1.-smoothstep(.06,.43,position.y));
            transformed.z += .14 * stepOffset;
            transformed.y += .059 * max(0.,stepOffset);`);
    };
    const bark = stillMat.clone();
    bark.onBeforeCompile = (shader) => {
        shader.vertexShader = 'varying vec3 woodPos;\n' + shader.vertexShader.replace(
            '#include <begin_vertex>', '#include <begin_vertex>\nwoodPos=position;');
        shader.fragmentShader = 'varying vec3 woodPos;\n' + noise + shader.fragmentShader.replace(
            '#include <color_fragment>', `#include <color_fragment>
            // Object space keeps the split fibres attached to each rotated trunk.
            vec2 grain = vec2(woodPos.x,woodPos.y+.74*woodPos.z);
            float drift = noise(grain * vec2(4.,8.));
            vec2 uv = vec2(grain.x,grain.y+.079*drift);
            float ridge = noise(uv * vec2(7.,46.));
            float fibre = noise(uv * vec2(13.,115.));
            float detail = 1.-smoothstep(.013,.056,length(fwidth(grain)));
            float split = smoothstep(.57,.76,ridge+.19*(fibre-.5));
            float shell = 1.-smoothstep(.64,.68,abs(woodPos.x));
            diffuseColor.rgb *= mix(1.,.75+.46*drift+.49*(fibre-.5)-.55*split,detail*shell);
            diffuseColor.rgb *= mix(.72,1.08,smoothstep(.0,.44,woodPos.y));
            `);
    };
    const stone = stillMat.clone();
    stone.onBeforeCompile = (shader) => {
        shader.vertexShader =
            'varying vec3 localPos;\n' +
            shader.vertexShader.replace(
                '#include <begin_vertex>',
                '#include <begin_vertex>\nlocalPos=position;',
            );
        shader.fragmentShader =
            'varying vec3 localPos;\n' +
            shader.fragmentShader.replace(
                '#include <color_fragment>',
                `#include <color_fragment>
            vec2 uv=localPos.xz+localPos.y*vec2(.74,-.45);
            float mottling=sin(uv.x*13.)*cos(uv.y*8.)*.24+sin(uv.x*39.+uv.y*9.)*.086;
            float grain=fract(52.982*fract(dot(floor(uv*74.),vec2(.06711,.00584))));
            float strata=localPos.y*21.+uv.x*6.+uv.y*4.+mottling*2.;
            float edge=abs(sin(strata));
            float width=max(.035,fwidth(strata));
            // Thin mineral seams follow the rock, fading to the base colour at distance.
            float vein=(1.-smoothstep(.025,.025+width,edge))*(1.-smoothstep(.14,.72,width));
            grain=mix(grain,.5,smoothstep(.02,.09,length(fwidth(uv))));
            diffuseColor.rgb *= .79+.29*grain+.091*mottling;
            diffuseColor.rgb *= mix(vec3(.44,.49,.5),vec3(1.34,1.23,1.14),
                                     smoothstep(.08,.98,localPos.y+mottling*.58));
            diffuseColor.rgb+=vec3(.14,.115,.09)*vein;
            float moss=1.-smoothstep(.15,.26,localPos.y+mottling+grain*.07);
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.113,.184,.023)*(.52+grain*.73),.88*moss);
            `,
            );
    };
    if (ANDROID_GAME) plantMat.defines = { FOLLOW_ISLAND: 1 };
    const windDepth = new T.MeshDepthMaterial({ depthPacking: T.RGBADepthPacking });
    // Share the bend with the shadow pass so leaves and their shadows sway together.
    function bend(shader) {
        shader.uniforms.seconds = time;
        shader.vertexShader =
            'uniform float seconds;\n' +
            shader.vertexShader.replace(
                '#include <begin_vertex>',
                `#include <begin_vertex>
            float wind = seconds * 1.35 + instanceMatrix[3].x * 1.6 + instanceMatrix[3].z * .65;
            float height = max(position.y,0.);
            float tips = smoothstep(2.8,4.9,height);
            transformed.x += sin(wind)*.035*height;
            transformed.z += .021*cos(wind*1.3)*height;
            transformed.y += .035*tips*sin(wind*2.+position.x*3.+position.z);
            `,
            );
    }
    windDepth.onBeforeCompile = bend;
    plantMat.onBeforeCompile = (shader) => {
        bend(shader);
        shader.vertexShader = 'varying vec3 leaf; varying float hue;\n' +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            leaf = position;
            hue = sin(dot(instanceMatrix[3].xz, vec2(3.21,1.27)));`);
        shader.uniforms.focus = { value: focus };
        shader.fragmentShader = 'uniform vec3 focus; varying vec3 leaf; varying float hue;\n' +
            shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
                // Sunlit tips and cooler leaf undersides; texture stays anchored to the plant.
                float veins = sin(leaf.y*19. + sin(leaf.x*6. + leaf.z*4.)*2.);
                float light = smoothstep(.08, 2.8, leaf.y + .09*veins);
                diffuseColor.rgb *= mix(vec3(.58,.78,.85),vec3(1.34,1.14,.86),light);
                diffuseColor.rgb *= 1. + vec3(.145,.055,-.084)*hue;
                diffuseColor.rgb *= .97 + .055*veins + .08*cos(leaf.x*12.-leaf.z*14.);
                #ifdef FOLLOW_ISLAND
                    // Cut a soft, dithered sightline only through foreground foliage.
                    vec3 toHero = -(viewMatrix * vec4(focus,1.)).xyz;
                    float t = clamp(vViewPosition.z / max(.1,toHero.z),0.,1.);
                    float gap = length(vViewPosition.xy-toHero.xy*t);
                    float cover = (1.-smoothstep(.88,1.62,gap))*smoothstep(.15,.8,toHero.z-vViewPosition.z);
                    float dither = fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
                    if (dither < cover) discard;
                #endif
            `);
    };
    function place(name, x, z, scale, angle, base = height(x, z)) {
        if (!instances.has(name)) instances.set(name, []);
        transform.position.set(x * TILE, base, z * TILE);
        transform.rotation.y = angle;
        transform.scale.setScalar(scale);
        transform.updateMatrix();
        instances.get(name).push({ x, z, matrix: transform.matrix.clone() });
    }
    for (let i = 0; i < cells.length; i++) {
        const [t, plant, rock, id, bridge] = cells[i];
        const x = i % size,
            z = Math.floor(i / size);
        const r = random(x, z),
            a = r * Math.PI * 2;
        const y = height(x, z);
        const coastal = southBeach(map, x, z);
        if (coastal && !bridge && !isWater(t)) {
            // Off-centre details leave walking and item centres clear.
            const edge = plant || rock;
            if ((edge && r > .34) || r < .21) {
                place('strandGrass', x + .37 * Math.cos(a), z + .37 * Math.sin(a),
                    (edge ? 1.18 : .58) + .57 * r, a);
            }
        }
        if (bridge) place('bridge', x, z, 1, 0, 0.29);
        if (plant) {
            const base = decoration(plant, t, r);
            let name = base;
            if (coastal && base === 'chest') name = 'southChest';
            if (coastal && base === 'palm') name = 'southPalm';
            const scale = base === 'palm' ? 0.74 + 0.28 * r : 0.88 + 0.39 * r;
            place(name, x, z, scale, a, Math.max(-0.27, y - 0.045));
            if (!isWater(t) && base !== 'chest') {
                place(r < 0.5 ? 'fronds' : 'flower', x + 0.31 * Math.cos(a), z + 0.34 * Math.sin(a), 0.73, a);
                place('groundcover', x, z, 1.3, a);
                if (base === 'palm') place('fronds', x, z, 0.94, a);
            }
        }
        if (rock && !isWater(t)) {
            place('rock', x, z, 0.88 + r * (t === 7 ? 1.36 : 0.73), a, y - 0.08);
            for (let j = 0; j < 4; j++) {
                const angle = a + j * 1.57;
                const px = x + 0.32 * Math.sin(angle),
                    pz = z + 0.32 * Math.cos(angle);
                place('groundcover', px, pz, 0.87 + r * 0.66, angle);
            }
            if (r > 0.41) place('fronds', x + 0.33, z - 0.27, 0.58 + r * 0.46, a);
        }
        if (!ANDROID_GAME && id >= 0 && id !== 95) {
            const name = finds[id];
            if (!name) throw Error('Nincs modell: ' + id);
            const scale = itemScale(id);
            const angle = id === 18 ? 0.18 : id === 43 ? a + Math.PI : a;
            place(name, x, z, scale, angle, Math.max(y, 0.025));
        }
        if (!isWater(t) && !bridge && !rock && id === -1) {
            if ([1, 3, 9, 11].includes(t)) {
                place('groundcover', x - 0.34, z + 0.34, 0.59 + r * 0.74, a);
                place('tuft', x - 0.39, z + 0.34, 0.52 + r * 0.44, a);
                if (r < 0.33) place('fern', x + 0.37, z + 0.38, 0.45, a);
            } else if (r < 0.54) {
                place('rock', x + 0.4, z + 0.35, 0.056 + 0.09 * r, a);
                place('rock', x + 0.34, z + 0.29, 0.041 + 0.07 * r, a + 1);
            }
        }
    }

    const swaying = ['fern', 'palm', 'tuft', 'canopy', 'bamboo', 'flower', 'fronds', 'strandGrass', 'southPalm'];
    for (const [name, list] of instances) {
        const source = kit.getObjectByName(name);
        if (!source?.geometry) throw Error('Hiányzó GLB: ' + name);
        let material = stillMat;
        if (name === 'southChest') material = weathered;
        if (name === 'rock') material = stone;
        if (name === 'log' || name === 'giantLog') material = bark;
        if (swaying.includes(name)) material = plantMat;
        if (animals.has(name)) material = breathing;
        const mesh = new T.InstancedMesh(source.geometry, material, list.length);
        mesh.castShadow = !['groundcover', 'tuft', 'fronds', 'strandGrass'].includes(name);
        if (material === plantMat && mesh.castShadow) mesh.customDepthMaterial = windDepth;
        mesh.receiveShadow = true;
        mesh.frustumCulled = false;
        mesh.name = name;
        root.add(mesh);
        meshes.set(name, mesh);
    }
    let previous;
    function center(x, z) {
        const key = Math.round(x) + size * Math.round(z);
        if (key === previous) return;
        previous = key;
        // Limit the large island grid to the rows inside the fog distance.
        const side = size * 3 - 1;
        const row = Math.floor(z) * 3 + 1;
        const start = Math.max(0, row - 112);
        ground.geometry.setDrawRange(start * side * 6, (Math.min(side, row + 112) - start) * side * 6);
        for (const [name, list] of instances) {
            const mesh = meshes.get(name);
            const radius =
                { tuft: 7, flower: 8, groundcover: 4.7, fronds: 6, fern: 10, rock: 27, canopy: 35, palm: 32, southPalm: 32, strandGrass: 6 }[
                    name
                ] ?? 14;
            let count = 0;
            for (const item of list) {
                if ((x - item.x) ** 2 + (z - item.z) ** 2 >= radius ** 2) continue;
                if (
                    name === 'rock' &&
                    item.matrix.elements[5] < 0.24 &&
                    (x - item.x) ** 2 + (z - item.z) ** 2 > 25
                )
                    continue;
                mesh.setMatrixAt(count++, item.matrix);
            }
            mesh.count = count;
            mesh.visible = count > 0;
            mesh.instanceMatrix.needsUpdate = true;
        }
    }
    function dispose() {
        meshes.forEach((mesh) => mesh.dispose());
        for (const mesh of [ground, sea]) {
            mesh.geometry.dispose();
            mesh.material.dispose();
        }
        breathing.dispose();
        walking.dispose();
        stone.dispose();
        bark.dispose();
        windDepth.dispose();
        plantMat.dispose();
        stillMat.dispose();
        weathered.dispose();
        field.dispose();
    }
    return { root, ground, center, dispose, height, hearth, breathing, walking, stride, stillMat, weathered, bark, focus };
}
