import { cameraTravel, terrainWindow } from './terrain-window.js';
import { rounds, share } from './rounds.js';
import * as T from 'three';
import { firePower } from './fire.js';
import { coats } from './coat.js';
import { landscape, TILE, isWater, isRockDecor, noise, palette } from './landscape.js';
import { crownTexture, prepareFoliage, reachOf, sway } from './foliage.js';
import { cutLeaves, cutShadow, paintLeaf, readLeaf } from './leaf-cards.js';
import { leafSheet } from './leaf-paint.js';
import { farPlants, horizonPlants, isTree, plantNames, plantShape } from './plant-shapes.js';
import './trees.js';
import './wild-trees.js';
import { biomeAt, biomes, regionAt, treeIn } from './biomes.js';
import { boulder, lean, mossAt, stoneSurface } from './boulder.js';
import { stoneRelief } from './stone-paint.js';
import { barkPaint, contactPaint, crafted, craftLight, craftPaint, craftVertex } from './craft.js';
import { wrack } from './structures.js';
import { quality } from './quality.js';
import { plantLush } from './lush.js';
import { barren } from './soils.js';
import { plantBarren, plantShade, plantSwamp, wildKind } from './wilds.js';
import { finishLeaves } from './surface.js';
import { beastShape } from './beasts.js';
import { itemShape } from './items.js';
import { roughAt, unitPixels } from './detail.js';
import { levelsAt, slackAt, markLevel, swapLevels } from './levels.js';
import { mistHides } from './mist.js';
import { aboveGrass, findScale } from './pickups.js';
import { castFirst, nearOrder, order, withShade } from './draw-order.js';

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
    // The second wave, from items-nova.js; 178 is 161 roasted (cooked.js).
    161: 'blindFish', 162: 'saltBowl', 164: 'saltedFish', 165: 'saltedMeat', 166: 'honey', 167: 'wax', 168: 'honeyTea', 169: 'goatCheese', 170: 'guano',
    171: 'carvedBird', 172: 'carvedGoat', 173: 'carvedShip', 174: 'starChart', 175: 'seafoodPot', 176: 'mushroomOmelette', 177: 'snakeStew',
    163: 'saltPan', // From salt-pan.js; what has dried in it comes on top (expansion.js).
};

export const campIds = new Set([9, 10, 15, 16, 34, 50, 60, 82, 85, 87, 88, 117, 129, 130, 131, 132, 133, 137, 140, 142, 143, 163]);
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

// A pebble fades out where a unit of it is this many pixels.
const speckled = 4;
// Numbers kept of every plant and stone (see center).
const SPOT = 11;
// Tiles along the side of a block of plants.
const BLOCK = 12;

// Plants that are harvested where they grow stand higher than the finds around
// them (items-grown.js). They are seen from afar, but still ringed as finds.
export const growing = new Set([6, 7, 38]);
export const seenAfar = id => isLandmark(id) || id === 6 || id === 38;
// Beside Robinson everything has the proportions of the 2D view: he can walk
// into the tent and the hut, and the logs reach to his chest.
// The hut stands almost straight: its walls reach over the tiles beside it (HutWalls.java), on every map alike.
export const HUT = 10, hutTurn = (x, z) => Math.sin(z * 180 + x) * .2;
export function itemScale(id) {
    if (campIds.has(id) || growing.has(id) || id === 94 || id === 138) {
        return { 9: 1.35, 10: 1.35, 137: 1.35, 15: 1.15, 85: 1.15, 16: 1.25, 129: 1.3, 130: 1.3, 131: 1.2 }[id] ?? 1;
    }
    return (({ 11: 1.6, 21: 1.71, 54: 1.54, 93: 2.85, 98: 1.8, 39: 1.75, 20: 1.65, 35: 1.4, 41: 1.55, 47: 1.45, 49: 1.5,
        120: 1.1, 121: 1.1, 122: 1.1, 123: 1.1, 124: 1.1, 125: 1.1,
        126: 1.1, 127: 1.1, 128: 1.1, 134: 1.0, 135: 1.1, 136: 1.1,
        139: 1.2, 141: 1.1 })[id] ?? 1.18) * findScale(id);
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

// Soften an opening with multisample coverage instead of hard dots.
const openUp = `diffuseColor.a = clamp(1.04-cover+.3*(dither-.5)*step(.004,cover),0.,1.);
                    if (diffuseColor.a < .06) discard;`;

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

// `sky` holds the daylight direction and phase uniforms for the water (daylight.js).
export function scenery(map, kit, time, tone, sky) {
    const { size, cells } = map;
    // The chips of boulders and cliffs, painted on first use.
    let chips;
    // `clearing` thins the plants around Robinson while he looks for a place (placing.js).
    // `sight` is what he plays at (field.js): trees well before it open up, w of 1 is all the way, 0 until he plays.
    const focus = new T.Vector3(), clearing = { value: 0 }, sight = { value: new T.Vector4(0, 0, 0, 0) };
    // Pixels to a world unit at distance 1. Without a camera every plant is near.
    const unit = { value: 1e6 };
    const tall = (x, z) => {
        const [t, plant] = map.cell(x, z) ?? [];
        const kind = plant ? decoration(plant, t, random(x, z)) : null;
        return kind === 'canopy' || kind === 'palm' || kind === 'bamboo' || kind === 'chest' || kind === 'log' || kind === 'rock';
    };
    const { ground, sea, height, field, surf, bogs, hearth, leaves, shadeRoots, shadeCanopy } = landscape(map, time, tone, focus, tall, sky, () => chips ??= stoneRelief());
    const root = new T.Group();
    root.add(ground, sea);
    const instances = new Map();
    const transform = new T.Object3D();
    const meshes = new Map();
    const plantMat = new T.MeshLambertMaterial({ vertexColors: true, side: T.DoubleSide });
    const stillMat = plantMat.clone();
    const weathered = stillMat.clone();
    // `paint` tells the native engine which pattern it is (native.js); copies keep it.
    weathered.userData = { paint: 1 };
    weathered.onBeforeCompile = shader => {
        shader.uniforms.hearth = { value: hearth };
        shader.uniforms.firePower = firePower;
        shader.vertexShader = craftVertex.head + 'uniform vec2 hearth; varying float firelight; varying vec3 grainPoint;\n' +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            ${craftVertex.body}
            grainPoint=position;
            vec4 local = vec4(position,1.);
            #ifdef USE_INSTANCING
                local = instanceMatrix * local;
            #endif
            vec2 delta = (modelMatrix*local).xz - hearth;
            float d2 = dot(delta,delta) + position.y*position.y;
            firelight = max(0.,1.-d2/22.) / (1.+2.5*d2);`);
        shader.fragmentShader = 'uniform float firePower; varying float firelight; varying vec3 grainPoint, part; flat varying float kind;\n' +
            noise + shader.fragmentShader.replace(
            '#include <color_fragment>', `#include <color_fragment>
            ${craftPaint}
            ${contactPaint}
            totalEmissiveRadiance += vec3(1.,.285,.036)*firelight*firePower*(.36+diffuseColor.rgb);
            `);
        craftLight(shader);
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
    // Small finds and wildlife, never hidden by the grass on their tile.
    // Huts, tents and tall growth between the camera and Robinson open up around him.
    const standing = weathered.clone();
    standing.alphaToCoverage = true;
    standing.onBeforeCompile = shader => {
        weathered.onBeforeCompile(shader);
        shader.uniforms.focus = { value: focus };
        shader.fragmentShader = 'uniform vec3 focus;\n' + shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
            {
                vec3 toHero = -(viewMatrix * vec4(focus,1.)).xyz;
                float gap = length((vViewPosition.xy-toHero.xy*vViewPosition.z/max(.1,toHero.z))*vec2(1.12,.68));
                float cover = (1.-smoothstep(.8,1.45,gap))*smoothstep(.45,1.1,toHero.z-vViewPosition.z);
                cover = max(cover, 1.-smoothstep(1.2,3.2,vViewPosition.z));
                float dither = fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
                ${openUp}
            }`);
    };
    const lying = aboveGrass(weathered.clone());
    lying.onBeforeCompile = weathered.onBeforeCompile;
    const prowling = aboveGrass(stillMat.clone());
    prowling.onBeforeCompile = stillMat.onBeforeCompile;
    const breathing = stillMat.clone();
    breathing.userData = { breathes: true };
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
    bark.userData = { paint: 5 };
    bark.onBeforeCompile = (shader) => {
        shader.vertexShader = 'varying vec3 woodPos;\n' + shader.vertexShader.replace(
            '#include <begin_vertex>', '#include <begin_vertex>\nwoodPos=position;');
        shader.fragmentShader = 'varying vec3 woodPos;\n' + noise + shader.fragmentShader.replace(
            '#include <color_fragment>', `#include <color_fragment>
${barkPaint}`);
    };
    const stone = stillMat.clone();
    stone.userData = { paint: 4 };
    // Boulders are closed: let the far side cast the shadow, or the round
    // face toward the sun shadows itself in thin stripes.
    stone.side = T.FrontSide;
    stone.shadowSide = T.BackSide;
    stone.alphaToCoverage = true;
    stone.onBeforeCompile = shader => {
        stoneSurface(shader, palette(map.area).stone, chips ??= stoneRelief());
        swapLevels(shader, unit);
        // A boulder between the camera and Robinson opens up around him.
        shader.uniforms.focus = { value: focus };
        shader.fragmentShader = 'uniform vec3 focus;\n' + shader.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
            {
                vec3 toHero = -(viewMatrix * vec4(focus,1.)).xyz;
                float gap = length((vViewPosition.xy-toHero.xy*vViewPosition.z/max(.1,toHero.z))*vec2(1.12,.72));
                float cover = (1.-smoothstep(.75,1.35,gap))*smoothstep(.35,.9,toHero.z-vViewPosition.z);
                cover = max(cover, 1.-smoothstep(1.2,2.8,vViewPosition.z));
                float dither = fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
                ${openUp}
            }`);
    };
    // Both cameras follow the castaway, so both keep a sightline through foliage.
    plantMat.defines = { FOLLOW_ISLAND: 1 };
    const crownMat = plantMat.clone();
    // Smooth leaf outlines come from multisample coverage, not from blending.
    plantMat.alphaToCoverage = crownMat.alphaToCoverage = true;
    crownMat.defines = { ...plantMat.defines, BROADLEAF: 1 };
    const sprays = crownTexture();
    // Painted on first use: the maps are also built where nothing is drawn.
    let sheet;
    const leafPicture = () => sheet ??= leafSheet();
    const windDepth = new T.MeshDepthMaterial({ depthPacking: T.RGBADepthPacking });
    windDepth.onBeforeCompile = shader => {
        sway(shader, time, focus);
        cutShadow(shader, leafPicture());
    };
    plantMat.onBeforeCompile = crownMat.onBeforeCompile = function (shader) {
        sway(shader, time, focus);
        shader.uniforms.sunDirection = sky?.direction ?? { value: new T.Vector3(0,1,0) };
        shader.uniforms.phase = sky?.phase ?? { value: new T.Vector3(1,1,0) };
        shader.vertexShader = `varying vec3 leaf; varying float blade;
            uniform vec3 sunDirection, phase;\n` +
            shader.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
            leaf = transformed;
            blade = foliage.w;
            float hue = sin(dot(instanceMatrix[3].xz, vec2(3.21,1.27)));
            #ifdef BROADLEAF
                // Keep sunlit broadleaf crowns jade even in the warmest colour variant.
                vec3 tint = mix(vec3(.48,.79,1.34), vec3(.87,1.08,1.02), foliage.z);
                tint *= 1. + vec3(.38,.17,-.28)*hue;
            #else
                // Keep the flowers and the bark distinct from the cool inner leaves.
                vec3 tint = mix(vec3(.14,.46,.88), vec3(1.34,1.45,.90),foliage.z);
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
        shader.uniforms.clearing = clearing;
        shader.uniforms.sight = sight;
        shader.uniforms.leaves = { value: this === crownMat ? sprays : leaves };
        shader.fragmentShader = 'uniform vec3 focus; uniform float clearing; uniform vec4 sight; uniform sampler2D leaves; varying vec3 leaf; varying float blade;\n' +
            shader.fragmentShader.replace('#include <normal_fragment_begin>', `#include <normal_fragment_begin>
                // Card normals (plant-shapes.js) already face out of the plant on both sides of a leaf.
                normal = mix(normal, normalize(vNormal), vCard.z);`)
            .replace('#include <color_fragment>', `#include <color_fragment>
                ${readLeaf}
                // Bark is painted in model space, so it moves with each trunk.
                float depthFade = smoothstep(18., 61., vViewPosition.z);
                #ifdef BROADLEAF
                    // Stretch the leaf paint into longitudinal bark ridges.
                    float ridge = leaf.x + .73*leaf.z + .033*sin(leaf.y*4.+leaf.z*7.);
                    vec2 paint = texture2D(leaves,vec2(ridge*1.76,leaf.y*.21)).rg;
                    float furrow = sin(39.*ridge+4.*paint.r);
                    float ridges = smoothstep(.34,.95,furrow)-smoothstep(.51,.91,-furrow);
                    vec3 bark = plain*(.68 + .86*paint.r + .27*paint.g
                        + .31*ridges*(1.-smoothstep(.02,.08,fwidth(ridge))));
                    float moss = (1.-smoothstep(.0,.7,leaf.y))*smoothstep(.40,.72,paint.r);
                    diffuseColor.rgb = mix(mix(bark,vec3(.080,.135,.045),.45*moss),plain,depthFade);
                #else
                    vec2 paint = texture2D(leaves,(leaf.xz + leaf.y*vec2(.48,-.64))*.46).rg;
                    float grain = cos(leaf.x*19.-leaf.z*14.+sin(leaf.y*4.));
                    diffuseColor.rgb *= .96 + (.16*grain+.31*(paint.r-.22))*(1.-depthFade);
                #endif
                ${paintLeaf}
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
                    cover = max(cover, .84*clearing*(1.-smoothstep(3.4,5.2,gap))*smoothstep(-4.2,-2.4,toHero.z-vViewPosition.z));
                    if (sight.w > 0.) {
                        vec3 toAim = -(viewMatrix * vec4(sight.xyz,1.)).xyz;
                        float aside = length(vViewPosition.xy-toAim.xy*vViewPosition.z/max(.1,toAim.z));
                        // The palm itself reaches a little over three metres from its heart.
                        cover = max(cover, .94*sight.w*(1.-smoothstep(1.7,3.1,aside))*smoothstep(3.2,4.4,toAim.z-vViewPosition.z));
                    }
                    float dither = fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
                    // Fade blades that brush the lens instead of filling the view.
                    cover = max(cover, 1.-smoothstep(1.4,4.6,vViewPosition.z));
                    ${openUp}
                #endif
            `);
        cutLeaves(shader, leafPicture());
        swapLevels(shader, unit);
        if (quality.ultra) finishLeaves(shader);
    };
    function place(name, x, z, scale, angle, base = height(x, z)) {
        const terrain = map.cell(x, z)?.[0], biome = biomeAt(map.area, x, z, terrain);
        // The obstacle comes from the shared map, the species from the region.
        if (name === 'canopy') name = treeIn(biome, random(x * 3 + 7, z * 5 + 1));
        else if (!isWater(terrain)) name = biome.low?.[name] ?? name;
        if (!instances.has(name)) instances.set(name, []);
        // Waterline fronds sit below the surface; their root shade would show
        // through the tidal flat as a dark smudge with no plant above it.
        if ((name === 'fronds' || name === 'fern' || name === 'groundcover' || name === 'flower')
            && !isWater(terrain)) {
            shadeRoots(x, z, scale);
        }
        transform.position.set(x * TILE, base, z * TILE);
        transform.rotation.y = angle;
        transform.scale.setScalar(scale);
        if (isTree(name)) shadeCanopy(x,z,2.9*scale,.8);
        else {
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
        if (name === 'rock' && scale > .24) lean(transform.matrix, mossAt(map, x, z));
        instances.get(name).push({ x, z, reach: reachOf(x * TILE, z * TILE, isTree(name) || name === 'southPalm'), matrix: transform.matrix.clone() });
    }
    // The heart of the crown of the palm on a tile, and its scale (see `place`).
    function crown(x, z, out) {
        const r = random(x, z), angle = r * Math.PI * 2, scale = .74 + .28 * r;
        const seed = (x*TILE*.27639 + z*TILE*.82719) % 1 - .5, dx = 1.48 + 3.2*seed, dz = .166 + 1.2*seed;
        out.set(x * TILE + (dx*Math.cos(angle) + dz*Math.sin(angle)) * scale,
            Math.max(-.27, height(x, z) - .045) + (5.02 + 2.1*seed) * scale,
            z * TILE + (dz*Math.cos(angle) - dx*Math.sin(angle)) * scale);
        return scale;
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
        const biome = biomeAt(map.area, x, z, t);
        let base = plant ? decoration(plant, t, r) : null;
        // Wild bamboo wants a wet forest. Elsewhere another tree takes its tile.
        if (base === 'bamboo' && plant !== 35 && !biome.wet) base = 'canopy';
        if (!bridge && !ford && !isWater(t) && base !== 'chest') {
            // Keep path centres and the tidal crossing free of tall grass.
            const edge = plant || rock;
            if (barren(t)) plantBarren(place, random, { x, z, a, r, t, blocked: !!edge, bare: id === -1 });
            else if (edge && r > (forest ? .22 : .39)) {
                place('strandGrass', x + .37 * Math.cos(a), z + .37 * Math.sin(a),
                    1.18 + .57 * r, a);
            }
        }
        // On the reef the existing log itself becomes the deck.
        if (bridge && map.area !== 'reef') place('bridge', x, z, 1, 0, 0.29);
        const region = map.area === 'island' && plant && plant !== 18 && plant !== 35 && regionAt(map.area, x, z);
        const wild = region && wildKind(map.cell, region === biomes.swamp ? 'swamp' : region === biomes.highland ? 'highland' : '', base, { x, z, t, chance: random(x * 3 + 7, z * 5 + 1) });
        if (wild) place(wild, x, z, wild === 'thorn' ? 1.25 + .5 * r : wild === 'snag' ? .72 + .4 * r : .86 + .34 * r, a, Math.max(-.27, y - .045));
        if (plant) {
            const name = base === 'chest' ? 'southChest' : base === 'palm' ? 'southPalm' : base;
            const scale = base === 'fronds' ? .24 + .06*r
                : base === 'palm' ? 0.74 + 0.28 * r
                : base === 'bamboo' ? (forest ? 1.14 : .74) + .56 * r
                : forest && base === 'canopy' ? 1.04 + .44 * r : .82 + .36 * r;
            if (!wild) place(name, x, z, scale, a, Math.max(-0.27, y - 0.045));
            if (!isWater(t) && base !== 'chest' && !barren(t)) {
                const fern = forest && random(Math.floor(x/3), Math.floor(z/3)) > .32;
                place(fern ? 'fern' : r < .5 ? 'fronds' : 'flower',
                    x + .31 * Math.cos(a), z + .34 * Math.sin(a), fern ? .68 + .46*r : .73, a);
                place('groundcover', x, z, 1.3, a);
                if (forest && base === 'canopy' && r > .56 && !ford && !bridge) {
                    // Low rosettes at root level. Keep the centre of paths and
                    // the target tile of any item clear.
                    place('flower', x-.32*Math.sin(a), z+.32*Math.cos(a), .87+.34*r, a+1.6);
                }
                if (base === 'palm' && !wild) {
                    place('fronds', x, z, .78 + .45*r, a);
                    const { beside } = biome;
                    if (beside && r < beside[1]) place(beside[0], x - .05 * Math.cos(a), z + .05 * Math.sin(a), .92 + .45 * r, a);
                }
                if (base === 'canopy' && !forest) place('fronds', x, z, .75 + .38*r, a);
                if (forest && base === 'canopy') {
                    place('fronds', x - .34*Math.cos(a), z - .34*Math.sin(a), 1.16 + r*.54, a);
                    place('fern', x+.33*Math.sin(a), z-.33*Math.cos(a), 1.55, a);
                }
            }
        }
        if (rock && !isWater(t)) {
            place('rock', x, z, 0.88 + r * (t === 7 ? 1.36 : 0.73), a, y - 0.08);
            for (let j = 0; j < (barren(t) ? 0 : 4); j++) {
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
            if (forest && biome.wet && r > .53) {
                // Deep roots behind the boulder, clustered bamboo along the sides.
                place('bamboo', x - .26, z + .18, .99 + r*.37, a);
            } else if (r > .41 && !barren(t)) place('fronds', x + .33, z - .27, .58 + r*.46, a);
        }
        if (quality.lush && !isWater(t) && !bridge && !ford) {
            plantLush(place, random, { x, z, a, r, base, rock, forest,
                meadow: forest || t === 1, sand: t === 0, open: !plant && !rock, bare: id === -1, barren: barren(t) });
        }
        if (map.area === 'fog' && t === 1 && x < 17 && z > 7 && z < 29 && !plant && !rock && id === -1) plantShade(place, random, { x, z, a, r });
        if (t > 11 && t < 15 && !bridge) plantSwamp(place, random, { x, z, a, r, plant, blocked: !!(plant || rock), bare: id === -1,
            near: [[1, 0], [-1, 0], [0, 1], [0, -1]].filter(([dx, dz]) => !isWater(map.cell(x + dx, z + dz)?.[0] ?? t)).length });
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
    const { ranges, detail, casterTiles } = quality;
    const silhouettes = new Set(farPlants), bounds = new T.Sphere();
    const rangeOf = name => ranges[isTree(name) ? 'tree' : name] ?? 20;
    const limitsOf = name => name === 'rock' ? detail.rock : name === 'bamboo' ? detail.bamboo
        : isTree(name) || name === 'southPalm' ? detail.tree : silhouettes.has(name) ? detail.low : [0];
    for (const [name, list] of instances) {
        const moves = plantNames.includes(name), exported = kit.getObjectByName(name)?.geometry;
        const geometry = moves ? plantShape(name) : name === 'wrack' ? wrack()
            : name === 'rock' ? boulder(exported, 6)
            : exported && (animals.has(name) ? beastShape(name) : itemShape(name, exported)) || exported;
        if (!geometry) throw Error('Hiányzó GLB: ' + name);
        let material = stillMat;
        if (isWeathered(name)) {
            material = weathered;
            crafted(geometry, name);
        }
        if (name === 'rock') material = stone;
        if (name === 'log' || name === 'giantLog') material = bark;
        if (moves) {
            prepareFoliage(geometry, name, rangeOf(name));
            material = isTree(name) ? crownMat : plantMat;
        }
        if (animals.has(name)) material = coat.get(breathing, name);
        // Neighbours lie together, so a block out of range or out of sight is skipped at once.
        const blockOf = item => Math.floor(Math.round(item.z) / BLOCK) * 1000 + Math.floor(Math.round(item.x) / BLOCK);
        list.sort((a, b) => blockOf(a) - blockOf(b));
        if (!geometry.boundingSphere) geometry.computeBoundingSphere();
        // Nothing here ever moves: where each one stands and how far it reaches is known.
        // Packed side by side, since a turning camera goes through all of them in every
        // frame: tile, square of the range, foot, middle, radius and scale.
        const spots = new Float64Array(list.length * SPOT), radius = rangeOf(name), sprouts = plantNames.includes(name);
        list.forEach((item, i) => {
            bounds.copy(geometry.boundingSphere).applyMatrix4(item.matrix);
            item.centre = bounds.center.clone();
            item.radius = bounds.radius * (name === 'southPalm' ? 1.65 : 1);
            const m = item.matrix.elements, { x, y, z } = item.centre;
            // The shader has shrunk a plant to nothing there. Allow for the way to the next tile.
            const range = sprouts ? radius * item.reach + 1.5 : radius;
            // A little beyond where it fades out: the next choice comes a few steps later.
            spots.set([item.x, item.z, (range + cameraTravel / TILE) ** 2, m[12], m[13], m[14], x, y, z, item.radius, m[5]], i * SPOT);
        });
        const blocks = [];
        for (let from = 0, to; from < list.length; from = to) {
            const box = new T.Box3(), point = new T.Vector3(), key = blockOf(list[from]);
            let west = Infinity, east = -Infinity, north = Infinity, south = -Infinity, range = 0;
            for (to = from; to < list.length && blockOf(list[to]) === key; to++) {
                const { x, z, centre, radius: wide } = list[to];
                west = Math.min(west, x); east = Math.max(east, x);
                north = Math.min(north, z); south = Math.max(south, z);
                range = Math.max(range, spots[to * SPOT + 2]);
                box.expandByPoint(point.copy(centre).addScalar(wide)).expandByPoint(point.copy(centre).addScalar(-wide));
                box.expandByPoint(point.setFromMatrixPosition(list[to].matrix));
            }
            blocks.push({ from, to, west, east, north, south, range, ball: box.getBoundingSphere(new T.Sphere()) });
        }
        const simple = !animals.has(name) && name !== 'rock' && name !== 'wrack' && exported && !moves && itemShape(name, exported, 1);
        const reduced = simple || (name === 'rock' ? boulder(exported, 3) : silhouettes.has(name) && plantShape(name, true));
        if (simple && isWeathered(name)) crafted(reduced, name);
        if (reduced && moves) prepareFoliage(reduced, name, rangeOf(name));
        // Stones and plants cast the shadow of their second model. It has the same
        // leaves with the same outlines on fewer folds, finer than a texel of the map.
        const casts = !['groundcover', 'tuft', 'fronds', 'strandGrass', 'meadow', 'wrack', 'turf', 'creeper', 'strew', 'monstera', 'straw', 'thorn', 'reed', 'lily', 'lilyFlower'].includes(name);
        const mesh = new T.InstancedMesh(name === 'rock' ? withShade(geometry, boulder(exported, 3))
            : casts && moves && reduced ? withShade(geometry, reduced) : geometry, material, list.length);
        mesh.castShadow = casts;
        if (moves && mesh.castShadow) mesh.customDepthMaterial = windDepth;
        mesh.receiveShadow = true;
        mesh.frustumCulled = false;
        mesh.name = name;
        mesh.renderOrder = order.near;
        castFirst(mesh);
        root.add(mesh);
        const rougher = (geometry, suffix) => {
            const other = new T.InstancedMesh(geometry, material, list.length);
            other.frustumCulled = false;
            other.name = name + suffix;
            other.renderOrder = order.far;
            // Its crown stands in the same shade as the full model.
            other.receiveShadow = suffix === '-far';
            if (casts && moves) {
                other.castShadow = true;
                other.customDepthMaterial = windDepth;
                castFirst(other);
            }
            root.add(other);
            return other;
        };
        const far = reduced ? rougher(reduced, '-far') : undefined;
        // Hundreds of trees and stones stand along the horizon: there a twig or a
        // corner is thinner than a pixel.
        const least = name === 'rock' ? boulder(exported, 1) : horizonPlants.includes(name) && plantShape(name, 2);
        if (least && moves) prepareFoliage(least, name, rangeOf(name));
        const speck = least ? rougher(least, '-speck') : undefined;
        if (moves || name === 'rock') {
            const [first, second] = limitsOf(name);
            markLevel(mesh.geometry, 0, first);
            if (far) markLevel(reduced, first, least ? second : 0);
            if (least) markLevel(least, second, moves ? 0 : speckled);
        }
        meshes.set(name, { mesh, far, speck, blocks, spots, simple: !!simple });
    }
    const plants = new Set([...meshes.values()].flatMap(({ mesh, far, speck }) => [mesh, far, speck]));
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
    const frustum = new T.Frustum(), projection = new T.Matrix4(), sides = new Float64Array(24);
    const hidden = (x, y, z, radius) => {
        for (let i = 0; i < 24; i += 4)
            if (sides[i] * x + sides[i + 1] * y + sides[i + 2] * z + sides[i + 3] < -radius) return true;
        return false;
    };
    const updateTerrain = terrainWindow(ground.geometry, size*3);
    // The ground counts as one more kind of plant.
    const GROUND = 'ground', turns = rounds([[GROUND], ...share([...instances].map(([name, list]) => [name, list.length]), 4)]);
    const close = [], distant = [], tiny = [];
    // Tiles where he has dug or fenced (homestead.js): nothing wild grows there.
    let cleared = new Map();
    const bare = tiles => { cleared = tiles; turns.reset(); };
    // While he is in his hut (hut-hide.js): which plants stand in its way, and what no opening shows.
    let room = null;
    const indoors = next => { room = next; turns.reset(); };
    function fill(mesh, list, by) {
        let casters = 0;
        for (let i = 0; i < list.length; i++) {
            mesh.setMatrixAt(i, list[i].matrix);
            if (list[i].casts === by) casters++;
        }
        mesh.userData.casters = casters;
    }
    function layGround(z, camera, haze) {
        // Bias the terrain strip toward the horizon, retaining ground behind
        // the camera for shadows and the transition to the overhead view.
        const side = size * 3 - 1;
        const row = Math.floor(z) * 3 + 1;
        const forward = camera ? -camera.matrixWorld.elements[10] : 0;
        const half = (3 * ranges.tree + 110) / 2, bias = (half - 110) * forward;
        const start = Math.max(0, row - Math.round(half - bias));
        const end = Math.min(side, row + Math.round(half + bias));
        // Beyond this distance a cell of the fine ground is a few pixels wide,
        // or the haze has swallowed 85% of the picture.
        updateTerrain(start, end, camera, frustum, Math.min(quality.fineGround, mistHides(haze) ?? Infinity));
    }
    // With a camera, draw from near to far. `sun` limits the shadow casters.
    // `height` of the picture in pixels says when the simple models will do.
    function center(x, z, camera, sun, height = 0, haze = 0) {
        // Every list has to agree with the shader on the size at which a model turns. A lens
        // that opens by a hundredth in passing does not count (follow.js).
        const pixelsNow = camera && height ? unitPixels(camera, height) : 1e6;
        if (Math.abs(pixelsNow / unit.value - 1) > .01) {
            unit.value = pixelsNow;
            turns.reset();
        }
        const due = turns.next(x, z, camera, sun, room?.travel);
        if (!due.length) return 0;
        // A separate group holds only the ground. Report the other groups picked this frame.
        let plantGroups = due.length;
        if (camera) {
            frustum.setFromProjectionMatrix(projection.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse));
            frustum.planes.forEach(({ normal, constant }, i) => sides.set([normal.x, normal.y, normal.z, constant], 4 * i));
        }
        if (camera) room?.look(camera.position);
        const eye = camera?.position;
        for (const { names, zone } of due) for (const name of names) {
            if (name === GROUND) {
                plantGroups--;
                layGround(z, camera, haze);
                continue;
            }
            const list = instances.get(name);
            const { mesh, far, speck, blocks, spots, simple } = meshes.get(name);
            const stony = name === 'rock', { castShadow } = mesh;
            const limits = far && !simple && limitsOf(name);
            close.length = distant.length = tiny.length = 0;
            const pixels = camera && height && unit.value;
            for (const { from, to, west, east, north, south, range, ball } of blocks) {
              const gapX = Math.max(0, west - x, x - east), gapZ = Math.max(0, north - z, z - south), gap = gapX * gapX + gapZ * gapZ;
              if (gap >= range || room?.unseen(ball.center.x, ball.center.y, ball.center.z, ball.radius + 4)) continue;
              if (camera && gap > casterTiles ** 2 && hidden(ball.center.x, ball.center.y, ball.center.z,
                  ball.radius + 1.55 + .03 * (eye.distanceTo(ball.center) + ball.radius))) continue;
              for (let i = from, at = from * SPOT; i < to; i++, at += SPOT) {
                const dx = x - spots[at], dz = z - spots[at + 1], distance = dx * dx + dz * dz;
                if (distance >= spots[at + 2]) continue;
                const item = list[i];
                if (cleared.size && cleared.has(Math.round(item.z) * 180 + Math.round(item.x))) continue;
                if (room && (room.blocked(name, item, spots[at + 10]) || room.unseen(item.centre.x, item.centre.y, item.centre.z, item.radius + 3))) continue;
                // Retain nearby shadow casters. Farther away only submit visible trees and
                // rocks, allowing for wind and small camera movements between refreshes.
                if (camera) {
                    const u = spots[at + 3] - eye.x, v = spots[at + 4] - eye.y, w = spots[at + 5] - eye.z, wide = spots[at + 9];
                    const depth = Math.sqrt(u * u + v * v + w * w);
                    const casts = castShadow && zone.holds(item.centre, wide);
                    if (!(casts && distance <= casterTiles ** 2)
                        && hidden(spots[at + 6], spots[at + 7], spots[at + 8], wide + 1.55 + .03 * depth)) continue;
                    item.depth = depth;
                    item.casts = casts;
                } else item.casts = true;
                // A pebble and a cliff share a model, so the size on the screen decides.
                const seen = pixels ? pixels * spots[at + 10] / item.depth : Infinity;
                const slack = pixels ? slackAt(item.depth) : 1;
                if (stony && seen * slack < speckled) continue;
                if (simple) (!item.casts && camera && roughAt(seen) ? distant : close).push(item);
                else if (!limits || !pixels) close.push(item);
                else {
                    const shown = levelsAt(seen, limits, slack);
                    // The finest model that shows it also casts its shadow.
                    if (item.casts && !stony) item.casts = shown & 1 ? true : shown & 2 ? 2 : 3;
                    if (shown & 1) close.push(item);
                    if (shown & 2) distant.push(item);
                    if (shown & 4 && speck) tiny.push(item);
                }
              }
            }
            if (camera) {
                nearOrder(close);
                nearOrder(distant, 2);
                if (tiny.some(item => item.casts === 3)) nearOrder(tiny, 3);
            }
            fill(mesh, close, true);
            submit(mesh, close.length);
            if (!far) continue;
            fill(far, distant, 2);
            submit(far, distant.length);
            if (!speck) continue;
            fill(speck, tiny, 3);
            submit(speck, tiny.length);
        }
        return plantGroups;
    }
    function dispose() {
        // Plant shapes are shared between islands: release only their buffers.
        meshes.forEach(({mesh, far, speck}, name) => {
            mesh.dispose();
            far?.dispose();
            speck?.dispose();
            if (name === 'rock' || name === 'wrack') mesh.geometry.dispose();
            if (name === 'rock') for (const other of [far, speck]) other.geometry.dispose();
        });
        for (const mesh of [ground, sea]) {
            mesh.geometry.dispose();
            mesh.material.dispose();
        }
        breathing.dispose();
        stone.dispose();
        chips?.dispose();
        bark.dispose();
        windDepth.dispose();
        plantMat.dispose();
        crownMat.dispose();
        sprays.dispose();
        sheet?.dispose();
        stillMat.dispose();
        coat.dispose();
        weathered.dispose();
        deck.dispose();
        lying.dispose();
        standing.dispose();
        prowling.dispose();
        field.dispose();
        surf.dispose();
        bogs.dispose();
        leaves.dispose();
    }
    return { size, instances, meshes, limitsOf, rangeOf, unit, root, ground, sea, surf, bogs, field, center, bare, cleared: () => cleared, indoors, plants, dispose, height, crown, hearth, breathing, stillMat, coat, weathered, lying, standing, prowling, deck, bark, stone, focus, clearing, sight };
}
