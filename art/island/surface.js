import { reflection, reflectUniforms, relief } from './glint.js';
import { quality } from './quality.js';

// Ultra finishes for the materials of world.js and landscape.js. Each patch
// runs after the painted shader, reuses its masks and adds what the shared
// Lambert light cannot do: relief, transmission, gloss and wet reflections.
// Test app only, for the measured walk (walk-trial.js): 1 draws the ground and the leaves as
// test172 did, grain and all, to see whether the change since then costs anything. Remove after.
export const oldLook = { value: 0 };
const OLD_LOOK = 'uniform float oldLook;\n';

const LIGHTS = '#include <lights_fragment_begin>', NORMALS = '#include <normal_fragment_maps>';

function patch(shader, { head = '', normals = '', lights = '', end = '' }) {
    shader.fragmentShader = head + shader.fragmentShader
        .replace('void main() {', relief + 'void main() {')
        .replace(NORMALS, NORMALS + normals)
        .replace(LIGHTS, LIGHTS + lights)
        .replace('#include <lights_fragment_end>', '#include <lights_fragment_end>' + end);
}

// `directLight` still holds the sun, shadow included, after the light loop.
const gloss = (power, amount) => `
    vec3 halfway = normalize(directLight.direction+geometryViewDir);
    reflectedLight.directDiffuse += directLight.color*pow(saturate(dot(normal,halfway)),${power.toFixed(1)})*${amount};`;

export function finishLeaves(shader) {
    shader.uniforms.oldLook = oldLook;
    patch(shader, {
        head: OLD_LOOK,
        normals: `
            // Only a leaf painted larger than its pixels shows its veins. On grass the same
            // relief would be a dark or a bright square on every blade.
            vec2 grainOf = fwidth(vCard.xy)*${quality.leafSheet.toFixed(1)};
            float veins = (1.-depthFade)*blade*(oldLook > .5 ? 1. : mix(1.,1.-smoothstep(.3,.8,max(grainOf.x,grainOf.y)),step(.5,vCard.z)));
            normal = embossed(normal, .022*veins*paint.r + .03*(1.-blade)*(1.-depthFade)*paint.r);`,
        lights: `
            // Sun through the blade: warm lime, strongest against the light.
            float behind = pow(saturate(dot(geometryViewDir,-normalize(directLight.direction+.45*normal))),2.5);
            float wrap = saturate(.45-.55*dot(normal,directLight.direction));
            reflectedLight.directDiffuse += directLight.color*blade*diffuseColor.rgb*vec3(1.25,1.22,.35)*(.75*behind+.16*wrap);
            ${gloss(26, '.085*blade*(.45+.9*paint.r)')}`,
    });
}

export function finishStone(shader) {
    patch(shader, { lights: gloss(18, '(.03+.05*chip)*(1.-moss)') });
}

export function finishGround(shader, sky) {
    reflectUniforms(shader.uniforms, sky);
    shader.uniforms.oldLook = oldLook;
    // The clear sea draws its own rim, so the painted one can recede.
    shader.fragmentShader = shader.fragmentShader.replace('vec3(.92,.97,.96),lip*.73', 'vec3(.92,.97,.96),lip*.22');
    patch(shader, {
        head: OLD_LOOK,
        normals: `
            // Thin water over the flats, and puddles where rain can gather.
            // The vertex paint has no grit in it, so the sheet has no pinholes.
            float film = wet*smoothstep(-.2,.14,vColor.b-vColor.r);
            film = smoothstep(.02,.7,film);
            float level = smoothstep(.82,.98,1.-length(vec2(dFdx(ground.y),dFdy(ground.y)))/max(.001,footprint));
            float puddle = rain > 0. ? rain*smoothstep(.50,.66,noise(ground.xz*.42+11.))*(1.-film)*level : 0.;
            float mirrorMask = max(film,puddle);
            float near = 1.-smoothstep(.05,.3,footprint);
            // Dry ground needs none of the ripples.
            vec3 filmNormal = vec3(0.,1.,0.);
            if (max(mirrorMask,max(tideline,sheet)) > 0.) {
            vec3 slowRipple = swell3(ground.xz*vec2(1.7,2.6)+seconds*vec2(.23,-.31));
            vec3 fastRipple = swell3(ground.xz*vec2(5.1,6.7)-slowRipple.x+seconds*vec2(-.5,.42));
            vec2 slope = slowRipple.yz*.050+fastRipple.yz*.030*near;
            if (rain*near > .01) slope += dropRings(ground.xz,seconds)*.26*rain*near;
            filmNormal = normalize(vec3(-slope.x,1.,-slope.y));
            // A puddle has no bed to look down on: only the flats need it.
            if (film > 0.) {
            float net = 0.;
            if (near*phase.x > 0.) net = caustic(ground.xz*1.1+.4*slope,seconds)*(1.-.85*phase.z)*phase.x;
            float bars = smoothstep(.3,.75,noise(ground.xz*.23+.2*detail));
            vec3 clear = mix(vec3(.88,.69,.42),vec3(.20,.64,.57)*mix(vec3(1.),vec3(.7,.95,1.08),seaward),min(1.,.26+.5*bars+.5*seaward))*(.72+.46*detail);
            clear *= 1.+.3*(coat.r-.52)*closeUp;
            clear += vec3(.42,.46,.34)*net*near;
            diffuseColor.rgb = mix(diffuseColor.rgb,clear,.93*film);
            }
            }
            diffuseColor.rgb *= 1.-rain*(1.-film)*vec3(.36,.33,.28);
            diffuseColor.rgb *= 1.-.35*puddle;
            // Dents, clods, blades and leaf litter catch the low sun. The chip bends the light
            // for four pixels at a time: a grain as small as that would turn into dark squares,
            // so the relief comes from the picture without its finest grain.
            float dry = 1.-mirrorMask;
            // Keep both scales for colour. For relief, replace the wide layer with its
            // neutral height and retain the original weight of each near channel.
            // Sample only where relief contributes. Derivatives below stay unconditional.
            vec3 formed = vec3(.5);
            if (closeUp > 0. && oldLook < .5) {
                float fine = max(2.,log2(footprint*.21*${(quality.leafSheet / 4).toFixed(1)})+1.5);
                formed = mix(textureLod(soilPicture,nearAt,fine).rgb,vec3(.5),vec3(.45,.4,.25));
            }
            float bumps = oldLook > .5
                ? bare*mix(.13*coat.r,.16*coat.g,earthy)+.055*detail+.045*grassMask*tuft+.012*(grit-.5)+.022*grassMask*fallen.r
                : bare*mix(.13*formed.r,.16*formed.g,earthy)+.055*detail+.045*grassMask*min(1.,1.3*formed.b)+.022*grassMask*fallen.r;
            normal = embossed(normal, dry*closeUp*bumps);
            normal = normalize(mix(normal,(viewMatrix*vec4(filmNormal,0.)).xyz,.85*mirrorMask));`,
        end: `
            float damp2 = max(tideline,sheet)*(1.-film);
            float shine = max(mirrorMask,.75*damp2);
            if (shine > .02) {
                vec3 view = normalize(cameraPosition-ground);
                vec3 flatNormal = normalize(mix(vec3(0.,1.,0.),filmNormal,.55));
                vec3 ray = reflect(-view,flatNormal);
                ray.y = abs(ray.y);
                float rim = 1.-max(dot(flatNormal,view),0.);
                float bend = (.035+.80*rim*rim*rim*rim)*shine;
                // Too faint to see what it mirrors: the sky will do.
                vec4 seen = vec4(0.);
                if (bend > .004) seen = mirrorTrace(ground,ray,.5);
                vec3 glassy = mix(skyMirror(ray)*dayTone,seen.rgb,seen.a);
                float fresnel = bend*(1.+1.4*seen.a);
                reflectedLight.directDiffuse = mix(reflectedLight.directDiffuse,glassy,min(fresnel,.85));
                reflectedLight.indirectDiffuse *= 1.-min(fresnel,.85);
                vec3 glintDir = normalize(directLight.direction+geometryViewDir);
                float spark = pow(saturate(dot(normal,glintDir)),220.);
                reflectedLight.directDiffuse += directLight.color*spark*.9*mirrorMask*near;
            }
            // Single grains of quartz flash as the camera moves.
            float quartz = step(.965,noise(ground.xz*41.))*closeUp*sandMask*(1.-smoothstep(0.,.12,max(shine,wet)));
            reflectedLight.directDiffuse += directLight.color*quartz*.13;`,
    });
    // The helpers use noise(), which the painted shader declares first.
    shader.fragmentShader = shader.fragmentShader.replace('vec3 embossed(', reflection + 'vec3 embossed(');
}
