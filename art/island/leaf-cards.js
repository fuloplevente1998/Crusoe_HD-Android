import { quality } from './quality.js';

// Shader side of the painted leaves (leaf-paint.js). The `card` attribute
// holds the sheet position and 1 on a card, or zeros on wood and stems.
const vertex = shader => {
    shader.vertexShader = 'attribute vec3 card; varying vec3 vCard;\n' +
        shader.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\nvCard = card;');
};

// Runs inside <color_fragment>, before the bark is painted.
export const readLeaf = `
    vec4 painted = texture2D(leafSheet,vCard.xy);
    vec3 plain = diffuseColor.rgb;`;
// Runs after it. `paint` also feeds the relief of the ultra tier.
export const paintLeaf = `
    if (vCard.z > .5) {
        vec3 ramp = mix(vec3(.26,.40,.62),vec3(1.62,1.52,1.05),smoothstep(.12,.92,painted.r));
        ramp *= 1.+(painted.b-.5)*vec3(.62,.12,-.4);
        diffuseColor.rgb = plain*ramp + vec3(.05,.065,.01)*painted.g;
        paint = vec2(.5*painted.r,0.);
    }`;

export function cutLeaves(shader, sheet) {
    shader.uniforms.leafSheet = { value: sheet };
    vertex(shader);
    shader.fragmentShader = 'uniform sampler2D leafSheet; varying vec3 vCard;\n' +
        shader.fragmentShader.replace('#include <alphamap_fragment>', `
        if (vCard.z > .5) {
            // Averaged texels thin a leaf out with distance. Widen it back, then
            // let multisample coverage smooth a one pixel wide edge.
            vec2 texels = fwidth(vCard.xy)*${quality.leafSheet.toFixed(1)};
            float outline = painted.a*(1.+.22*max(0.,log2(max(texels.x,texels.y))));
            diffuseColor.a *= clamp((outline-.5)/max(fwidth(outline),.0001)+.5,0.,1.);
            if (diffuseColor.a < .08) discard;
        }
        #include <alphamap_fragment>`);
}

export function cutShadow(shader, sheet) {
    shader.uniforms.leafSheet = { value: sheet };
    vertex(shader);
    shader.fragmentShader = 'uniform sampler2D leafSheet; varying vec3 vCard;\n' +
        shader.fragmentShader.replace('#include <logdepthbuf_fragment>', `
        if (vCard.z > .5 && texture2D(leafSheet,vCard.xy).a < .45) discard;
        #include <logdepthbuf_fragment>`);
}
