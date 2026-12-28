// Writes materials/paint.glsl and soil.glsl: the painted patterns and the ground of the game (art/island) as functions for the
// native materials. One source for both: run it again when one of them changes (native-paint.test.mjs tells).
import { writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { wornPaint } from '../../../art/island/attire.js';
import { pattern, surface } from '../../../art/island/coat.js';
import { cavePaint } from '../../../art/island/cave-paint.js';
import { barkPaint, contactPaint, craftPaint } from '../../../art/island/craft.js';
import { fridayPaint } from '../../../art/island/friday.js';
import { paintHead, roomPaint } from '../../../art/island/hut-paint.js';
import { groundPaint } from '../../../art/island/landscape.js';
import { groundFinish, paleRim } from '../../../art/island/surface.js';
import { cliffNormal } from '../../../art/island/cliffs.js';
import { seabedNormal } from '../../../art/island/shore.js';
import { clearWater } from '../../../art/island/water.js';

export const paint = () => `// Written by tools/paint.mjs from the shaders of the game. Do not change it here.
struct Painted { vec3 color; vec2 shine; float rise; float edge; };
// Group 1: what is built, made or found; 2: Robinson; 3: Friday. \`kind\`: see sculpt.js.
Painted craftOf(vec3 color, highp vec3 part, float kind, int group, float high) {
    vec4 diffuseColor=vec4(color,1.);
    vec3 bare=color, grainPoint=vec3(0.,high,0.);
    ${craftPaint}
    if (group==1) ${contactPaint}
    else {${wornPaint}
        if (group==3) {${fridayPaint}}
    }
    return Painted(diffuseColor.rgb,shine,rise,edge);
}
vec3 barkOf(vec3 color, highp vec3 woodPos) {
    vec4 diffuseColor=vec4(color,1.);
    ${barkPaint}
    return diffuseColor.rgb;
}
${pattern.replace(/\bhash\(/g, 'hash1(')}${surface}`;

// In world space, with the pictures of the native material.
const pictures = { leaves: 'leaves', soilPicture: 'soil', surf: 'surf', cragChips: 'relief', stonePicture: 'stones' };
// The three charts of the water lie in one picture: where two are read at one place, one look will do.
const charts = text => text.replace(/vec2 chart ?= ?vec2\(texture2D\(surf,(.*?)\)\.r,texture2D\(bogs,.*?\)\.r\);/g, 'vec2 chart = texture(materialParams_surf,$1).rb;')
    .replace(/vec3 chart ?= ?vec3\(texture2D\(surf,(.*?)\)\.r,texture2D\(bogs,.*?\)\.rg\);/, 'vec3 chart = texture(materialParams_surf,$1).rba;');
const native = text => charts(text).replace(/texture2D\((\w+),/g, (all, name) => `texture(materialParams_${pictures[name]},`)
    .replace(/textureLod\((\w+),/g, (all, name) => `textureLod(materialParams_${pictures[name]},`)
    .replace(/\(viewMatrix\*vec4\((.*?),0\.\)\)\.xyz/g, 'vec3($1)').replace(/embossed\(normal, /g, 'embossed(normal,ground,');
export const soil = () => `// Written by tools/paint.mjs from the ground shader of the game. Do not change it here.
struct Soil { vec3 color, glow, normal, filmNormal; float mirrorMask, wash, film, near; };
Soil soilOf(highp vec3 ground, vec3 vColor, vec3 facing, float cover, float rootDark, float shadeWeight, float bedding, float warmth) {
    vec4 diffuseColor=vec4(vColor,1.);
    vec3 totalEmissiveRadiance=vec3(0.), normal=facing, crag=materialParams.crag, seaSand=materialParams.seaSand, lean=vec3(0.);
    vec3 phase=vec3(materialParams.weather.zw,materialParams.weather.y), focus=materialParams.focus;
    float steep=0., mossy=0., rain=materialParams.weather.x, firePower=1.;
    highp float seconds=materialParams.seconds;
    ${native(paleRim(groundPaint('materialParams.limestone', 'materialParams.width', true)))}
    ${native(groundFinish.normals)}
    ${native(seabedNormal)}
    ${native(cliffNormal)}
    return Soil(diffuseColor.rgb,totalEmissiveRadiance,normal,filmNormal,mirrorMask,max(tideline,sheet)*(1.-film),film,near);
}
`;
// The depth of the bed and the way to the shore lie in one picture.
const wet = text => charts(text).replace(/texture2D\(field,(.*?)\)\.r/g, 'texture(materialParams_surf,$1).g').replace(/texture2D\(surf,(.*?)\)\.r/g, 'texture(materialParams_surf,$1).r')
    .replace(/cameraPosition/g, 'materialParams.eye').replace(/\bwidth\b/g, 'materialParams.width')
    // Where it mirrors next to nothing the way of the ray is not worth its price.
    .replace('vec4 seen = mirrorTrace(point,r,.5);', 'vec4 seen = fresnel > .05 ? mirrorTrace(point,r,.5)*vec4(1.,1.,1.,smoothstep(.05,.09,fresnel)) : vec4(0.);');
const sea = clearWater(204, 154), between = (from, to) => sea.slice(sea.indexOf(from), sea.indexOf(to));
export const water = () => `// Written by tools/paint.mjs from the sea of the game. Do not change it here.
${wet(between('float columnAt', 'void main() {'))}
// The colour, and how much of the bed it covers.
vec4 waterOf(highp vec3 point, vec3 tone) {
    highp float time = materialParams.seconds;
    float rain = materialParams.weather.x;
    vec3 daylight = vec3(materialParams.weather.zw,materialParams.weather.y), sunDir = materialParams.sunDir;
    vec3 sandbar = materialParams.sandbar, turquoise = materialParams.turquoise, deep = materialParams.deep;
${wet(between('    vec2 p = point.xz;', '    gl_FragColor'))}
    return vec4(color*tone,shown);
}
`;
// The rooms (hut-paint.js). The picture is the rug or the sand, the rug in the colours of the screen.
const roomy = text => text.replace(/\bhash\(/g, 'hash1(').replace(/textureGrad\(rugPicture,((?:[^()]|\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))*)\)\.rgb/g, 'linear(textureGrad(materialParams_picture,$1).rgb)')
    .replace(/textureGrad\(soilPicture,/g, 'textureGrad(materialParams_picture,');
const inside = (name, tent) => `Inside ${name}(vec3 color, highp vec3 part, float kind) {
    vec4 diffuseColor=vec4(color,1.);
    ${roomy(roomPaint(tent))}
    return Inside(diffuseColor.rgb,shine,rise,edge,made);
}
`;
export const room = () => `// Written by tools/paint.mjs from the paint of the rooms (hut-paint.js). Do not change it here.
struct Inside { vec3 color; vec2 shine; float rise, edge; int made; };
vec3 linear(vec3 c) { return mix(c/12.92,pow((c+.055)/1.055,vec3(2.4)),step(vec3(.04045),c)); }
${roomy(paintHead(false).replace(/^uniform.*\n/, ''))}
${inside('hutOf', false)}${inside('tentOf', true)}`;
export const cave = () => `// Written by tools/paint.mjs from the paint and the light of the cave (cave-paint.js). Do not change it here.
#define ROCK(uv) texture(materialParams_rock,uv).rgb
#define SAND(uv) texture(materialParams_sand,uv).rgb
${cavePaint}`;
export const files = [['paint', paint], ['soil', soil], ['water', water], ['room', room], ['cave', cave]].map(([name, text]) => [fileURLToPath(new URL(`../materials/${name}.glsl`, import.meta.url)), text]);
if (process.argv[1] === fileURLToPath(import.meta.url)) for (const [file, text] of files) writeFileSync(file, text());
