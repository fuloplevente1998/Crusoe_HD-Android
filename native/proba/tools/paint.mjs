// Writes materials/paint.glsl: the painted patterns of the game (art/island) as functions for the
// native materials. One source for both: run it again when one of them changes (native-paint.test.mjs tells).
import { writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { wornPaint } from '../../../art/island/attire.js';
import { pattern, surface } from '../../../art/island/coat.js';
import { barkPaint, contactPaint, craftPaint } from '../../../art/island/craft.js';
import { fridayPaint } from '../../../art/island/friday.js';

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
export const target = fileURLToPath(new URL('../materials/paint.glsl', import.meta.url));
if (process.argv[1] === fileURLToPath(import.meta.url)) writeFileSync(target, paint());
