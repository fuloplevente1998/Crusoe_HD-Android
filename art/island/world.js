import { terrainWindow, cameraTravel, cameraTurn } from './terrain-window.js';
import * as T from 'three';
import { firePower } from './fire.js';
import { coats } from './coat.js';
import { landscape, TILE, isWater, isRockDecor, noise, palette } from './landscape.js';
import { crownTexture, crownNormals, meadow, prepareFoliage, sway } from './foliage.js';
import { treeDetail, middleLimit, nearLimit, portraitFactor, budScale } from './tree-detail.js';
import { distantPlant } from './horizon.js';
import { wrack } from './structures.js';
import { quality } from './quality.js';
import { lushNames, lushPlant, plantLush } from './lush.js';
import { finishLeaves, finishStone, finishWood } from './surface.js';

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
    // Gameplay expansion (120-143): dedicated models from expedition.py.
    120: 'herb', 121: 'resin', 122: 'coir', 123: 'charcoal',
    124: 'driedFish', 125: 'herbTea', 126: 'rainwater', 127: 'smokedFish',
    128: 'preservedFruit', 129: 'collector', 130: 'dryingRack', 131: 'bigChest',
    132: 'hammock', 133: 'fishTrap', 134: 'lantern', 135: 'repairKit',
    136: 'waterskin', 137: 'shelter', 138: 'sailRaft', 139: 'navKit',
    140: 'signalPart', 141: 'expeditionPack', 142: 'lens', 143: 'treasureChest',
};

const campIds = new Set([9, 10, 15, 16, 34, 50, 60, 82, 85, 87, 88, 117, 129, 130, 131, 132, 133, 137, 140, 142, 143]);
// These GLB names retain the pilot prefix for compatibility with the generator.
export const detailModels = { 5: 'southHatchet', 9: 'southTent', 94: 'southRaft' };
const weatheredNames = new Set([
    ...Object.values(detailModels), 'southChest', 'bridge',
    ...[...campIds, 8, 12, 14, 17, 18, 19, 36, 37, 38, 45, 54, 76, 77, 78, 81, 83, 84, 89, 91]
        .map(id => finds[id]),
    ...Object.keys(finds).filter(id => id >= 99).map(id => finds[id]),
    ...[0,1,3,6,7,13,20,22,23,24,25,26,27,28,29,30,31,32,33,35,39,64,65,66,67,68,69,70,71,72,73,74,75,79,80,86,90,92,96,97,98].map(id => finds[id]),
]);
export const isWeathered = name => weatheredNames.has(name);
// Taller landmarks remain legible beyond the pickup and wildlife range.
const landmarks = new Set([...campIds, 11, 17, 18, 19, 21, 54, 84, 89, 93, 94, 138]);
export const isLandmark = id => landmarks.has(id);

export function itemScale(id) {
    if (campIds.has(id) || id === 94 || id === 138) return 1;
    return ({ 21: 1.71, 38: 0.5, 54: 1.54, 93: 2,
        120: 1.1, 121: 1.1, 122: 1.1, 123: 1.1, 124: 1.1, 125: 1.1,
        126: 1.1, 127: 1.1, 128: 1.1, 134: 1.0, 135: 1.1, 136: 1.1,
        139: 1.2, 141: 1.1 })[id] ?? 1.18;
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
    if (isRockDecor(plant)) return 'rock';
    // Keep the generic low vegetation at the tideline out of the dry-land tree pool.
    if (isWater(terrain)) return 'fronds';
    // Broadleaf crowns belong on existing forest obstacles, never on a new walkable tile.
    if (terrain === 9 || terrain === 11) return variation < .18 ? 'bamboo' : 'canopy';
    if (variation > 0.57 && terrain !== 7) return 'canopy';
    return variation > 0.28 ? 'flower' : 'fern';
}

export const randomAt = (x, z) => random(x, z);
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

// A pair of looping vines with alternating folded leaves. One small instanced
// mesh in the canopy's local coordinates, with only the leaves responding to wind.
function hangingVines() {
    const positions = [], colors = [];
    function triangle(a, b, c, tint) {
        positions.push(...a, ...b, ...c);
        const color = new T.Color(tint);
        colors.push(...color, ...color, ...color);
    }
    for (const [angle, drop] of [[0, 1.94], [2.4, 1.36], [4.8, 2.26]]) {
        const point = (r, h, offset) => new T.Vector3(r, h, offset).applyAxisAngle(T.Object3D.DEFAULT_UP, angle);
        let last, edge;
        for (let i = 0; i <= 14; i++) {
            const t = i / 14, side = i % 2 ? 1 : -1;
            const y = 3.04 - drop * Math.sin(Math.PI * t);
            const r = 1.06 + .21 * Math.sin(6.28 * t);
            const z = .96 * t - .48;
            const a = point(r, y, z), b = point(r + .035, y + .02, z - .04);
            if (i) {
                triangle(last, edge, a, 0x64552a);
                triangle(edge, b, a, 0x594522);
            }
            if (i > 1 && i < 13) {
                const tip = point(r + side*.15, y - .24, z + .08);
                triangle(a, point(r + side*.14, y - .08, z - .05), tip, 0x669836);
                triangle(a, tip, point(r + side*.05, y - .08, z + .14), 0x398039);
            }
            last = a;
            edge = b;
        }
    }
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(positions, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
    geometry.computeVertexNormals();
    return geometry;
}

// Cluster painted rock vertices once. Picking surfaces stay full-size.
function distantRock(source, spacing) {
    const { position, color } = source.attributes;
    const clusters = new Map(), points = [], colors = [], weights = [], triangles = [];
    const indices = new Uint32Array(position.count);
    for (let i = 0; i < position.count; i++) {
        const x = position.getX(i), y = position.getY(i), z = position.getZ(i);
        const key = [x, y, z].map(n => Math.round(n / spacing)).join(',');
        if (!clusters.has(key)) {
            clusters.set(key, weights.length);
            points.push(0,0,0);
            colors.push(0,0,0);
            weights.push(0);
        }
        const index = clusters.get(key), offset = 3 * index;
        indices[i] = index;
        weights[index]++;
        points[offset] += x;
        points[offset+1] += y;
        points[offset+2] += z;
        colors[offset] += color.getX(i);
        colors[offset+1] += color.getY(i);
        colors[offset+2] += color.getZ(i);
    }
    for (let i = 0; i < points.length; i++) {
        const count = weights[Math.floor(i/3)];
        points[i] /= count;
        colors[i] /= count;
    }
    // After clustering, several original faces can cover exactly the
    // same triangle. The material is two-sided, so keep it only once.
    const unique = new Set(), stride = weights.length;
    const faces = source.index?.array;
    for (let i = 0; i < (faces?.length ?? position.count); i += 3) {
        const a = indices[faces ? faces[i] : i], b = indices[faces ? faces[i+1] : i+1],
            c = indices[faces ? faces[i+2] : i+2];
        if (a === b || b === c || a === c) continue;
        const low = Math.min(a,b,c), high = Math.max(a,b,c);
        const key = (low*stride + a+b+c-low-high)*stride + high;
        if (unique.has(key)) continue;
        unique.add(key);
        triangles.push(a,b,c);
    }
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(points, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
    geometry.setIndex(triangles);
    geometry.computeVertexNormals();
    return geometry;
}

// `sky` holds the daylight direction and phase uniforms for the water (daylight.js).
export function scenery(map, kit, time, tone, sky) {
    const { size, cells } = map;
    const focus = new T.Vector3();
    const tall = (x, z) => {
        const [t, plant] = map.cell(x, z) ?? [];
        const kind = plant ? decoration(plant, t, random(x, z)) : null;
        return kind === 'canopy' || kind === 'palm' || kind === 'bamboo' || kind === 'chest' || kind === 'log' || kind === 'rock';
    };
    const { ground, sea, height, field, surf, hearth, leaves, shadeRoots, shadeCanopy } = landscape(map, time, tone, focus, tall, sky);
    const root = new T.Group();
    root.add(ground, sea);
    const instances = new Map();
    const transform = new T.Object3D();
    const meshes = new Map();
    const plantMat = new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide });
    const stillMat = plantMat.clone();
    const weathered = stillMat.clone();
    weathered.onBeforeCompile = shader => {
        shader.uniforms.hearth = { value: hearth };
        shader.uniforms.firePower = firePower;
        shader.vertexShader = 'uniform vec2 hearth; varying float firelight; varying vec3 grainPoint;\n' +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            grainPoint=position;
            vec4 local = vec4(position,1.);
            #ifdef USE_INSTANCING
                local = instanceMatrix * local;
            #endif
            vec2 delta = (modelMatrix*local).xz - hearth;
            float d2 = dot(delta,delta) + position.y*position.y;
            firelight = max(0.,1.-d2/22.) / (1.+2.5*d2);`);
        shader.fragmentShader = 'uniform float firePower; varying float firelight; varying vec3 grainPoint;\n' +
            noise + shader.fragmentShader.replace(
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
            // Irregular fine lines in the grain. Fade them before they can alias in motion.
            float fiber=sin(119.*p.y+13.*weather+4.*stripe+1.3*fleck);
            float pore=smoothstep(.71,.91,fleck);
            float wear=(.19*fiber-.31*pore)*closeUp;
            diffuseColor.rgb*=1.+wear;
            diffuseColor.rgb+=vec3(.054,.039,.018)*closeUp*smoothstep(.67,.89,stripe);
            diffuseColor.rgb*=.79+.41*weather+closeUp*(.55*(finish-.5)+.39*(fleck-.5));
            diffuseColor.rgb*=mix(vec3(.54,.44,.36),vec3(1.09,1.05,.96),
                smoothstep(-.06,.53,grainPoint.y+.1*weather));
            diffuseColor.rgb+=vec3(.094,.082,.065)*smoothstep(.62,.85,weather);
            totalEmissiveRadiance += vec3(1.,.285,.036)*firelight*firePower*(.36+diffuseColor.rgb);
            `);
        if (quality.ultra) finishWood(shader);
    };
    // Only the occupied deck gets a sightline. Leave moored sails opaque.
    const deck = weathered.clone();
    deck.onBeforeCompile = shader => {
        weathered.onBeforeCompile(shader);
        shader.uniforms.deckFocus = { value: focus };
        shader.fragmentShader = 'uniform vec3 deckFocus;\n' +
            shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
            if (grainPoint.y > .52) {
                vec3 target = -(viewMatrix * vec4(deckFocus, 1.)).xyz;
                float ratio = vViewPosition.z / max(.1, target.z);
                vec2 delta = (vViewPosition.xy-target.xy*ratio)*vec2(1.,.51);
                float cut = (1.-smoothstep(.39,.73,length(delta))) *
                    smoothstep(.08,.51,target.z-vViewPosition.z);
                if (fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584)))) < cut) discard;
            }`);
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
    const coat = coats();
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
        shader.uniforms.limestone = { value: palette(map.area).stone };
        shader.vertexShader =
            'varying vec3 localPos;\n' +
            shader.vertexShader.replace(
                '#include <begin_vertex>',
                '#include <begin_vertex>\nlocalPos=position;',
            );
        shader.fragmentShader =
            'uniform float limestone; varying vec3 localPos;\n' +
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
            float grey=dot(diffuseColor.rgb,vec3(.3,.59,.11));
            diffuseColor.rgb=mix(diffuseColor.rgb,grey*vec3(1.,1.05,1.12),limestone);
            // Broken lichen along ledges and moss around the lower facets.
            // Reuse the filtered mineral pattern rather than another sampler.
            float shelf=localPos.y+.78*mottling+.09*(grain-.5);
            float pockets=(1.-smoothstep(.09,.31,edge))*(1.-smoothstep(.15,.75,width));
            float moss=(1.-limestone*.73)*(1.-smoothstep(.16,.42,shelf-.19*pockets));
            vec3 growth=mix(vec3(.031,.094,.049),vec3(.31,.38,.068),smoothstep(.0,.45,localPos.y));
            diffuseColor.rgb=mix(diffuseColor.rgb,growth*(.58+.74*grain),.83*moss);
            float lichen=smoothstep(.15,.26,mottling+.16*(grain-.5))*smoothstep(.32,.62,localPos.y);
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.54,.44,.23),lichen*(.48-.32*limestone));
            // Weathering collects in fractured ledges. Highlight only the
            // upper lip and let the cracks blur out before they shimmer.
            float scale=1.-smoothstep(.028,.115,length(fwidth(uv)));
            float fault=sin(dot(uv,vec2(4.6,-7.2))+localPos.y*4.+mottling*1.63);
            float split=1.-smoothstep(.012,.13,abs(fault));
            float lip=smoothstep(.04,.18,fault)*(1.-smoothstep(.18,.32,fault));
            diffuseColor.rgb*=1.+scale*(.27*lip-.61*split);
            diffuseColor.rgb+=scale*vec3(.045,.065,.012)*lichen*moss;
            `,
            );
        if (quality.ultra) finishStone(shader);
    };
    // Both cameras follow the castaway, so both keep a sightline through foliage.
    plantMat.defines = { FOLLOW_ISLAND: 1 };
    const crownMat = plantMat.clone();
    plantMat.alphaToCoverage = crownMat.alphaToCoverage = quality.ultra;
    crownMat.defines = { ...plantMat.defines, BROADLEAF: 1 };
    // Only the two extra tree layers carry an attachment point and a limit.
    plantMat.defaultAttributeValues = crownMat.defaultAttributeValues = { bud: [0,0,0,0] };
    const sprays = crownTexture();
    const windDepth = new T.MeshDepthMaterial({ depthPacking: T.RGBADepthPacking });
    windDepth.onBeforeCompile = shader => sway(shader, time);
    plantMat.onBeforeCompile = crownMat.onBeforeCompile = function (shader) {
        sway(shader, time);
        shader.uniforms.sunDirection = sky?.direction ?? { value: new T.Vector3(0,1,0) };
        shader.uniforms.phase = sky?.phase ?? { value: new T.Vector3(1,1,0) };
        shader.vertexShader = `varying vec3 leaf; varying float blade;
            attribute vec4 bud; uniform vec3 sunDirection, phase;\n` +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            if (bud.w > 0.) {
                float range = distance(cameraPosition,instanceMatrix[3].xyz);
                if (projectionMatrix[0][0] > projectionMatrix[1][1]) range *= ${portraitFactor};
                transformed = mix(position, bud.xyz/${budScale.toFixed(1)}, smoothstep(bud.w-4.,bud.w-${cameraTravel.toFixed(1)},range));
            }
            leaf = transformed;
            blade = foliage.w;
            float hue = sin(dot(instanceMatrix[3].xz, vec2(3.21,1.27)));
            #ifdef BROADLEAF
                // Keep sunlit broadleaf crowns jade even in the warmest colour variant.
                vec3 tint = mix(vec3(.48,.79,1.34), vec3(.87,1.08,1.02), foliage.z);
                tint *= 1. + vec3(.38,.17,-.28)*hue;
            #else
                // Keep the flowers and the bark distinct from the cool inner leaves.
                vec3 tint = mix(vec3(.14,.46,.88), vec3(1.52,1.48,.93),foliage.z);
                tint *= 1. + vec3(.64,.22,-.38)*hue;
                // Shift the shaded lower crown toward blue-green, keeping the
                // original orange fruit and flowers on the unpainted branch.
                tint *= mix(vec3(.66,.93,1.32),vec3(1.09,1.02,.92),foliage.z);
            #endif
            vColor.rgb *= mix(vec3(.87,.86,.84),tint,blade);
            // Warm transmission on backlit leaves only, fading with cloud cover.
            if (blade > 0. && species > .5) {
                vec3 ray = normalize((instanceMatrix*vec4(position,1.)).xyz-cameraPosition);
                vec3 n = normalize(mat3(instanceMatrix)*normal);
                float rim = 1.-abs(dot(n,ray));
                float glow = smoothstep(.1,.98,dot(sunDirection,ray))*rim*rim;
                vColor.rgb += vec3(.29,.19,.021)*glow*blade*phase.x*(1.-phase.z);
            }`);
        shader.uniforms.focus = { value: focus };
        shader.uniforms.leaves = { value: this === crownMat ? sprays : leaves };
        shader.fragmentShader = 'uniform vec3 focus; uniform sampler2D leaves; varying vec3 leaf; varying float blade;\n' +
            shader.fragmentShader.replace('#include <normal_fragment_begin>', `#include <normal_fragment_begin>
                // Crown normals (foliage.js) already face out of the plant on both sides of a leaf.
                normal = mix(normal, normalize(vNormal), step(.5, blade));`)
            .replace('#include <color_fragment>', `#include <color_fragment>
                // Project the overlapping leaf marks in model space so they move with each crown.
                float depthFade = smoothstep(18., 61., vViewPosition.z);
                #ifdef BROADLEAF
                    // Project onto the broadest face plane so leaves also read
                    // on steep crown sides. One texture lookup per fragment.
                    vec3 axis = abs(cross(dFdx(leaf), dFdy(leaf)));
                    vec2 uv = axis.y > max(axis.x,axis.z) ? leaf.xz : axis.x > axis.z ? leaf.zy : leaf.xy;
                    uv *= .67;
                    // Stretch the same paint into longitudinal bark ridges.
                    float ridge = leaf.x + .73*leaf.z + .033*sin(leaf.y*4.+leaf.z*7.);
                    vec2 woodUV = vec2(ridge*1.76,leaf.y*.21);
                    vec2 paint = texture2D(leaves,mix(woodUV,uv,blade)).rg;
                    float light = smoothstep(.08,.88,paint.r);
                    vec3 shade = mix(vec3(.27,.44,.78),vec3(1.48,1.51,1.13),light);
                    vec3 lime = vec3(.089,.103,.025)*(light*light + .42*paint.g);
                    float furrow = sin(39.*ridge+4.*paint.r);
                    float ridges = smoothstep(.34,.95,furrow)-smoothstep(.51,.91,-furrow);
                    vec3 bark = diffuseColor.rgb*(.68 + .86*paint.r + .27*paint.g
                        + .31*ridges*(1.-smoothstep(.02,.08,fwidth(ridge))));
                    float moss = (1.-smoothstep(.0,1.1,leaf.y))*smoothstep(.32,.68,paint.r);
                    bark = mix(bark,vec3(.057,.134,.043),.78*moss);
                    vec3 pigment = mix(bark,diffuseColor.rgb*shade + lime,blade);
                    diffuseColor.rgb = mix(pigment,diffuseColor.rgb,depthFade);
                #else
                    vec2 patchUV = (leaf.xz + leaf.y*vec2(.48,-.64))*.46;
                    vec2 paint = texture2D(leaves,patchUV).rg;
                    float light = mix(.69 + 1.46*paint.r - .24*paint.g, 1.04, depthFade);
                    float mottled = smoothstep(.28,.83,paint.r) * (1.-depthFade);
                    diffuseColor.rgb += blade*mottled*vec3(.048,.092,.008);
                    float grain = cos(leaf.x*19.-leaf.z*14.+sin(leaf.y*4.));
                    float bark = .96 + (.16*grain+.31*(paint.r-.22))*(1.-depthFade);
                    diffuseColor.rgb *= mix(bark,light,blade);
                #endif
                #ifdef FOLLOW_ISLAND
                    // Cut a soft, dithered sightline only through foreground foliage.
                    vec3 toHero = -(viewMatrix * vec4(focus,1.)).xyz;
                    float t = clamp(vViewPosition.z / max(.1,toHero.z),0.,1.);
                    // Keep the opening tall around the head and feet, narrow at the sides.
                    float gap = length((vViewPosition.xy-toHero.xy*t)*vec2(1.12,.64));
                    // The preview camera sits four times closer than the Android
                    // follow camera; narrow the cut with it so near plants stay whole.
                    float reach = clamp(toHero.z/24.,.36,1.);
                    float cover = (1.-smoothstep(.88*reach,1.62*reach,gap))*smoothstep(-.16,.33,toHero.z-vViewPosition.z);
                    float dither = fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
                    // Fade blades that brush the lens instead of filling the view.
                    cover = max(cover, 1.-smoothstep(.45,1.3,vViewPosition.z));
                    if (dither < cover) discard;
                #endif
            `);
        if (quality.ultra) finishLeaves(shader);
    };
    function place(name, x, z, scale, angle, base = height(x, z)) {
        if (!instances.has(name)) instances.set(name, []);
        // Waterline fronds sit below the surface; their root shade would show
        // through the tidal flat as a dark smudge with no plant above it.
        if ((name === 'fronds' || name === 'fern' || name === 'groundcover' || name === 'flower')
            && !isWater(map.cell(x, z)?.[0])) {
            shadeRoots(x, z, scale);
        }
        transform.position.set(x * TILE, base, z * TILE);
        transform.rotation.y = angle;
        // Vines use the tree's transform, including the near/far transition.
        // Keep the trunk rooted on its existing obstacle. Vary only the profile.
        if (name === 'canopy' || name === 'lianas') {
            const shape = random(z+29,x+13)-.5;
            transform.scale.set(scale*(1-.33*shape),scale*(1+.58*shape),scale*(1-.16*shape));
            if (name === 'canopy') shadeCanopy(x,z,3.8*scale,.85);
        } else {
            transform.scale.setScalar(scale);
            if (name === 'rock' && scale > .24) {
                const seam = random(z+38,x-17);
                transform.scale.set(scale*(1.34-.45*seam), scale*(.67+seam), scale*.91);
            }
            if (name === 'southPalm') {
                // A coastal palm bends toward its crown in local X.
                const seed = (x*TILE*.27639 + z*TILE*.82719) % 1 - .5;
                const dx = 1.48 + 3.2*seed, dz = .166 + 1.2*seed;
                shadeCanopy(x+(dx*Math.cos(angle)+dz*Math.sin(angle))*scale/TILE,
                    z+(dz*Math.cos(angle)-dx*Math.sin(angle))*scale/TILE,3.64*scale,.67);
            } else if (name === 'bamboo') shadeCanopy(x,z,1.9*scale,.65);
            else if (name === 'rock' && scale>.24) shadeCanopy(x,z,1.59*scale,.86);
        }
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
        const forest = t === 9 || t === 11;
        const trail = t === 2 || t === 3 || t === 10;
        const ford = map.area === 'cove' && t === 8;
        const base = plant ? decoration(plant, t, r) : null;
        if (!bridge && !ford && !isWater(t) && base !== 'chest') {
            // Keep path centres and the tidal crossing free of tall grass.
            const edge = plant || rock;
            if (edge ? r > (forest ? .22 : .39) : !trail && t !== 4 && r < .12) {
                place('strandGrass', x + .37 * Math.cos(a), z + .37 * Math.sin(a),
                    (edge ? 1.18 : .58) + .57 * r, a);
            }
        }
        // On the reef the existing log itself becomes the deck.
        if (bridge && map.area !== 'reef') place('bridge', x, z, 1, 0, 0.29);
        if (plant) {
            const name = base === 'chest' ? 'southChest' : base === 'palm' ? 'southPalm' : base;
            const scale = base === 'fronds' ? .24 + .06*r
                : base === 'palm' ? 0.74 + 0.28 * r
                : base === 'bamboo' ? (forest ? 1.14 : .74) + .56 * r
                : forest && base === 'canopy' ? 1.13 + .48 * r : .88 + .39 * r;
            place(name, x, z, scale, a, Math.max(-0.27, y - 0.045));
            if (!isWater(t) && base !== 'chest') {
                const fern = forest && random(Math.floor(x/3), Math.floor(z/3)) > .32;
                place(fern ? 'fern' : r < .5 ? 'fronds' : 'flower',
                    x + .31 * Math.cos(a), z + .34 * Math.sin(a), fern ? .68 + .46*r : .73, a);
                place('groundcover', x, z, 1.3, a);
                if (forest && base === 'canopy' && r > .56 && !ford && !bridge) {
                    // Low rosettes at root level. Keep the centre of paths and
                    // the target tile of any item clear.
                    place('flower', x-.32*Math.sin(a), z+.32*Math.cos(a), .87+.34*r, a+1.6);
                }
                if (base === 'palm') place('fronds', x, z, .78 + .45*r, a);
                if (base === 'canopy' && !forest) place('fronds', x, z, .75 + .38*r, a);
                if (forest && base === 'canopy') {
                    place('fronds', x - .34*Math.cos(a), z - .34*Math.sin(a), 1.16 + r*.54, a);
                    place('fern', x+.33*Math.sin(a), z-.33*Math.cos(a), 1.55, a);
                    place('lianas', x, z, scale, a, y - .045);
                }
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
            // Smaller splinters share the same batch, tucked against
            // the parent stone. Keep the native walkable cells clear.
            if (r > .39 && !ford) {
                place('rock', x+.34*Math.cos(a), z+.34*Math.sin(a), .33+r*.36, a+1.4, y-.09);
                place('rock', x+.29*Math.cos(a+1), z+.29*Math.sin(a+1), .28+r*.16, a-.5, y-.06);
            }
            if (forest && r > .53) {
                // Deep roots behind the boulder, clustered bamboo along the sides.
                place('bamboo', x - .26, z + .18, .99 + r*.37, a);
            } else if (r > .41) place('fronds', x + .33, z - .27, .58 + r*.46, a);
        }
        if (quality.ultra && !isWater(t) && !bridge && !ford) {
            plantLush(place, random, { x, z, a, r, base, rock, forest,
                meadow: forest || t === 1, sand: t === 0, open: !plant && !rock, bare: id === -1 });
        }
        if (!ANDROID_GAME && id >= 0 && id !== 95) {
            const name = detailModels[id] ?? finds[id];
            if (!name) throw Error('Nincs modell: ' + id);
            const scale = itemScale(id);
            const angle = id === 18 ? 0.18 : id === 43 ? a + Math.PI : a;
            place(name, x, z, scale, angle, Math.max(y, 0.025));
        }
        if (!isWater(t) && !bridge && !ford && !rock && !plant && (forest || t === 1)) {
            // Soft clumps of grass around the edge of open meadow and forest
            // floor tiles. The tile centre stays clear for items and wildlife.
            for (let k = 0; k < (forest ? 2 : 3); k++) {
                const b = a + k * 2.4 + random(z + k, x) * 1.1, d = .3 + .17 * random(x + k, z - k);
                place('meadow', x + d * Math.cos(b), z + d * Math.sin(b),
                    (forest ? 1.18 : .92) + .57 * random(x - k, z + 3), b);
            }
        }
        if (!isWater(t) && !bridge && !ford && !rock && id === -1) {
            if (forest || t === 1) {
                // Vary the corner, keeping a clear centre for wildlife and dropped items.
                const dx = random(x + 2, z) > .5 ? .34 : -.34;
                const dz = random(x, z + 2) > .5 ? .34 : -.34;
                if (!forest || r > .26) place('groundcover', x + dx, z + dz, .57 + r*.68, a);
                place('tuft', x + dx, z + dz, .52 + r*.44, a);
                if (forest && r < .32) {
                    place('fronds', x-dx, z-dz, .54 + 1.52*r, a);
                } else if (r < (forest ? .79 : .32)) {
                    place('fern', x-dx, z-dz, forest ? .76 + r*.81 : .45, a);
                }
            } else if (t !== 4 && r < .54) {
                place('rock', x + 0.4, z + 0.35, 0.056 + 0.09 * r, a);
                place('rock', x + 0.34, z + 0.29, 0.041 + 0.07 * r, a + 1);
            } else if (t === 4 && r > .3) {
                // A tide line of wrack on beach tiles that touch the sea, turned along the shore.
                const sea = [[1, 0], [-1, 0], [0, 1], [0, -1]].find(([dx, dz]) => isWater(map.cell(x + dx, z + dz)?.[0]));
                if (sea) {
                    // The sand dips toward the water: rest the strip on the highest of
                    // its middle and two ends (one world unit each way) so none of it sinks.
                    const cx = x + .1 * sea[0], cz = z + .1 * sea[1], scale = 1 + .4 * r, reach = scale / TILE;
                    const base = Math.max(height(cx, cz), height(cx + reach * sea[1], cz - reach * sea[0]),
                        height(cx - reach * sea[1], cz + reach * sea[0]));
                    place('wrack', cx, cz, scale, Math.atan2(sea[0], sea[1]), base);
                }
            }
        }
    }

    // Keep distinct layers all the way to the distant treeline. The old
    // shadow zone stays local and low plants use folded silhouettes beyond it.
    const { ranges, detailTiles, casterTiles } = quality;
    const silhouettes = new Set(['canopy','southPalm','bamboo','flower','fronds','fern']);
    const swaying = ['fern', 'lianas', 'tuft', 'canopy', 'bamboo', 'flower', 'fronds', 'strandGrass', 'southPalm', 'meadow', ...lushNames];
    const vines = instances.has('lianas') ? hangingVines() : null;
    const grass = instances.has('meadow') ? meadow() : null;
    for (const [name, list] of instances) {
        const geometry = name === 'lianas' ? vines : name === 'meadow' ? grass
            : lushNames.includes(name) ? lushPlant(name)
            : name === 'wrack' ? wrack() : kit.getObjectByName(name)?.geometry;
        if (!geometry) throw Error('Hiányzó GLB: ' + name);
        let material = stillMat;
        if (isWeathered(name)) material = weathered;
        if (name === 'rock') material = stone;
        if (name === 'log' || name === 'giantLog') material = bark;
        const moves = swaying.includes(name);
        if (moves) {
            prepareFoliage(geometry, name);
            crownNormals(geometry, name);
            material = name === 'canopy' ? crownMat : plantMat;
        }
        if (animals.has(name)) material = coat.get(breathing, name);
        // Instances are generated row by row. Skip distant rows when the camera moves.
        const rows = new Uint32Array(size + 1);
        for (const item of list) rows[Math.round(item.z) + 1]++;
        for (let row = 1; row <= size; row++) rows[row] += rows[row - 1];
        const mesh = new T.InstancedMesh(geometry, material, list.length);
        if (!geometry.boundingSphere) geometry.computeBoundingSphere();
        mesh.castShadow = !['groundcover', 'tuft', 'fronds', 'strandGrass', 'lianas', 'meadow', 'wrack', 'turf', 'creeper', 'strew', 'monstera'].includes(name);
        if (moves && mesh.castShadow) mesh.customDepthMaterial = windDepth;
        mesh.receiveShadow = true;
        mesh.frustumCulled = false;
        mesh.name = name;
        root.add(mesh);
        let far;
        if (name === 'rock' || silhouettes.has(name)) {
            const reduced = name === 'rock' ? distantRock(geometry, .37) : distantPlant(name);
            far = new T.InstancedMesh(reduced, material, list.length);
            if (moves) {
                prepareFoliage(far.geometry, name);
                crownNormals(far.geometry, name);
            }
            far.frustumCulled = false;
            far.name = name + '-far';
            root.add(far);
        }
        // Detail receives the same light and wind as the core. Only the core
        // is rendered into the shadow map. Geometry lives with the shared kit.
        let middle, near;
        if (middleLimit && (name === 'canopy' || name === 'southPalm')) {
            const detail = treeDetail(name);
            const layer = (g, suffix) => {
                const batch = new T.InstancedMesh(g, material, list.length);
                batch.name = name + suffix;
                batch.receiveShadow = true;
                if (quality.ultra && suffix === '-branches') {
                    // Dappled light: the leaf sprays join the shadow of the crown.
                    batch.castShadow = true;
                    batch.customDepthMaterial = windDepth;
                }
                batch.frustumCulled = false;
                root.add(batch);
                return batch;
            };
            middle = layer(detail.middle, '-branches');
            near = layer(detail.near, '-leaves');
        }
        meshes.set(name, { mesh, far, middle, near, rows });
    }
    // Keep the island transforms resident. Upload just the active prefix, not
    // every allocated instance on the entire island, when the camera moves.
    function submit(mesh, count) {
        mesh.count = count;
        mesh.visible = count > 0;
        if (!count) return;
        const matrices = mesh.instanceMatrix;
        matrices.clearUpdateRanges();
        matrices.addUpdateRange(0, count * 16);
        matrices.needsUpdate = true;
    }
    const frustum = new T.Frustum(), projection = new T.Matrix4(), bounds = new T.Sphere();
    const previousRotation = new T.Quaternion(), previousPosition = new T.Vector3();
    const updateTerrain = terrainWindow(ground.geometry, size*3);
    const previousProjection = new T.Matrix4();
    let previous, hadCamera = false;
    function center(x, z, camera) {
        const key = Math.round(x) + size * Math.round(z);
        if (key === previous && !!camera === hadCamera && (!camera || (previousProjection.equals(camera.projectionMatrix)
            && previousPosition.distanceToSquared(camera.position) < cameraTravel*cameraTravel
            && previousRotation.angleTo(camera.quaternion) < cameraTurn))) return;
        if (camera) {
            previousProjection.copy(camera.projectionMatrix);
            previousPosition.copy(camera.position);
            previousRotation.copy(camera.quaternion);
            frustum.setFromProjectionMatrix(projection.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
        }
        previous = key;
        hadCamera = !!camera;
        // Bias the terrain strip toward the horizon, retaining ground behind
        // the camera for shadows and the transition to the overhead view.
        const side = size * 3 - 1;
        const row = Math.floor(z) * 3 + 1;
        const forward = camera ? -camera.matrixWorld.elements[10] : 0;
        const start = Math.max(0, row - Math.round(157 - 47 * forward));
        const end = Math.min(side, row + Math.round(157 + 47 * forward));
        updateTerrain(start, end, camera, frustum);
        for (const [name, list] of instances) {
            const { mesh, far, middle, near, rows } = meshes.get(name);
            const radius = ranges[name] ?? 20;
            // Keep the full canopy inside the nearby shadow zone. Outside,
            // keep every tree but use the existing reduced mesh sooner.
            const detailRadius = name === 'canopy' || name === 'southPalm' ? detailTiles.tree
                : name === 'bamboo' ? detailTiles.bamboo : silhouettes.has(name) ? detailTiles.low : 14;
            const first = rows[Math.max(0, Math.round(z - radius))];
            const last = rows[Math.min(size, Math.round(z + radius) + 1)];
            let count = 0, distant = 0, branches = 0, leaves = 0;
            for (let i = first; i < last; i++) {
                const item = list[i];
                const distance = (x - item.x) ** 2 + (z - item.z) ** 2;
                if (distance >= radius ** 2) continue;
                if (name === 'rock' && item.matrix.elements[5] < .24 && distance > 25) continue;
                if (name === 'rock' && item.matrix.elements[5] < .75 && distance > 100) continue;
                // Retain nearby shadow casters. Farther away only submit visible trees and
                // rocks, allowing for wind and small camera movements between refreshes.
                if (camera && (distance > casterTiles ** 2 || !mesh.castShadow)) {
                    bounds.copy(mesh.geometry.boundingSphere).applyMatrix4(item.matrix);
                    if (name === 'canopy' || name === 'southPalm') bounds.radius *= 1.65;
                    bounds.radius += 1.55 + .03 * bounds.center.distanceTo(camera.position);
                    if (!frustum.intersectsSphere(bounds)) continue;
                }
                // A pebble and a cliff share a model. Select the level by
                // projected size instead of rendering full cliffs at pebble scale.
                const lod = name === 'rock' ? Math.min(detailTiles.rock, 4*item.matrix.elements[5]) : detailRadius;
                if (far && distance > lod * lod) far.setMatrixAt(distant++, item.matrix);
                else {
                    mesh.setMatrixAt(count++, item.matrix);
                    if (!middle) continue;
                    // Camera-facing trees behind Robinson can fill more of the
                    // screen than a tree in front of him. Test the actual crown.
                    let range;
                    if (camera) {
                        bounds.copy(mesh.geometry.boundingSphere).applyMatrix4(item.matrix);
                        bounds.radius = bounds.radius * 1.65 + 1.8;
                        if (!frustum.intersectsSphere(bounds)) continue;
                        bounds.center.setFromMatrixPosition(item.matrix);
                        range = camera.position.distanceTo(bounds.center);
                        if (camera.aspect < 1) range *= portraitFactor;
                    } else {
                        // The desktop viewer centres on the hero without a frustum.
                        range = Math.sqrt(distance) * TILE + 11;
                    }
                    if (range < middleLimit) middle.setMatrixAt(branches++, item.matrix);
                    if (range < nearLimit) near.setMatrixAt(leaves++, item.matrix);
                }
            }
            submit(mesh, count);
            if (far) submit(far, distant);
            if (middle) submit(middle, branches);
            if (near) submit(near, leaves);
        }
    }
    function dispose() {
        vines?.dispose();
        grass?.dispose();
        meshes.forEach(({mesh, far, middle, near}) => {
            middle?.dispose();
            near?.dispose();
            mesh.dispose();
            far?.dispose();
            far?.geometry.dispose();
        });
        for (const mesh of [ground, sea]) {
            mesh.geometry.dispose();
            mesh.material.dispose();
        }
        breathing.dispose();
        stone.dispose();
        bark.dispose();
        windDepth.dispose();
        plantMat.dispose();
        crownMat.dispose();
        sprays.dispose();
        stillMat.dispose();
        coat.dispose();
        weathered.dispose();
        deck.dispose();
        field.dispose();
        surf.dispose();
        leaves.dispose();
    }
    return { root, ground, center, dispose, height, hearth, breathing, stillMat, coat, weathered, deck, bark, stone, focus };
}
