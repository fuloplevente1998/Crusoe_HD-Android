import { gridRow } from './terrain-window.js';
import { leafTexture } from './foliage.js';
import * as T from 'three';
import { firePower } from './fire.js';
import { quality } from './quality.js';
import { order } from './draw-order.js';
import { mistHead, mistUniforms, overSky, overWater } from './mist.js';
import { clearWater } from './water.js';
import { reflectUniforms } from './glint.js';
import { finishGround } from './surface.js';

import { regionAt } from './biomes.js';
import { relief } from './relief.js';
import { cleft } from './expansion-plan.js';
import { cliffHead, cliffNormal, cliffPaint } from './cliffs.js';
import { groundHead, groundPicture, readGround } from './ground-paint.js';
import { clearShore, corals, seabed, seabedNormal, seeThrough, swampMist, swampWater } from './shore.js';
import { bedOf, greenOf, soilsHead, soilsOf, soilsPaint, stonePicture } from './soils.js';

export const TILE = 2.56;
const rockDecor = new Set([55, 56, 57, 58, 62, 63, 65]);
export const isRockDecor = id => rockDecor.has(id);
export const isWater = (t) => [5, 6, 12, 13, 14].includes(t);
// Reserve the top fifth of an 8-bit height sample for the dry side of the beach.
const seaLevel = 204, heightScale = 154;
const clamp = T.MathUtils.clamp;
// Soil colours are sRGB, water colours are linear shader values.
const palettes = {
    island: {
        sand: 0xffe6b1, grass: 0xa2ca4a, jungle: 0x347351, stone: 0, crag: 0x8f8a82,
        shallows: [.48,.64,.41], lagoon: [.008,.63,.54], deep: [.003,.073,.245],
    },
    cove: {
        sand: 0xf6e2b8, grass: 0xa7be54, jungle: 0x64853e, stone: .32,
        shallows: [.54,.66,.48], lagoon: [.036,.49,.42], deep: [.008,.18,.29],
    },
    reef: {
        sand: 0xfffaf0, grass: 0x9aca57, jungle: 0x498457, stone: .78,
        shallows: [.42,.82,.65], lagoon: [.012,.65,.59], deep: [.008,.23,.42],
    },
    // Fog Island: cooler, mistier greens and grey rock.
    fog: {
        sand: 0xd9cfb4, grass: 0x7fa866, jungle: 0x2f6149, stone: .9, crag: 0x7e8783,
        shallows: [.4,.68,.6], lagoon: [.02,.42,.42], deep: [.01,.16,.3],
    },
};
export const palette = area => palettes[area] ?? palettes.island;
// The bare rock of its cliffs and the sand under its sea.
export const crag = area => palette(area).crag ? new T.Color(palette(area).crag) : new T.Color(0x9c8f7c).lerp(new T.Color(0xb5aa94), .25 + .5 * palette(area).stone);
export const sandOf = area => new T.Color(palette(area).sand);

export const noise = `
float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * .1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),
               mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
float fbm(vec2 p) {
    return noise(p)*.54 + noise(p*2.15)*.27 + noise(p*4.4)*.13 + noise(p*8.9)*.06;
}
`;

export function sky(time, light) {
    const material = new T.ShaderMaterial({
        uniforms: { time, sunDir: light.direction, tone: light.tone, phase: light.phase ?? { value: new T.Vector3(1, 1, 0) }, ...mistUniforms(light.veil) },
        side: T.BackSide,
        fog: true,
        depthWrite: false,
        vertexShader: `
            varying vec3 ray;
            void main(){
                ray = position;
                gl_Position = projectionMatrix * mat4(mat3(viewMatrix)) * vec4(ray,1.);
                // Drawn last, on the far plane: only where nothing else is.
                gl_Position.z = gl_Position.w;
            }`,
        fragmentShader: `
            varying vec3 ray;
            uniform vec3 sunDir, tone, phase;
            uniform float time;
            ${mistHead}
            ${noise}
            void main(){
                vec3 r = normalize(ray);
                float y = max(r.y,0.);
                float day = phase.x, high = phase.y, overcast = phase.z;
                float dusk = day*(1.-high);
                // Noon, dusk and night palettes for the horizon, the middle sky and the zenith.
                vec3 low = mix(vec3(.05,.11,.2), mix(vec3(1.,.55,.3),vec3(1.,.904,.645),high), day);
                vec3 mid = mix(vec3(.025,.07,.16), mix(vec3(.46,.42,.6),vec3(.095,.648,.908),high), day);
                vec3 top = mix(vec3(.008,.025,.075), mix(vec3(.07,.13,.38),vec3(.016,.273,.661),high), day);
                vec3 col = mix(low,mid,smoothstep(0.,.21+.12*dusk,y));
                col = mix(col,top,smoothstep(.15,.83,y));
                float glow = max(dot(r,sunDir),0.);
                // At dusk the warm band gathers on the side of the setting sun.
                col += vec3(.9,.36,.12)*dusk*pow(glow,3.)*(1.-smoothstep(0.,.35,y));
                // Stars and a moon at night, the same light direction as the moon on the ground.
                vec3 cell = floor(r*150.);
                float seed = fract(sin(dot(cell,vec3(12.99,78.23,37.71)))*43758.55);
                float star = step(.991,seed)*(1.-smoothstep(.12,.3,length(fract(r*150.)-.5)))*(.5+40.*(seed-.991));
                float twinkle = .6+.4*sin(time*2.3+dot(cell,vec3(1.7,3.1,2.3)));
                float night = 1.-smoothstep(.05,.45,day);
                col += vec3(.85,.9,1.)*star*twinkle*night*smoothstep(.04,.3,y)*(1.-overcast)*1.6;
                vec2 plane = r.xz / (y+.035);
                vec2 drift = plane*.84+vec2(time*.013,16.);
                float n = fbm(drift);
                float cover = mix(.54,.36,overcast);
                float cloud = smoothstep(cover,cover+.11,n)*smoothstep(.019,.12,y);
                // Thick clouds darken underneath; their sunward rims catch the light.
                float thick = smoothstep(cover+.04,cover+.3,n);
                float lit = clamp(.5+2.2*(n-fbm(drift+sunDir.xz*.12)),0.,1.);
                vec3 base = mix(vec3(.6,.72,.82),vec3(.5,.53,.6),overcast);
                vec3 crown = mix(vec3(1.,.985,.864),vec3(1.,.62,.42),dusk);
                vec3 cloudColor = mix(mix(vec3(.754,.91,.98),base,thick),crown,lit*(1.-.6*overcast));
                cloudColor = mix(vec3(.05,.08,.14),cloudColor,smoothstep(0.,.35,day));
                col = mix(col,mix(cloudColor,vec3(.62,.67,.72)*mix(.15,1.,day),overcast*.55),max(cloud,overcast*.35*smoothstep(.0,.2,y)));
                float disc = 1.-smoothstep(.9988,.9993,glow);
                col += mix(vec3(.71,.39,.135)*pow(glow,12.) + vec3(1.,.84,.5)*pow(glow,520.),
                           vec3(.12,.16,.22)*pow(glow,40.),night)*(1.-.8*overcast);
                // The moon: a pale disc with a few darker seas.
                float seas = .82+.18*noise(r.xy*900.);
                col = mix(col,vec3(.95,.97,1.)*seas*2.2,(1.-disc)*night*(1.-cloud)*(1.-overcast));
                // Distant volcanic ridges: two atmospheric layers, fixed in world space.
                vec2 ridgeRay = normalize(r.xz);
                float peaks = fbm(ridgeRay*8.6+.5);
                float ridge = .28*max(peaks-.38,0.)+.01;
                float nearRidge = .26*max(fbm(ridgeRay*5.7+22.)-.46,0.);
                float haze = smoothstep(.0,.13,y);
                // The ridges take the horizon light: violet at dusk, ink blue at night.
                vec3 shadeHills = mix(vec3(.11,.16,.26),mix(vec3(.85,.55,.62),vec3(1.),high),day);
                col = mix(col,mix(vec3(.58,.8,.82),vec3(.21,.49,.59),haze)*shadeHills,smoothstep(y,y+.003,ridge));
                col = mix(col,mix(vec3(.31,.66,.67),vec3(.06,.35,.4),haze)*shadeHills*mix(.7,1.,high),
                          smoothstep(y,y+.002,nearRidge));
                // A distant flock banks over the water. Wing tips alternate on the upstroke.
                vec2 horizon = vec2(atan(r.z,r.x),r.y);
                for(int i=0;i<5;i++){
                    float k=float(i);
                    float azimuth=mod(time*.039+3.01+.073*k,6.283)-3.1415;
                    vec2 q=horizon-vec2(azimuth+3.08,.148+.054*sin(1.7*k)+.017*sin(time*.95+k));
                    q.x=mod(q.x+3.1416,6.2832)-3.1416;
                    float wing=abs(q.x)*54.;
                    float line=.007*sin(wing*2.7)+.009*wing*sin(3.2*time+k);
                    float bird=(1.-smoothstep(.00045,.0023,abs(q.y-line)))*(1.-smoothstep(.7,1.,wing));
                    col=mix(col,vec3(.055,.175,.209),bird*day);
                }
                gl_FragColor=vec4(col*tone,1.);
                #include <tonemapping_fragment>
                #include <colorspace_fragment>
                ${overSky}
            }`,
    });
    const dome = new T.Mesh(new T.SphereGeometry(410, 32, 18), material);
    dome.renderOrder = order.sky;
    dome.frustumCulled = false;
    return dome;
}

// Distance to the nearest shore, capped at four tiles. Two sweeps at native
// map resolution keep the shelf continuous around headlands and in channels.
const shelfTiles = 4;
function shelfDistance(size, level, cap = shelfTiles) {
    const distance = Float32Array.from(level, h => h < 0 ? cap : 0);
    for (const step of [1, -1]) {
        const row = step * size;
        for (let i = step > 0 ? 0 : distance.length - 1; i >= 0 && i < distance.length; i += step) {
            if (!distance[i]) continue;
            const x = i % size, prev = i - row;
            let d = distance[i];
            if (x - step >= 0 && x - step < size) d = Math.min(d, 1 + distance[i - step]);
            if (prev >= 0 && prev < distance.length) {
                d = Math.min(d, 1 + distance[prev]);
                if (x > 0) d = Math.min(d, Math.SQRT2 + distance[prev - 1]);
                if (x + 1 < size) d = Math.min(d, Math.SQRT2 + distance[prev + 1]);
            }
            distance[i] = d;
        }
    }
    return distance;
}

function ocean(field, surf, bogs, width, time, tone, map, sky) {
    const region = palette(map.area);
    const surface = new T.ShaderMaterial({
        uniforms: {
            time, tone, field: { value: field }, surf: { value: surf }, bogs: { value: bogs }, width: { value: width },
            sunDir: sky.direction ?? { value: new T.Vector3(12, 15, 9).normalize() },
            daylight: sky.phase ?? { value: new T.Vector3(1, 1, 0) },
            sandbar: { value: new T.Vector3(...region.shallows) },
            turquoise: { value: new T.Vector3(...region.lagoon) },
            deep: { value: new T.Vector3(...region.deep) },
            ...mistUniforms(sky.veil),
        },
        fog: true, ...seeThrough,
        vertexShader: `
            varying vec3 point;
            uniform float time;
            void main(){
                point=(modelMatrix*vec4(position,1.)).xyz;
                // Long, crossing swells are resolved by the existing coarse mesh.
                point.y += .042*sin(dot(point.xz,vec2(.31,.18))+time*1.35)
                         + .026*sin(dot(point.xz,vec2(-.21,.35))-time*1.07);
                gl_Position=projectionMatrix*viewMatrix*vec4(point,1.);
            }`,
        fragmentShader: `
            varying vec3 point;
            uniform float time, width;
            uniform vec3 tone, sunDir, daylight;
            uniform sampler2D field, surf, bogs;
            ${noise}
            uniform vec3 sandbar, turquoise, deep;
            ${mistHead}
            void main(){
                vec2 p = point.xz;
                vec2 uv = (p+${TILE * 0.5}) / width;
                // Signed height at the waterline, optical depth farther offshore.
                float bed = texture2D(field,clamp(uv,vec2(0.),vec2(1.))).r;
                float depth = (point.y + (${seaLevel}.-255.*bed)/${heightScale}.)*.8;
                float edge = max(abs(uv.x-.5),abs(uv.y-.5))-.5;
                depth = mix(depth,1.,smoothstep(0.,7.,edge*width));
                float dist = length(point-cameraPosition);
                float detail=1.-smoothstep(.04,.21,length(fwidth(p)));
                // Sandbars stay anchored to the seabed as the camera turns.
                float bank=.72*noise(p*.32)+.28*noise(p*.94)-.5;
                float pool=depth+.31*bank;
                float shallows=1.-smoothstep(.17,.72,depth);
                vec2 kept=texture2D(bogs,clamp(uv,vec2(0.),vec2(1.))).rg;
                float bog=kept.x, more=kept.y;
                ${swampWater}
                vec3 color=mix(silt*vec3(.69,.86,.92),blue,smoothstep(.0,.32,pool));
                // Stronger depth separation, keeping each island’s palette.
                color=mix(color,dark*vec3(.57,.60,.92),smoothstep(.28,.92,pool));

                // Crosswind breaks long ripples into short sky reflections.
                vec2 wind=mat2(.94,-.34,.34,.94)*p;
                float swell=noise(wind*vec2(.43,1.17)+vec2(.15,-.4)*time);
                vec2 drift=wind*vec2(1.46,4.6)+vec2(.38*time,2.4*swell-time);
                float ripple=noise(drift);
                float glint=noise(drift*2.1+vec2(-time,swell*3.));
                float day=daylight.x, dusk=day*(1.-daylight.y), night=1.-smoothstep(.05,.6,day);
                float sky=1.-clamp((cameraPosition.y-point.y)/max(dist,.01),0.,1.);
                // The sky in the water warms at dusk.
                vec3 skyTint=mix(vec3(.055,.16,.21),vec3(.32,.15,.09),dusk);
                color+=skyTint*(sky*sky+.34*smoothstep(.42,.81,swell));
                // Copper reflection at dusk, cobalt at depth. A thin band
                // of aquamarine follows each bank, including the islets.
                float band = smoothstep(.10,.43,pool)*(1.-smoothstep(.38,1.04,pool));
                color = mix(color, blue*vec3(.46,1.14,1.43), .72*band);
                color *= .79+.42*ripple;
                // Teal depths below the copper: with cobalt the two would mix to violet.
                color = mix(color, blue*vec3(1.,.31,.40), .62*dusk*smoothstep(.28,.92,pool));
                color += vec3(.33,.17,.045)*dusk*(.04+.86*swell*swell)*(1.-daylight.z);
                color *= 1.-vec3(.5,.31,.23)*daylight.z;
                color+=mix(vec3(.76,.88,1.),vec3(1.,.72,.5),dusk)*detail*smoothstep(.61,.95,glint)*smoothstep(.45,.82,ripple)*(1.-.7*night);
                // Sun or moon glitter off the ripple facets.
                vec3 facet=normalize(vec3(.42*(ripple-.5)+.25*(swell-.5),1.,.42*(glint-.5)));
                vec3 view=normalize(point-cameraPosition);
                float glitter=max(dot(reflect(view,facet),sunDir),0.);
                glitter=pow(glitter,mix(60.,180.,daylight.y))*(1.-.85*daylight.z);
                vec3 sparkle=mix(vec3(.55,.68,.95),mix(vec3(1.,.62,.32),vec3(1.,.95,.82),daylight.y),day);
                // Night water keeps only a little of its turquoise.
                color=mix(vec3(.035,.1,.17)+color*vec3(.12,.2,.25),color,smoothstep(.05,.6,day));

                // Broken fronts roll toward decreasing depth. Fine lace dissolves
                // behind each crest instead of tracing a fixed border around land.
                float curl=noise(p*3.9+swell*2.8-time*.37);
                float wash=depth+.11*bank+.092*(swell-.5)+.044*(curl-.5);
                float phase=wash*20.+time*1.88+bank*2.;
                float crest=sin(phase);
                float breaker=smoothstep(.56,.98,crest)*smoothstep(.23,.74,curl+.28*(swell-.5));
                float runup=1.-smoothstep(-.032,.073,wash-.05*sin(time*1.88+bank*2.));
                float foam=shallows*max(breaker,.52*runup)*(.19+.67*curl);
                vec2 flow=p*3.1+vec2(swell*3.+time*.5,-swell*2.-time*.37);
                vec2 bend=flow+1.4*sin(flow.yx*.73+time*.64)+.6*cos(flow*.57-time);
                float light=abs(sin(bend.x)+cos(bend.y));
                float lace=1.-smoothstep(.012,.15,light);
                color+=vec3(.29,.48,.34)*lace*max(shallows,band)*detail*(.28+.65*daylight.y);
                foam+=shallows*detail*lace*smoothstep(.18,.86,crest)*.57;
                // Thin out the foam where it meets the exposed tidal flat.
                foam*=.21+.79*smoothstep(-.01,.14,depth+.065*(swell-.5));
                // A lapping rim hugs every waterline, beaches and steep banks alike,
                // with thin swash lines running in toward it.
                float shore=max(0.,255.*texture2D(surf,clamp(uv,vec2(0.),vec2(1.))).r-127.5)/63.75;
                // A shore cut by the map edge must not drag its foam out to the horizon.
                shore+=max(0.,edge)*width/${TILE.toFixed(2)};
                float surge=sin(time*1.15+bank*5.+.21*p.x);
                float rim=1.-smoothstep(.06+.05*surge,.24+.09*surge,shore+.16*(curl-.5));
                rim*=smoothstep(.34,.72,curl+.3*lace+.12*surge);
                float swash=smoothstep(.6,.96,sin(shore*13.-time*1.6+bank*3.+curl*1.6));
                swash*=smoothstep(.14,.3,shore)*(1.-smoothstep(.4,1.05,shore))*smoothstep(.3,.65,curl);
                // Let the sand show through the thin shelf of water. Darker
                // pools behind it keep the breakers readable against the lagoon.
                float shelf=1.-smoothstep(.09,.65,shore+.13*bank);
                color=mix(color,silt*vec3(.76,1.08,1.14),shelf*day*.53);
                float front=shore+.24*bank+.12*(swell-.5)+.058*(curl-.5);
                float arc=sin(front*10.+time*1.52);
                float wave=smoothstep(.78,.994,arc)*(1.-smoothstep(.36,1.35,front));
                float laceFront=smoothstep(.34,.72,curl+lace*.46);
                foam=max(foam*.45,rim*(.16+.5*curl)+swash*.34*detail);
                foam+=wave*(.17+.77*laceFront);
                // Broken bubbles trail the receding crest. The optical depth
                // still comes from the same world data as the navigable shelf.
                float bubbles=smoothstep(.44,.8,curl+.21*sin(flow.x+flow.y));
                float wake=1.-smoothstep(.05,.46,abs(arc-.51));
                foam+=wake*bubbles*.34*detail*(1.-smoothstep(.22,1.42,front));
                color+=vec3(.023,.132,.095)*wave*day;
                color+=sparkle*glitter*(1.6+1.4*detail)*(1.-min(foam,1.));
                ${corals('p', '2.7*max(depth,0.)')}
                foam*=1.-bog;
                vec3 white=mix(vec3(.27,.44,.68),vec3(.91,.99,1.),smoothstep(.05,.6,day));
                ${clearShore()}
                ${swampMist}
                color=mix(color,mix(vec3(.03,.08,.14),mix(vec3(.4,.32,.4),vec3(.09,.51,.63),daylight.y),day),smoothstep(42.,192.,dist));
                gl_FragColor=vec4(color*tone,shown);
                #include <tonemapping_fragment>
                #include <colorspace_fragment>
                ${overWater}
            }`,
    });
    if (quality.ultra) {
        surface.fragmentShader = clearWater(seaLevel, heightScale);
        reflectUniforms(surface.uniforms, sky);
    }
    const water = new T.Mesh(new T.PlaneGeometry(width + 470, width + 470, 112, 112), surface);
    water.renderOrder = order.sea;
    water.rotation.x = -Math.PI / 2;
    water.position.set(width * 0.5, 0, width * 0.5);
    return water;
}

// The colours of the ground from its paint, also for the native engine (native/proba/tools/paint.mjs).
export const groundPaint = (stone, width, ultra) => `
// Every noise() below runs only where its weight is above zero. The
// picture is the same, the far half of the ground costs far less.
// Broad, quiet tones. The painted surface and the low sun draw the ground.
float detail=mix(.5,fbm(ground.xz*1.31),.42);
// Fade detail below pixel size so the sand stays still during camera movement.
float footprint=length(fwidth(ground.xz));
float closeUp=1.-smoothstep(.032,.118,footprint);
float grit=.5, grains=0.;
if (footprint < .033) grit=mix(.5,noise(ground.xz*62.),.35-.35*smoothstep(.01,.033,footprint));
if (closeUp > 0.) grains=smoothstep(.72,.825,noise(ground.xz*19.6))*closeUp*.35;
diffuseColor.rgb *= .65+.5*detail+.195*grit-.27*grains;
float sandMask=smoothstep(.04,.31,diffuseColor.r-diffuseColor.g);
${readGround(ultra)}
// Where lawn and sand meet the map colours run into one another. Break
// that haze up: tongues of grass, loose tufts, and clean sand between.
{
    float lush=1.-diffuseColor.r/max(.01,diffuseColor.g);
    float dry=smoothstep(.40,.22,diffuseColor.b/max(.01,diffuseColor.g)-.35);
    float ragged=1.1*(wideCoat.r-.52)+.55*(coat.g-.40)+1.3*closeUp*(coat.b-.30);
    float lawn=smoothstep(-.05,.07,lush-.05+.30*ragged);
    vec3 bareSoil=dot(diffuseColor.rgb,vec3(.2126,.7152,.0722))*vec3(1.24,.97,.46);
    // Bare ground in the open is pale, not mustard.
    diffuseColor.b=mix(diffuseColor.b,max(diffuseColor.b,.38*diffuseColor.r),smoothstep(-.60,-.30,lush)*(1.-smoothstep(-.06,.06,lush)));
    float between=smoothstep(-.24,-.11,lush)*(1.-smoothstep(.16,.30,lush))*dry
        // The dark ground under a tree is no lawn and no sand.
        *smoothstep(.12,.26,dot(diffuseColor.rgb,vec3(.2126,.7152,.0722)));
    vec3 turf=vec3(.86,1.,.90)*diffuseColor.rgb;
    diffuseColor.rgb=mix(diffuseColor.rgb,mix(bareSoil,turf,lawn),between);
}
// Irregular tide lines and fine blades break up the terrain between the tufts.
float strand=ground.y+.044*(detail-.5);
float wet=1.-smoothstep(.09,.31,strand);
// The mix of sand and shallow water is greenish too, but no grass grows there.
float grassMask=smoothstep(.035,.22,diffuseColor.g-diffuseColor.r)
    *(1.-smoothstep(.56,.68,diffuseColor.b/max(.01,diffuseColor.g)));
float tuft=clamp(1.3*coat.b,0.,1.);
diffuseColor.rgb*=1.+grassMask*closeUp*(.57*tuft-.29);
// Soft dents in the sand, clods and pebbles in the bare earth.
float bare=1.-grassMask, crumble=mix(.42*(coat.r-.52),1.05*(coat.g-.42),earthy);
float rise=mix(slope.r,1.25*slope.g,earthy)*(1.-.6*wet);
diffuseColor.rgb*=1.+bare*(crumble+2.1*rise+.34*patches)-.12*sandMask*smoothstep(.65,.89,detail);
diffuseColor.rgb*=mix(vec3(.85,.96,.93),vec3(1.07,1.,.91),smoothstep(.17,.8,detail));
diffuseColor.rgb *= mix(vec3(1.),vec3(.58,.65,.68),wet);
// Sand drifts and tiny pieces of shell. Stable over camera movement.
float dune=detail;
float damp=1.-smoothstep(.09,.27,strand+.135*(dune-.5));
vec3 coast=diffuseColor.rgb*vec3(.99,.89,.82)*(.74+.46*dune);
coast*=1.+.26*closeUp*(grit-.5)-.28*damp;
float crumbs=nearCoat.a-.5;
float chips=smoothstep(.08,.35,-crumbs)*closeUp*bare;
coast=mix(coast,vec3(.18,.091,.044),chips*.62);
coast+=vec3(.29,.215,.125)*(smoothstep(.72,.87,grit)+1.2*bare*smoothstep(.12,.4,crumbs))*closeUp;
// Reuse world-space blade noise to break up straight grass edges.
// Fine strands fade with distance, leaving the broad colour transition.
float verge=diffuseColor.g-diffuseColor.r+.32*(dune-.56);
float margin=smoothstep(.02,.23,verge+closeUp*.24*(tuft-.5));
float canopy=1.-smoothstep(.15,.43,diffuseColor.g);
// Small leaf clusters break up the grass in the shade. Keep the
// open sand and walkable tidal flats free of forest litter.
vec4 fallen=texture2D(leaves,ground.xz*.19)*.6;
vec3 leafLitter=mix(vec3(.122,.236,.036),vec3(.013,.083,.045),canopy);
// Sun-dried grass here, lush grass there.
leafLitter=mix(leafLitter,leafLitter*vec3(1.5,1.02,1.1),(1.-canopy)*smoothstep(-.02,.12,patches));
float flecks=fallen.r-.49*fallen.g;
leafLitter*=.32+detail*1.1+tuft*.38+flecks*.98;
float litter=smoothstep(.57,.91,fallen.r)*(.23+.77*canopy);
leafLitter+=vec3(.31,.14,.012)*litter;
// Fallen copper leaves and patches of moss interrupt the uniform
// grass tint without extending the forest across a sandy path.
float floorMask = margin*grassMask*closeUp;
float soilTone = smoothstep(.34,.69,detail+.17*tuft);
float copper = smoothstep(.35,.8,fallen.r)*fallen.g*(1.-soilTone);
leafLitter *= mix(vec3(.62,.85,1.06),vec3(1.11,1.13,.8),soilTone);
coast=mix(coast,leafLitter,margin*grassMask*.91);
coast=mix(coast,vec3(.54,.204,.039),floorMask*copper*.76);
// Blades catch the sun on one side.
coast *= 1.+margin*grassMask*(.75*slope.b+.5*patches);
${soilsPaint}
// Root shade belongs to low plants that world.js only draws near the
// castaway. Fade it out with them, leaving no dark stamps in the distance.
float rooted=1.-smoothstep(${(9 * TILE).toFixed(2)},${(11.5 * TILE).toFixed(2)},distance(ground.xz,focus.xz));
coast*=1.-vec3(.56,.45,.28)*cover*rooted*(.8+.4*detail);
coast*=1.-rootDark*rooted;
// Thin ripples over firm wet sand at the wreck, distinct from deep water.
float tidalFilm=wet*smoothstep(-.2,.14,diffuseColor.b-diffuseColor.r);
// Wet sand is cyan in the map palette. Exclude it from the
// grass sunflecks to keep the exposed ford readable at noon.
grassMask*=1.-smoothstep(.015,.13,diffuseColor.b-diffuseColor.r);
// How far the open water is, in tiles: the flats deepen toward it.
vec2 coastUv=clamp((ground.xz+${(TILE * .5).toFixed(2)})/${width},0.,1.);
vec2 chart=vec2(texture2D(surf,coastUv).r,texture2D(bogs,coastUv).r);
float inland=max(0.,127.5-255.*chart.x)/63.75, bog=chart.y;
tidalFilm*=1.-bog;
float seaward=1.-smoothstep(0.,1.9,inland+1.1*(detail-.5));
float rippleLight=0.;
if (tidalFilm > 0.) {
// Two drifting ridges make a net of light with no repeating tiles in it.
vec2 webAt=ground.xz+.35*vec2(sin(ground.z*1.6+seconds*.7),cos(ground.x*1.4-seconds*.6));
float web=(1.-abs(2.*noise(webAt*1.2+seconds*.17)-1.))*(1.-abs(2.*noise(webAt*1.95-seconds*.19+9.)-1.));
rippleLight=web*web*web*1.3*(.26+.74*closeUp);
vec3 tidalSand=vec3(.27,.66,.56)*(.64+.55*detail+.3*(coat.r-.52));
// A translucent film over warm sand on the walkable flats.
float bar=smoothstep(.22,.85,noise(ground.xz*.19+.16*detail));
vec3 bottom=mix(seaSand*vec3(.72,.80,.74)*(.60+.46*detail+.5*(coat.r-.52)),tidalSand*mix(vec3(1.),vec3(.62,.93,1.02),seaward),min(1.,.12+.5*bar+.62*seaward));
coast=mix(coast,bottom+vec3(.19,.23,.16)*rippleLight,tidalFilm*.9);
}
${seabed}
coast+=sandMask*(1.-wet)*vec3(.17,.124,.061)*(.52+.48*dune);
// Swash: a thin sheet of water runs up the shore and drains back, so
// the waterline wanders instead of tracing the terrain triangles.
float nearSea=(1.-smoothstep(.3,.65,inland))*(1.-bog);
// The broad dune pattern breaks up the repeating shell groups.
// Keep them out of the forest and let the incoming wash cover them.
float drift=sandMask*closeUp*smoothstep(.31,.59,dune)*(1.-smoothstep(.8,2.,inland));
vec3 fragments=vec3(.078,.038,.019)*fallen.a+vec3(1.18,.92,.72)*fallen.b;
coast+=drift*(fragments-coast*fallen.a);
float surge=.5+.5*sin(seconds*1.15+detail*5.+.21*ground.x+.13*ground.z);
float run=.068+.21*surge*surge+.11*(dune-.5);
float lift=ground.y+.06*(tuft-.5)+.04*(detail-.5);
// Under a film of water the wash has nothing more to wet.
nearSea*=1.-.9*tidalFilm;
float sheet=(1.-smoothstep(run-.06,run+.006,lift))*nearSea;
float lip=(1.-smoothstep(.0,.028,abs(lift-run)))*nearSea;
if (lip > 0.) lip*=.4+.6*noise(ground.xz*6.+seconds*.3);
// Clear shallow water over the sand: darker, cooler and a little glossy.
float tideline=nearSea*(1.-smoothstep(.10,.51,lift+.10*(dune-.5)))*sandMask;
coast*=1.-vec3(.49,.39,.2)*tideline;
coast=mix(coast,coast*vec3(.49,.81,.94)+vec3(.03,.15,.15),sheet*.86);
coast=mix(coast,vec3(.92,.97,.96),lip*.73);
${cliffPaint}
// Break the canopy shadow with the same leaf pattern as the ground.
// Retain cool greens under the trees and warm light in clearings.
float gaps=0.;
if (grassMask > 0. || shadeWeight > 0.) gaps=noise(ground.xz*.46+.42*detail+.046*sin(seconds*.68));
float sun=smoothstep(.42,.69,gaps+.26*flecks)*phase.x*(1.-phase.z);
coast=mix(coast,coast*vec3(.54,.87,1.16),grassMask*(1.-sun)*.66);
coast+=grassMask*sun*vec3(.092,.105,.008)*smoothstep(.3,.69,tuft);
float shelterMask=shadeWeight*(.88-.56*sun);
coast*=1.-vec3(.69,.49,.21)*shelterMask;
coast+=grassMask*vec3(.009,.025,.014)*shelterMask;
diffuseColor.rgb=coast*mix(vec3(1.),vec3(1.24,1.38,1.03),sun*grassMask);
// Broken shafts across the forest floor, cooler on Fog Island.
float patchLight=sun*grassMask*smoothstep(.22,.77,detail+.45*flecks);
totalEmissiveRadiance+=patchLight*mix(vec3(.12,.115,.018),vec3(.042,.083,.061),${stone});
// Firelight is independent of the sun and its shadow map.
totalEmissiveRadiance += vec3(1.36,.38,.049)*warmth*firePower
    *(.24+diffuseColor.rgb)*(.75+.48*detail);
`;

// `tall(x, z)` says whether the plant on a tile is a tree or bamboo, drawn at any
// distance. Low plants are culled near the castaway, so their dark footprint fades too.
// `sky` may carry the daylight `direction` and `phase` uniforms (daylight.js) for the water.
export function landscape(map, time, tone, focus = new T.Vector3(), tall = () => true, sky = {}, chips) {
    const { size, cells } = map;
    const step = 3;
    const samples = size * step;
    const heights = new Float32Array(samples ** 2);
    const shade = new Uint8Array(samples ** 2);
    const roots = new Uint8Array(samples ** 2);
    const depth = new Uint8Array(samples ** 2);
    const bed = new Uint8Array(samples ** 2), bog = new Uint8Array(2 * samples ** 2);
    const colors = new Float32Array(samples * samples * 3);
    // Each tap of the 4x4 filter is an integer number of sample steps
    // away, at most two tiles on each axis. Include the clamped borders.
    const weights = Float64Array.from({length: 8*step*step + 1},
        (_, d2) => Math.exp(-2.9 * d2 / (step*step)));
    const vertex = new T.Color();
    const region = palette(map.area);
    // Same tile order as the 4x4 retro atlas. The tidal flat (4) stays walkable.
    const soil = soilsOf(region);
    const sand = soil[0], grass = soil[1], mud = soil[8], jungle = soil[9];
    const index = (x, z) => clamp(z, 0, size - 1) * size + clamp(x, 0, size - 1);
    const level = cells.map(([t]) => (isWater(t) ? -1.32 : t === 4 ? 0.12 : t === 8 ? 0.26 : 0.5));
    // The native map stores boulders in two layers. Classify them once, before
    // sampling the surrounding tiles, so bare stones never seed green ground.
    const beds = cells.map(([t]) => bedOf(t));
    const stones = Uint8Array.from(cells, cell => cell[2] || isRockDecor(cell[1]));
    const gravel = new T.Color(0xad8562).lerp(soil[7], region.stone);
    // Each region tints its own grass and forest floor.
    const soils = cells.map(([t], k) => {
        const own = (t === 1 || t === 9 || t === 11) && regionAt(map.area, k % size, Math.floor(k / size)).soil;
        const base = soil[t] ?? sand;
        return own ? new T.Color(base.r * own[0], base.g * own[1], base.b * own[2]) : base;
    });
    const shelf = shelfDistance(size, level), islet = ['cove', 'reef', 'fog'].includes(map.area);
    // Hills and cliffs, on top of the shore profile that the water relies on.
    const hills = relief(map);
    // The tiles that reach a sample, by its place inside its own tile.
    const around = Array.from({ length: step * step }, (_, at) => {
        const u = at % step, v = Math.floor(at / step), near = [];
        for (let b = -1; b <= 2; b++) for (let a = -1; a <= 2; a++) {
            const w = weights[(u - a * step) ** 2 + (v - b * step) ** 2];
            if (!(w < 0.001)) near.push([a, b, w]);
        }
        return near;
    });
    for (let j = 0; j < samples; j++)
        for (let i = 0; i < samples; i++) {
            const x = (i - 1) / step,
                z = (j - 1) / step;
            const ix = Math.floor(x),
                iz = Math.floor(z);
            let h = 0, hill = 0, foot = Infinity, brow = 0,
                offshore = 0,
                leafWeight = 0, stoneWeight = 0,
                waterWeight = 0, flatWeight = 0,
                weight = 0, made = 0, still = 0;
            let red = 0, green = 0, blue = 0;
            for (const [da, db, w] of around[(j - 1 - iz * step) * step + i - 1 - ix * step]) {
                    const k = index(ix + da, iz + db),
                        t = cells[k][0];
                    const wet = isWater(t);
                    h += level[k] * w;
                    hill += hills[k] * w;
                    foot = Math.min(foot, hills[k]);
                    brow = Math.max(brow, hills[k]);
                    offshore += shelf[k] * w;
                    if (t === 4) flatWeight += w;
                    made += beds[k] * w;
                    if (wet) {
                        waterWeight += w;
                        if (t > 11) still += w;
                    }
                    else if (stones[k]) stoneWeight += w;
                    else if (cells[k][1]) leafWeight += w;
                    const paint = soils[k];
                    red += paint.r * w;
                    green += paint.g * w;
                    blue += paint.b * w;
                    weight += w;
            }
            vertex.setRGB(red, green, blue);
            h /= weight;
            const grain =
                Math.sin(x * 0.72 + z * 0.18) * Math.cos(0.64 * z) + 0.27 * Math.sin(x * 3.1 + z * 0.85);
            const ridge = 0.5 + 0.5 * Math.sin(0.28 * x + 0.41 * z) * Math.cos(0.44 * x - 0.32 * z);
            const [t, plant, rock, id] = cells[index(Math.round(x), Math.round(z))];
            // Shape only the transition between cells. Preserve all tile centers,
            // where the native game places Robinson, the raft and interactable items.
            const coast = waterWeight / weight;
            if (coast > 0.1 && coast < 0.9 && (i % step !== 1 || j % step !== 1)) {
                const cove = Math.sin(1.6 * x + 0.8 * z) * Math.cos(1.4 * z - 0.6 * x);
                const beach = 0.49 - coast + 0.28 * cove + 0.15 * grain;
                // A tidal flat slides under the sea without a berm at its edge.
                const flat = flatWeight / (weight - waterWeight);
                h += (Math.min(beach, beach + (.1 - .5 * coast - beach) * flat) - h) * 4 * coast * (1 - coast);
            }
            // The narrow channels and corners of the small islands: a waterline that swings through the tiles instead of
            // following their edges. The middle of every tile stays as dry or as deep as it was.
            const swings = islet && coast > .02 && coast < .98 && !flatWeight && t !== 4 && t !== 8 && !rock && (i % step !== 1 || j % step !== 1);
            if (swings) {
                const u = x + .24 * Math.sin(2.1 * z + .8 * x) + .12 * Math.sin(4.3 * z - 1.7 * x), v = z + .24 * Math.sin(2.3 * x - .6 * z + 2) + .12 * Math.sin(4.7 * x + z);
                let land = 0, all = 0;
                for (let b = iz - 2; b <= iz + 3; b++) for (let a = ix - 2; a <= ix + 3; a++) {
                    const w = Math.exp(-1.05 * ((a - u) ** 2 + (b - v) ** 2));
                    all += w;
                    if (!isWater(cells[index(a, b)][0])) land += w;
                }
                const rim = 2.1 * (land / all - .47);
                h = isWater(t) ? Math.min(.17, Math.max(h, rim)) : Math.max(-.15, Math.min(h, .1 + rim));
            }
            if ([7, 9, 10, 11, 15].includes(t)) h += ridge * 0.43;
            h += grain * 0.071;
            if (!isWater(t) && !swings) h = Math.max(0.083, h);
            // Broken ledges between the tile centres of a cliff.
            hill /= weight;
            if (brow - foot > 2 && hill > .6 && stoneWeight / weight > .3 && (i % step !== 1 || j % step !== 1))
                hill += .34 * Math.sin(x * 5.3 + 2 * Math.sin(z * 3.7)) * Math.cos(z * 4.9 + x);
            const base = h;
            h += hill - cleft(map.area, x, z);
            heights[j * samples + i] = h;
            // Only compress submerged depths below the wave trough. The ground,
            // tide, height queries and picking keep the original height samples.
            const optical = h < -.08 ? -.08 + (h + .08) * (offshore / weight / shelfTiles) : h;
            depth[j * samples + i] = clamp(Math.round(seaLevel + optical * heightScale), 0, 255);
            vertex.multiplyScalar((0.96 + 0.073 * grain) / weight);
            if (base < 0.24 && h < .5 && h > 0 && t !== 4) vertex.lerp(2 * still > waterWeight ? soil[14] : sand, 0.76);
            // Native wet sand marks the exposed ford. Keep the route clear of green edges.
            if (t === 8 && map.area === 'cove') vertex.lerp(mud, .85);
            else if (t === 9 || t === 11) vertex.lerp(jungle, Math.min(.72, leafWeight / weight));
            else vertex.lerp(grass, greenOf(t) * Math.min(.95, 2.8 * leafWeight / weight));
            const dry = t !== 4 && !(t === 8 && map.area === 'cove') && (base > .24 || hill > .3);
            if (stoneWeight && dry) {
                // A broken mineral fringe follows the rock, fading into the native soil.
                const apron = T.MathUtils.smoothstep(stoneWeight / weight, .035, .82);
                vertex.lerp(gravel, apron * (.61 + .13 * grain) * (t === 7 ? .3 : greenOf(t)));
            }
            vertex.multiplyScalar(1 - Math.min(.45, coast * 1.24));
            const radial = Math.hypot(x - Math.round(x), z - Math.round(z));
            if (plant || rock) {
                if (!stones[index(Math.round(x), Math.round(z))]) {
                    const big = rock || tall(Math.round(x), Math.round(z));
                    vertex.lerp(jungle, greenOf(t) * (big ? .61 : .3) * (1 - radial));
                    const dark = .84 * (1 - T.MathUtils.smoothstep(radial, 0, .68));
                    if (big) vertex.multiplyScalar(1 - dark);
                    else roots[j * samples + i] = 255 * dark;
                }
            } else if (id >= 0) vertex.multiplyScalar(0.54 + Math.min(0.46, radial * 1.1));
            shade[j * samples + i] = (170 * leafWeight + 220 * stoneWeight) / weight;
            bed[j * samples + i] = Math.round(255 * made / weight);
            if (still) bog[2 * (j * samples + i)] = Math.round(255 * still / waterWeight);
            // Coral lies off the beaches of the reef, and mist over all the sea around Fog Island.
            if (map.area === 'fog') bog[2 * (j * samples + i) + 1] = 255;
            else if (map.area === 'reef' && waterWeight) bog[2 * (j * samples + i) + 1] = Math.round(126 * T.MathUtils.smoothstep(1 - offshore / weight / shelfTiles, .1, .62));
            vertex.toArray(colors, (j*samples + i)*3);
        }
    const field = new T.DataTexture(depth, samples, samples, T.RedFormat);
    field.magFilter = field.minFilter = T.LinearFilter;
    field.needsUpdate = true;
    // Signed distance to the waterline, up to two tiles each way: 128..255
    // offshore, 127..0 inland. The surf keeps the same width on gentle
    // beaches and steep banks, and the swash knows how close the sea is.
    const reach = 2 * step;
    const offshore = shelfDistance(samples, heights.map(h => h > 0 ? 1 : -1), reach);
    const inland = shelfDistance(samples, heights.map(h => h > 0 ? -1 : 1), reach);
    const surf = new T.DataTexture(Uint8Array.from(offshore, (d, k) => d
        ? 128 + Math.round(127 * d / reach) : 127 - Math.round(127 * inland[k] / reach)), samples, samples, T.RedFormat);
    surf.magFilter = surf.minFilter = T.LinearFilter;
    surf.needsUpdate = true;
    // Where the water is the dark one of the swamp, and what else lies in or over it (shore.js).
    const bogs = new T.DataTexture(bog, samples, samples, T.RGFormat);
    bogs.magFilter = bogs.minFilter = T.LinearFilter;
    bogs.needsUpdate = true;
    // Build the horizontal grid directly. The ground shader uses world
    // coordinates, so a temporary plane, its UVs and two transforms are redundant.
    const positions = new Float32Array(colors.length);
    const Index = heights.length > 65535 ? Uint32Array : Uint16Array;
    const indices = new Index((samples-1)*(samples-1)*6);
    let cursor = 0;
    for (let j = 0; j < samples; j++) {
        for (let i = 0; i < samples; i++) {
            const k = j*samples+i;
            positions[3*k] = (i-1)*TILE/step;
            positions[3*k+1] = heights[k];
            positions[3*k+2] = (j-1)*TILE/step;
        }
        if (j < samples-1) cursor = gridRow(indices,cursor,samples,j*samples,(j+1)*samples-1);
    }
    const grid = new T.BufferGeometry();
    grid.setIndex(new T.BufferAttribute(indices, 1));
    grid.setAttribute('position', new T.BufferAttribute(positions, 3));
    grid.setAttribute('color', new T.BufferAttribute(colors, 3));
    grid.setAttribute('shade', new T.BufferAttribute(shade, 1, true));
    grid.setAttribute('roots', new T.BufferAttribute(roots, 1, true));
    grid.setAttribute('bed', new T.BufferAttribute(bed, 1, true));
    grid.computeVertexNormals();
    // Ground the low plants that do not cast into the directional shadow map.
    // Stamp once at placement, keeping overlapping clumps from going black.
    function shadeRoots(x, z, scale) {
        const u = x * step + 1, v = z * step + 1;
        const radius = Math.min(1.7, .82 + scale * .58);
        for (let j = Math.max(0, Math.ceil(v - radius)); j <= Math.min(samples - 1, v + radius); j++) {
            for (let i = Math.max(0, Math.ceil(u - radius)); i <= Math.min(samples - 1, u + radius); i++) {
                const d2 = (i - u) ** 2 + (j - v) ** 2;
                const occlusion = 255 * Math.min(scale, 1) * (1 - d2 / (radius * radius));
                const index = j * samples + i;
                shade[index] = Math.max(shade[index], occlusion);
            }
        }
    }
    // A soft footprint for permanent scenery beyond the sun's small shadow map.
    // Stamp once, using the stronger shadow where crowns overlap. Keep the ford
    // and water free of baked shadows when the tide changes.
    const shelter = new Uint8Array(samples*samples);
    grid.setAttribute('shelter', new T.BufferAttribute(shelter, 1, true));
    function shadeCanopy(x, z, radius, strength) {
        const u = x*step+1, v = z*step+1, r = radius*step/TILE;
        const inv = 1/(r*r);
        for (let j=Math.max(0, Math.ceil(v-r)); j<=Math.min(samples-1, v+r); j++) {
            for (let i=Math.max(0, Math.ceil(u-r)); i<=Math.min(samples-1, u+r); i++) {
                const k = j*samples+i;
                const f = 1-((u-i)**2+(v-j)**2)*inv;
                if (f<=0 || heights[k]<.08) continue;
                const tile = cells[index(Math.round((i-1)/step),Math.round((j-1)/step))][0];
                if (tile===4 || (tile===8 && map.area==='cove') || isWater(tile)) continue;
                shelter[k] = Math.max(shelter[k], 255*strength*f*f*(3-2*f));
            }
        }
    }
    const leaves = leafTexture(), soilPicture = groundPicture();
    const mat = new T.MeshLambertMaterial({ vertexColors: true });
    const hearth = new T.Vector2(-100, -100);
    mat.onBeforeCompile = (shader) => {
        shader.uniforms.firePower = firePower;
        shader.uniforms.hearth = { value: hearth };
        shader.uniforms.dayTone = tone;
        shader.uniforms.phase = sky.phase ?? { value: new T.Vector3(1,1,0) };
        shader.uniforms.seconds = time;
        shader.uniforms.leaves = { value: leaves };
        shader.uniforms.soilPicture = { value: soilPicture };
        shader.uniforms.stonePicture = { value: stonePicture() };
        shader.uniforms.sunDirection = sky.direction ?? { value: new T.Vector3(0, 1, 0) };
        shader.uniforms.focus = { value: focus };
        shader.uniforms.surf = { value: surf };
        shader.uniforms.bogs = { value: bogs };
        shader.uniforms.crag = { value: crag(map.area) };
        shader.uniforms.seaSand = { value: sand };
        shader.uniforms.cragChips = { value: chips?.() };
        shader.vertexShader =
            'attribute float shade, roots, shelter, bed; varying float cover, rootDark, shadeWeight, bedding; varying vec3 facing;\n' +
            'uniform vec2 hearth; varying float warmth; varying vec3 ground;\n' +
            shader.vertexShader.replace(
                '#include <begin_vertex>',
                `#include <begin_vertex>
                ground=position;
                facing=normal;
                cover=shade;
                bedding=bed;
                rootDark=roots;
                shadeWeight=shelter;
                vec2 delta=ground.xz-hearth;
                warmth=max(0.,1.-dot(delta,delta)/22.);
                warmth=warmth*warmth*warmth;`,
            );
        shader.fragmentShader =
            'uniform float firePower, seconds; uniform vec3 dayTone, phase; varying float warmth; varying vec3 ground;\n' +
            noise +
            'uniform sampler2D leaves, surf, bogs; uniform vec3 focus, seaSand; varying float cover, rootDark, shadeWeight;\n' + cliffHead + groundHead + soilsHead +
            shader.fragmentShader.replace('#include <normal_fragment_maps>', '#include <normal_fragment_maps>' + seabedNormal + cliffNormal).replace(
                '#include <color_fragment>',
                `#include <color_fragment>
${groundPaint(region.stone.toFixed(2), (size * TILE).toFixed(2))}            `,
            );
        if (quality.ultra) finishGround(shader, sky);
    };
    const ground = new T.Mesh(grid, mat);
    ground.receiveShadow = true;
    ground.renderOrder = order.ground;
    const sea = ocean(field, surf, bogs, size * TILE, time, tone, map, sky);
    function height(x, z) {
        const u = clamp(x * step + 1, 0, samples - 1.001),
            v = clamp(z * step + 1, 0, samples - 1.001);
        const k = Math.floor(v) * samples + Math.floor(u);
        const lerp = T.MathUtils.lerp;
        const row = (n) => lerp(heights[n], heights[n + 1], u % 1);
        return lerp(row(k), row(k + samples), v % 1);
    }
    return { ground, sea, height, field, surf, bogs, hearth, leaves, shadeRoots, shadeCanopy };
}
