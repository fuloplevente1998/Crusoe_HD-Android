import * as T from 'three';

// The haze of the island. In fair weather it is the plain exp2 fog. Thicker fog
// begins farther away: what lies around Robinson stays clear and the distance
// closes in behind it. Every built-in material takes this from the shared
// shader chunk, the sea and the sky from the snippets below.
const thin = .0165, slope = 1450;
export const mistStart = density => Math.max(0, density - thin) * slope;
// Distance from the camera where the haze has taken `share` of the picture.
export const mistHides = (density, share = .85) =>
    density > 0 ? mistStart(density) + Math.sqrt(-Math.log(1 - share)) / density : undefined;

const factor = depth => `(1.-exp(-pow(fogDensity*max(0.,${depth}-max(0.,fogDensity-${thin})*${slope}.),2.)))`;
const plain = 'float fogFactor = 1.0 - exp( - fogDensity * fogDensity * vFogDepth * vFogDepth );';
if (T.ShaderChunk.fog_fragment.includes(plain)) {
    T.ShaderChunk.fog_fragment = T.ShaderChunk.fog_fragment.replace(plain, `float fogFactor = ${factor('vFogDepth')};`);
}

// For the shader materials with `fog: true`. `veil` (daylight.js) says how much
// of the weather lies over the open water and the sky: none on a clear day.
export const mistUniforms = veil => ({ ...T.UniformsUtils.clone(T.UniformsLib.fog), veil: veil ?? { value: 0 } });
export const mistHead = 'uniform vec3 fogColor; uniform float fogDensity, veil;\n';
export const overWater = `gl_FragColor.rgb = mix(gl_FragColor.rgb,fogColor,veil*${factor('dist')});`;
export const overSky = 'gl_FragColor.rgb = mix(gl_FragColor.rgb,fogColor,veil*mix(1.,.72,smoothstep(.05,.7,y)));';
