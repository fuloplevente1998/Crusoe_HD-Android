import * as T from 'three';
import { firePower } from './fire.js';
import { landscape, TILE, isWater, isRockDecor, noise, palette } from './landscape.js';
import { prepareFoliage, sway } from './foliage.js';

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
// Stage 5 ground contact: every placed item settles a touch into the terrain
// so nothing floats on slopes. Camp furniture and large terrain pieces
// (wreck, ship, boulder, giant log, broken raft) sit deeper; flat cloth and
// the hanging dried/smoked fish have raised model origins and need more.
// Animals and fish keep their own swim/walk height. Picking geometry and
// logical tiles are unchanged.
export function groundSettle(id) {
    if (animals.has(finds[id]) || [2, 40, 55, 56, 57, 58, 59].includes(id)) return 0;
    if (id === 124 || id === 127) return -0.12;
    if (id === 12 || id === 23 || id === 29) return -0.045;
    if ([18, 19, 21, 84, 93].includes(id)) return -0.06;
    if (campIds.has(id) || id === 94 || id === 138) return -0.035;
    return -0.018;
}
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
                // Second smaller leaf and occasional berry cluster.
                const tip2 = point(r - side*.11, y - .18, z - .06);
                triangle(a, tip2, point(r - side*.1, y - .06, z + .05), 0x4c8a34);
                if (i % 4 === 2) {
                    const b = point(r + .05, y - .16, z);
                    triangle(b, point(r + .11, y - .2, z + .04), point(r + .02, y - .26, z + .02), 0xc23b2e);
                    triangle(b, point(r - .02, y - .22, z - .04), point(r + .06, y - .28, z - .02), 0xe0563a);
                }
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

// Cluster neighbouring vertices of the painted GLB once per species. Only
// distant instances use the reduced mesh, never hero, items or picking surfaces.
function distantGeometry(source, spacing, name) {
    const tree = name === 'canopy' || name === 'southPalm';
    const { position, color } = source.attributes;
    const clusters = new Map(), points = [], colors = [], weights = [], triangles = [];
    const indices = new Uint32Array(position.count);
    for (let i = 0; i < position.count; i++) {
        const x = position.getX(i), y = position.getY(i), z = position.getZ(i);
        // A merged leaf and branch would let the wind move the distant trunk.
        const cell = [x, y, z].map(n => Math.round(n / spacing)).join(',');
        const key = tree && source.attributes.foliage.getW(i) > 0 ? cell + 'L' : cell;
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
    const faces = source.index?.array;
    for (let i = 0; i < (faces?.length ?? position.count); i += 3) {
        const a = indices[faces ? faces[i] : i], b = indices[faces ? faces[i+1] : i+1],
            c = indices[faces ? faces[i+2] : i+2];
        if (a !== b && b !== c && a !== c) triangles.push(a,b,c);
    }
    const geometry = new T.BufferGeometry();
    geometry.setAttribute('position', new T.Float32BufferAttribute(points, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
    geometry.setIndex(triangles);
    geometry.computeVertexNormals();
    return geometry;
}

export function scenery(map, kit, time, tone) {
    const { size, cells } = map;
    const { ground, sea, height, field, hearth, leaves, shadeRoots } = landscape(map, time, tone);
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
        shader.uniforms.hearth = { value: hearth };
        shader.uniforms.firePower = firePower;
        shader.vertexShader = 'uniform vec2 hearth; varying float firelight; varying vec3 grainPoint; varying vec3 grainNormal;\n' +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            grainPoint=position;
            grainNormal=normal;
            vec4 local = vec4(position,1.);
            #ifdef USE_INSTANCING
                local = instanceMatrix * local;
            #endif
            vec2 delta = (modelMatrix*local).xz - hearth;
            float d2 = dot(delta,delta) + position.y*position.y;
            firelight = max(0.,1.-d2/22.) / (1.+2.5*d2);`);
        shader.fragmentShader = 'uniform float firePower; varying float firelight; varying vec3 grainPoint; varying vec3 grainNormal;\n' +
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
            // Camp finish (stage 3): straw streaks on warm brown thatch above
            // head height, stitched patch seams on canvas, sand dust and a
            // contact shadow at the base so placed furniture sits on the
            // ground instead of floating. All detail fades with distance.
            float thatch=smoothstep(1.05,1.45,grainPoint.y)
                *smoothstep(.18,.34,diffuseColor.r)*smoothstep(.62,.4,diffuseColor.g);
            float straw=sin(83.*p.x+29.*weather+7.*stripe);
            diffuseColor.rgb*=1.+thatch*closeUp*(.13*straw-.07);
            diffuseColor.rgb+=vec3(.05,.035,.01)*thatch*closeUp*smoothstep(.4,.9,straw);
            float seam=cloth*closeUp*(smoothstep(.92,.99,sin(p.x*21.+weather*3.))
                +smoothstep(.92,.99,sin(p.y*17.-weather*2.)));
            diffuseColor.rgb*=1.-.16*min(seam,1.);
            float base=1.-smoothstep(.02,.34,grainPoint.y);
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.62,.52,.38)*(.7+.5*weather),.34*base*closeUp);
            diffuseColor.rgb*=1.-.38*base*base;
            // Item finish (stage 5): one worn, handmade surface for every
            // item, new expedition gear and terrain pieces included. Upward
            // faces are sun-bleached, steep faces carry scuffed edges and
            // undersides stay in shade, so all 144 items share one light.
            float up=clamp(normalize(grainNormal).y,-1.,1.);
            float bleach=smoothstep(.35,.95,up)*closeUp;
            diffuseColor.rgb=mix(diffuseColor.rgb,
                diffuseColor.rgb*vec3(1.14,1.1,1.)+vec3(.035,.03,.018),.55*bleach);
            float scuff=(1.-abs(up))*closeUp*smoothstep(.55,.9,fleck);
            diffuseColor.rgb*=1.-.14*scuff;
            diffuseColor.rgb*=1.-.18*smoothstep(-.2,-.9,up);
            totalEmissiveRadiance += vec3(1.,.285,.036)*firelight*firePower*(.36+diffuseColor.rgb);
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
            float moss=(1.-limestone*.73)*(1.-smoothstep(.15,.26,localPos.y+mottling+grain*.07));
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.113,.184,.023)*(.52+grain*.73),.88*moss);
            // Sand dust and contact shade where the boulder meets the ground.
            float foot=1.-smoothstep(-.1,.22,localPos.y);
            diffuseColor.rgb=mix(diffuseColor.rgb,vec3(.58,.49,.36)*(.65+grain*.5),.3*foot);
            diffuseColor.rgb*=1.-.3*foot*foot;
            `,
            );
    };
    if (ANDROID_GAME) plantMat.defines = { FOLLOW_ISLAND: 1 };
    const windDepth = new T.MeshDepthMaterial({ depthPacking: T.RGBADepthPacking });
    windDepth.onBeforeCompile = shader => sway(shader, time);
    plantMat.onBeforeCompile = (shader) => {
        sway(shader, time);
        shader.vertexShader = 'varying vec3 leaf; varying float blade;\n' +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            leaf = position;
            blade = foliage.w;
            float hue = sin(dot(instanceMatrix[3].xz, vec2(3.21,1.27)));
            // Keep the flowers and the bark distinct from the cool inner leaves.
            vec3 tint = mix(vec3(.32,.54,.73), vec3(1.64,1.29,.79),foliage.z);
            tint *= 1. + vec3(.32,.095,-.16)*hue;
            vColor.rgb *= mix(vec3(.87,.86,.84),tint,blade);`);
        shader.uniforms.focus = { value: focus };
        shader.uniforms.leaves = { value: leaves };
        shader.fragmentShader = 'uniform vec3 focus; uniform sampler2D leaves; uniform float seconds; varying vec3 leaf; varying float blade;\n' +
            shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
                // Project the overlapping leaf marks in model space so they move with each crown.
                vec2 patchUV = (leaf.xz + leaf.y*vec2(.48,-.64))*.46;
                vec2 paint = texture2D(leaves,patchUV).rg;
                float light = .81 + .86*paint.r - .19*paint.g;
                float grain = cos(leaf.x*19.-leaf.z*14.+sin(leaf.y*4.));
                diffuseColor.rgb *= mix(1.+.11*grain,light,blade);
                // Filtered sunlight: a second, slowly drifting leaf layer breaks
                // the light into warm flecks, strongest on exposed blade tips.
                vec2 fleckUV = patchUV*1.7 + vec2(seconds*.008,seconds*.005);
                float fleck = texture2D(leaves,fleckUV).r;
                float dapple = smoothstep(.58,.92,fleck)*blade;
                diffuseColor.rgb += vec3(.16,.13,.05)*dapple;
                diffuseColor.rgb *= 1. - .10*blade*(1.-smoothstep(.2,.55,fleck));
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
        if (name === 'fronds' || name === 'fern' || name === 'groundcover' || name === 'flower') {
            shadeRoots(x, z, scale);
        }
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
            const scale = base === 'palm' ? 0.74 + 0.28 * r
                : base === 'bamboo' ? (forest ? 1.14 : .74) + .56 * r
                : forest && base === 'canopy' ? 1.13 + .48 * r : .88 + .39 * r;
            place(name, x, z, scale, a, Math.max(-0.27, y - 0.045));
            if (!isWater(t) && base !== 'chest') {
                const fern = forest && random(Math.floor(x/3), Math.floor(z/3)) > .32;
                place(fern ? 'fern' : r < .5 ? 'fronds' : 'flower',
                    x + .31 * Math.cos(a), z + .34 * Math.sin(a), fern ? .68 + .46*r : .73, a);
                place('groundcover', x, z, 1.3, a);
                if (base === 'palm') place('fronds', x, z, 0.94, a);
                if (forest && base === 'canopy') {
                    place('fronds', x - .24*Math.cos(a), z - .24*Math.sin(a), .96 + r*.43, a);
                    place('lianas', x, z, scale, a, y - .045);
                    // Dense understory: a second fern and groundcover ring so
                    // the forest floor reads layered, centre kept walkable.
                    place('fern', x + .38*Math.sin(a), z - .38*Math.cos(a), .5 + r*.4, a + 2.1);
                    place('groundcover', x - .36*Math.sin(a), z + .36*Math.cos(a), .9 + r*.5, a + 1.2);
                    if (r > .62) place('flower', x + .3*Math.cos(a + 1), z + .3*Math.sin(a + 1), .62, a);
                }
                if (base === 'bamboo' && r > .45) {
                    // Bamboo grows in clumps: a smaller companion culm cluster.
                    place('bamboo', x + .34*Math.cos(a), z + .34*Math.sin(a), scale*.62, a + 1.7, Math.max(-0.27, y - 0.045));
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
            if (forest && r > .53) {
                // Deep roots behind the boulder, clustered bamboo along the sides.
                place('bamboo', x - .26, z + .18, .99 + r*.37, a);
            } else if (r > .41) place('fronds', x + .33, z - .27, .58 + r*.46, a);
        }
        if (!ANDROID_GAME && id >= 0 && id !== 95) {
            const name = detailModels[id] ?? finds[id];
            if (!name) throw Error('Nincs modell: ' + id);
            const scale = itemScale(id);
            const angle = id === 18 ? 0.18 : id === 43 ? a + Math.PI : a;
            place(name, x, z, scale, angle, Math.max(y, 0.025) + groundSettle(id));
        }
        if (!isWater(t) && !bridge && !ford && !rock && id === -1) {
            if (forest || t === 1) {
                // Vary the corner, keeping a clear centre for wildlife and dropped items.
                const dx = random(x + 2, z) > .5 ? .34 : -.34;
                const dz = random(x, z + 2) > .5 ? .34 : -.34;
                if (!forest || r > .26) place('groundcover', x + dx, z + dz, .57 + r*.68, a);
                place('tuft', x + dx, z + dz, .52 + r*.44, a);
                if (r < (forest ? .59 : .28)) place('fern', x - dx, z - dz, forest ? .45 + r*.61 : .45, a);
            } else if (t !== 4 && r < .54) {
                place('rock', x + 0.4, z + 0.35, 0.056 + 0.09 * r, a);
                place('rock', x + 0.34, z + 0.29, 0.041 + 0.07 * r, a + 1);
            }
        }
    }

    const ranges = { tuft: 10, flower: 10, groundcover: 6, fronds: 7, fern: 8, rock: 48,
        canopy: 52, lianas: 9, southPalm: 52, strandGrass: 7, bamboo: 24 };
    const spacing = { rock: .21, canopy: .36, southPalm: .26, bamboo: .16 };
    const swaying = ['fern', 'lianas', 'tuft', 'canopy', 'bamboo', 'flower', 'fronds', 'strandGrass', 'southPalm'];
    const vines = instances.has('lianas') ? hangingVines() : null;
    for (const [name, list] of instances) {
        const geometry = name === 'lianas' ? vines : kit.getObjectByName(name)?.geometry;
        if (!geometry) throw Error('Hiányzó GLB: ' + name);
        let material = stillMat;
        if (isWeathered(name)) material = weathered;
        if (name === 'rock') material = stone;
        if (name === 'log' || name === 'giantLog') material = bark;
        if (swaying.includes(name)) {
            prepareFoliage(geometry, name);
            material = plantMat;
        }
        if (animals.has(name)) material = breathing;
        // Instances are generated row by row. Skip distant rows when the camera moves.
        const rows = new Uint32Array(size + 1);
        for (const item of list) rows[Math.round(item.z) + 1]++;
        for (let row = 1; row <= size; row++) rows[row] += rows[row - 1];
        const mesh = new T.InstancedMesh(geometry, material, list.length);
        if (!geometry.boundingSphere) geometry.computeBoundingSphere();
        mesh.castShadow = !['groundcover', 'tuft', 'fronds', 'strandGrass', 'lianas'].includes(name);
        if (material === plantMat && mesh.castShadow) mesh.customDepthMaterial = windDepth;
        mesh.receiveShadow = true;
        mesh.frustumCulled = false;
        mesh.name = name;
        root.add(mesh);
        let far;
        if (spacing[name]) {
            far = new T.InstancedMesh(distantGeometry(geometry, spacing[name], name), material, list.length);
            if (material === plantMat) prepareFoliage(far.geometry, name);
            far.frustumCulled = false;
            far.name = name + '-far';
            root.add(far);
        }
        meshes.set(name, { mesh, far, rows });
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
    let previous, previousAspect;
    function center(x, z, camera) {
        const key = Math.round(x) + size * Math.round(z);
        if (key === previous && (!camera || (camera.aspect === previousAspect
            && previousPosition.distanceToSquared(camera.position) < 1
            && previousRotation.angleTo(camera.quaternion) < .024))) return;
        if (camera) {
            previousAspect = camera.aspect;
            previousPosition.copy(camera.position);
            previousRotation.copy(camera.quaternion);
            frustum.setFromProjectionMatrix(projection.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
        }
        previous = key;
        // Bias the terrain strip toward the horizon, retaining ground behind
        // the camera for shadows and the transition to the overhead view.
        const side = size * 3 - 1;
        const row = Math.floor(z) * 3 + 1;
        const forward = camera ? -camera.matrixWorld.elements[10] : 0;
        const start = Math.max(0, row - Math.round(134 - 40 * forward));
        const end = Math.min(side, row + Math.round(134 + 40 * forward));
        ground.geometry.setDrawRange(start * side * 6, (end - start) * side * 6);
        for (const [name, list] of instances) {
            const { mesh, far, rows } = meshes.get(name);
            const radius = ranges[name] ?? 20;
            // Keep the full canopy inside the nearby shadow zone. Outside,
            // keep every tree but use the existing reduced mesh sooner.
            const detailRadius = name === 'canopy' || name === 'southPalm' ? 9 : 14;
            const first = rows[Math.max(0, Math.round(z - radius))];
            const last = rows[Math.min(size, Math.round(z + radius) + 1)];
            let count = 0, distant = 0;
            for (let i = first; i < last; i++) {
                const item = list[i];
                const distance = (x - item.x) ** 2 + (z - item.z) ** 2;
                if (distance >= radius ** 2) continue;
                if (name === 'rock' && item.matrix.elements[5] < .24 && distance > 25) continue;
                // Retain nearby shadow casters. Farther away only submit visible trees and
                // rocks, allowing for wind and small camera movements between refreshes.
                if (camera && distance > 81) {
                    bounds.copy(mesh.geometry.boundingSphere).applyMatrix4(item.matrix);
                    bounds.radius += 2 + .03 * bounds.center.distanceTo(camera.position);
                    if (!frustum.intersectsSphere(bounds)) continue;
                }
                if (far && distance > detailRadius * detailRadius) far.setMatrixAt(distant++, item.matrix);
                else mesh.setMatrixAt(count++, item.matrix);
            }
            submit(mesh, count);
            if (far) submit(far, distant);
        }
    }
    function dispose() {
        vines?.dispose();
        meshes.forEach(({mesh, far}) => {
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
        stillMat.dispose();
        weathered.dispose();
        field.dispose();
        leaves.dispose();
    }
    return { root, ground, center, dispose, height, hearth, breathing, stillMat, weathered, bark, stone, focus };
}
