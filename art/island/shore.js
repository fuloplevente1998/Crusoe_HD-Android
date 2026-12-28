import * as T from 'three';
import { TILE } from './landscape.js';

// Where the land goes under the sea. The sand runs on below the surface
// (seabed), tinted by the water above it, and the sea begins as clear as glass
// at the waterline and covers the bed little by little (clearShore). So sand,
// wet sand, shallows and lagoon turn into each other without an edge.

// The sea is drawn after the ground and lets it show through by its alpha. The
// alpha of the picture itself stays as it was: the page behind it must not shine in.
export const seeThrough = {
    blending: T.CustomBlending, blendSrc: T.SrcAlphaFactor, blendDst: T.OneMinusSrcAlphaFactor,
    blendSrcAlpha: T.ZeroFactor, blendDstAlpha: T.OneFactor,
};

// At the end of the sea shaders: `color` is the water, `foam` lies on top of it.
export const clearShore = () => /* glsl */ `
float cover = smoothstep(.0,.46,depth+.09*(noise(p*.9)-.5));
// There is no floor to see beyond the edge of the map, nor in the far distance.
vec2 middle = abs((p+${(TILE * .5).toFixed(2)})/width-.5);
cover = max(cover,max(smoothstep(-7.,-1.,(max(middle.x,middle.y)-.5)*width),smoothstep(70.,120.,dist)));
float laid = clamp(foam,0.,.9)*smoothstep(-.015,.05,depth);
float shown = cover+laid-cover*laid;
color = mix(color,white,laid/max(shown,.001));
`;

// Still, dark water of the swamp (ids 12 to 14 of the map): `bog` is how much of it lies here. Mud lies on its floor,
// and little light comes back up. For the sea shaders, before they mix their colours.
export const swampWater = /* glsl */ `
vec3 silt=mix(sandbar,vec3(.11,.095,.045),bog), blue=mix(turquoise,vec3(.006,.046,.120),bog), dark=mix(deep,vec3(.003,.019,.074),bog);
`;
// `more` up to a half is how much coral grows there (the reef), 1 the sea around Fog Island. Heads of pink, orange and teal
// stand on the clear floor `sink` deep; what is closest to the eye keeps its colour.
export const corals = (at, sink) => /* glsl */ `
if (more > .02 && more < .6) {
    vec2 q=${at};
    float deepness=${sink}, heads=smoothstep(.49,.59,.6*noise(q*.62+9.)+.4*noise(q*1.9))*2.*more*smoothstep(.10,.45,deepness);
    if (heads > .01) {
        float knobs=noise(q*5.2), kind=noise(q*.47+31.);
        vec3 head=mix(vec3(.92,.20,.26),vec3(.95,.42,.10),smoothstep(.40,.50,kind));
        head=mix(head,vec3(.10,.50,.52),smoothstep(.56,.64,kind));
        head*=(.35+.95*smoothstep(.25,.75,knobs))*mix(vec3(.05,.10,.20),vec3(1.),daylight.x);
        color=mix(color,head,.90*heads*exp(-.30*deepness));
    }
}
`;
// Wisps of mist that drift over the swamp and around Fog Island, thicker toward the horizon. No cards in the air: they are painted on the water.
export const swampMist = /* glsl */ `
float hazy = max(bog,step(.9,more));
if (hazy > 0.) {
    vec2 drifting=p*vec2(.085,.14)+time*vec2(.021,-.012);
    float wisps=smoothstep(.40,.80,.62*noise(drifting)+.38*noise(drifting*2.7-time*.03));
    color=mix(color,mix(vec3(.05,.08,.13),mix(vec3(.62,.50,.48),vec3(.50,.66,.68),daylight.y),daylight.x),hazy*(.12+.55*smoothstep(8.,55.,dist))*wisps);
}
`;

// In the ground shader, `coast` is the colour of the ground so far.
export const seabed = /* glsl */ `
float sunk = max(0.,-ground.y);
if (sunk > 0.) {
    vec3 floorSand = mix(seaSand,vec3(.13,.10,.055),bog)*(.60+.46*detail+.5*(coat.r-.52))*(1.+1.6*slope.r);
    // Water takes the red out of the light first.
    floorSand *= exp(-sunk*vec3(1.35,.30,.30));
    // The lagoon colour of the open sea gathers with the depth.
    floorSand += (1.-bog)*(seaSand*vec3(.02,.42,.72)*(1.-exp(-sunk*.8))+vec3(.19,.23,.16)*rippleLight);
    coast = mix(coast,floorSand,smoothstep(0.,.45,sunk));
}
`;

// Light scatters in the water: the slopes of the floor cast no hard shade.
export const seabedNormal = /* glsl */ `
normal = normalize(mix(normal,(viewMatrix*vec4(0.,1.,0.,0.)).xyz,.85*(1.-smoothstep(-.3,.13,ground.y))));
`;
