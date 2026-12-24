import { reflection, reflectUniforms, relief } from './glint.js';

// Ultra finishes for the materials of world.js and landscape.js. Each patch
// runs after the painted shader, reuses its masks and adds what the shared
// Lambert light cannot do: relief, transmission, gloss and wet reflections.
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
    // Soften the sightline with multisample coverage instead of hard dots.
    shader.fragmentShader = shader.fragmentShader.replace('if (dither < cover) discard;', `
                    diffuseColor.a = clamp(1.04-cover+.3*(dither-.5)*step(.004,cover),0.,1.);
                    if (diffuseColor.a < .06) discard;`);
    patch(shader, {
        normals: `
            float veins = (1.-depthFade)*blade;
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
    patch(shader, {
        normals: `
            normal = embossed(normal, scale*(.030*sin(uv.x*13.)*cos(uv.y*8.)-.016*split));`,
        lights: gloss(18, '(.045+.05*lichen)'),
    });
}

export function finishWood(shader) {
    patch(shader, {
        normals: `
            normal = embossed(normal, closeUp*(1.-cloth)*.011*stripe);`,
        lights: gloss(22, '.055*(.4+stripe)'),
    });
}

export function finishGround(shader, sky) {
    reflectUniforms(shader.uniforms, sky);
    // The clear sea draws its own rim, so the painted one can recede.
    shader.fragmentShader = shader.fragmentShader.replace('vec3(.92,.97,.96),lip*.73', 'vec3(.92,.97,.96),lip*.22');
    patch(shader, {
        normals: `
            // Thin water over the flats, and puddles where rain can gather.
            // The vertex paint has no grit in it, so the sheet has no pinholes.
            float film = wet*smoothstep(.03,.12,vColor.b-vColor.r);
            film = smoothstep(.05,.45,film);
            float puddle = rain*smoothstep(.50,.66,noise(ground.xz*.42+11.))*(1.-film)
                *smoothstep(.82,.98,1.-length(vec2(dFdx(ground.y),dFdy(ground.y)))/max(.001,footprint));
            float mirrorMask = max(film,puddle);
            float near = 1.-smoothstep(.05,.3,footprint);
            vec3 slowRipple = swell3(ground.xz*vec2(1.7,2.6)+seconds*vec2(.23,-.31));
            vec3 fastRipple = swell3(ground.xz*vec2(5.1,6.7)-slowRipple.x+seconds*vec2(-.5,.42));
            vec2 slope = slowRipple.yz*.050+fastRipple.yz*.030*near;
            if (rain > .01) slope += dropRings(ground.xz,seconds)*.26*rain*near;
            vec3 filmNormal = normalize(vec3(-slope.x,1.,-slope.y));
            float net = caustic(ground.xz*1.1+.4*slope,seconds)*(1.-.85*phase.z)*phase.x;
            float bars = smoothstep(.3,.75,noise(ground.xz*.23+.2*detail));
            vec3 clear = mix(vec3(.88,.69,.42),vec3(.20,.64,.57),.26+.56*bars)*(.72+.46*detail);
            clear *= .94+.12*sin(dot(ground.xz,vec2(2.4,9.1))+detail*7.)*closeUp;
            clear += vec3(.42,.46,.34)*net*near;
            diffuseColor.rgb = mix(diffuseColor.rgb,clear,.93*film);
            diffuseColor.rgb *= 1.-rain*(1.-film)*vec3(.36,.33,.28);
            diffuseColor.rgb *= 1.-.35*puddle;
            // Combed sand, blades, leaf litter and grit catch the low sun.
            float dry = 1.-mirrorMask;
            normal = embossed(normal, dry*closeUp*(sandMask*(.0085*duneRidge+.012*ridges)
                +.055*detail+.034*grassMask*tuft+.012*(grit-.5)+.022*grassMask*fallen.r));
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
                vec4 seen = mirrorTrace(ground,ray,.5);
                vec3 glassy = mix(skyMirror(ray)*dayTone,seen.rgb,seen.a);
                float fresnel = (.035+.80*rim*rim*rim*rim)*(1.+1.4*seen.a)*shine;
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
