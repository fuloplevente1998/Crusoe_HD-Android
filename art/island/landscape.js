import { leafTexture } from './foliage.js';
import * as T from 'three';
import { firePower } from './fire.js';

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
        sand: 0xffdc96, grass: 0x9aba50, jungle: 0x488447, stone: 0,
        shallows: [.48,.64,.41], lagoon: [.014,.54,.43], deep: [.004,.19,.32],
    },
    cove: {
        sand: 0xf6e2b8, grass: 0xa7be54, jungle: 0x64853e, stone: .32,
        shallows: [.54,.66,.48], lagoon: [.036,.49,.42], deep: [.008,.18,.29],
    },
    reef: {
        sand: 0xffedc4, grass: 0x9aca57, jungle: 0x498457, stone: .78,
        shallows: [.42,.82,.65], lagoon: [.012,.65,.59], deep: [.008,.23,.42],
    },
    // Fog Island: cooler, mistier greens and grey rock.
    fog: {
        sand: 0xf2e3bc, grass: 0x8fb573, jungle: 0x3f7355, stone: .9,
        shallows: [.4,.68,.6], lagoon: [.02,.42,.42], deep: [.01,.16,.3],
    },
};
export const palette = area => palettes[area] ?? palettes.island;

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
        uniforms: { time, sunDir: light.direction, tone: light.tone },
        side: T.BackSide,
        depthWrite: false,
        vertexShader: `
            varying vec3 ray;
            void main(){
                ray = position;
                gl_Position = projectionMatrix * mat4(mat3(viewMatrix)) * vec4(ray,1.);
            }`,
        fragmentShader: `
            varying vec3 ray;
            uniform vec3 sunDir, tone;
            uniform float time;
            ${noise}
            void main(){
                vec3 r = normalize(ray);
                float y = max(r.y,0.);
                vec3 col = mix(vec3(1.,.83,.55),vec3(.16,.66,.9),smoothstep(0.,.18,y));
                col = mix(col,vec3(.02,.32,.72),smoothstep(.12,.8,y));
                col += vec3(.32,.14,.02)*(1.-smoothstep(0.,.16,y));
                vec2 plane = r.xz / (y+.035);
                float n = fbm(plane*.84+vec2(time*.013,16.));
                float cloud = smoothstep(.54,.65,n)*smoothstep(.019,.12,y);
                float n2 = fbm(plane*.31+vec2(time*.006+7.,3.));
                float cloud2 = smoothstep(.58,.72,n2)*smoothstep(.03,.2,y)*.55;
                col = mix(col,mix(vec3(.754,.91,.98),vec3(1.,.985,.864),smoothstep(.52,.67,n)),cloud);
                col = mix(col,vec3(.92,.96,1.),cloud2*(1.-cloud));
                float glow = max(dot(r,sunDir),0.);
                col += vec3(.71,.39,.135) * pow(glow,12.) + vec3(1.,.84,.5)*pow(glow,520.);
                // Distant volcanic ridges: two atmospheric layers, fixed in world space.
                vec2 ridgeRay = normalize(r.xz);
                float peaks = fbm(ridgeRay*8.6+.5);
                float ridge = .28*max(peaks-.38,0.)+.01;
                float nearRidge = .26*max(fbm(ridgeRay*5.7+22.)-.46,0.);
                float haze = smoothstep(.0,.13,y);
                col = mix(col,mix(vec3(.58,.8,.82),vec3(.21,.49,.59),haze),smoothstep(y,y+.003,ridge));
                col = mix(col,mix(vec3(.31,.66,.67),vec3(.06,.35,.4),haze),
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
                    col=mix(col,vec3(.055,.175,.209),bird);
                }
                gl_FragColor=vec4(col*tone,1.);
                #include <colorspace_fragment>
            }`,
    });
    const dome = new T.Mesh(new T.SphereGeometry(290, 32, 18), material);
    dome.renderOrder = -1;
    dome.frustumCulled = false;
    return dome;
}

// Distance to the nearest shore, capped at four tiles. Two sweeps at native
// map resolution keep the shelf continuous around headlands and in channels.
const shelfTiles = 4;
function shelfDistance(size, level) {
    const distance = Float32Array.from(level, h => h < 0 ? shelfTiles : 0);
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

function ocean(field, width, time, tone, map) {
    const region = palette(map.area);
    const surface = new T.ShaderMaterial({
        uniforms: {
            time, tone, field: { value: field }, width: { value: width },
            sandbar: { value: new T.Vector3(...region.shallows) },
            turquoise: { value: new T.Vector3(...region.lagoon) },
            deep: { value: new T.Vector3(...region.deep) },
        },
        vertexShader: `
            varying vec3 point;
            uniform float time;
            void main(){
                point=(modelMatrix*vec4(position,1.)).xyz;
                // Long, crossing swells are resolved by the existing coarse mesh.
                point.y += .042*sin(dot(point.xz,vec2(.31,.18))+time*1.35)
                         + .026*sin(dot(point.xz,vec2(-.21,.35))-time*1.07)
                         + .014*sin(dot(point.xz,vec2(.53,-.44))+time*2.03);
                gl_Position=projectionMatrix*viewMatrix*vec4(point,1.);
            }`,
        fragmentShader: `
            varying vec3 point;
            uniform float time, width;
            uniform vec3 tone;
            uniform sampler2D field;
            ${noise}
            uniform vec3 sandbar, turquoise, deep;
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
                float pool=depth+.19*bank;
                float shallows=1.-smoothstep(.17,.72,depth);
                vec3 color=mix(sandbar*vec3(.69,.86,.92),turquoise,smoothstep(.0,.32,pool));
                color=mix(color,deep*vec3(.82,.78,.85),smoothstep(.31,.97,pool));

                // Crosswind breaks long ripples into short sky reflections.
                vec2 wind=mat2(.94,-.34,.34,.94)*p;
                float swell=noise(wind*vec2(.43,1.17)+vec2(.15,-.4)*time);
                vec2 drift=wind*vec2(1.46,4.6)+vec2(.38*time,2.4*swell-time);
                float ripple=noise(drift);
                float glint=noise(drift*2.1+vec2(-time,swell*3.));
                float sky=1.-clamp((cameraPosition.y-point.y)/max(dist,.01),0.,1.);
                color+=vec3(.055,.16,.21)*(sky*sky+.51*smoothstep(.42,.81,swell));
                color*=.79+.42*ripple;
                color+=vec3(.76,.88,1.)*detail*smoothstep(.61,.95,glint)*smoothstep(.45,.82,ripple);

                // Broken fronts roll toward decreasing depth. Fine lace dissolves
                // behind each crest instead of tracing a fixed border around land.
                float curl=noise(p*3.9+swell*2.8-time*.37);
                float wash=depth+.11*bank+.092*(swell-.5)+.044*(curl-.5);
                float phase=wash*20.+time*1.88+bank*2.;
                float crest=sin(phase);
                float breaker=smoothstep(.56,.98,crest)*smoothstep(.23,.74,curl+.28*(swell-.5));
                float runup=1.-smoothstep(-.032,.073,wash-.05*sin(time*1.88+bank*2.));
                float foam=shallows*max(breaker,.52*runup)*(.24+.76*curl);
                vec2 flow=p*3.1+vec2(swell*3.+time*.5,-swell*2.-time*.37);
                float light=abs(sin(flow.x+sin(flow.y))+cos(flow.y+sin(flow.x*.8)));
                float lace=1.-smoothstep(.012,.15,light);
                color+=vec3(.21,.32,.19)*lace*shallows*detail*(.5+.5*crest);
                foam+=shallows*detail*lace*smoothstep(.18,.86,crest)*.57;
                // Thin out the foam where it meets the exposed tidal flat.
                foam*=.21+.79*smoothstep(-.01,.14,depth+.065*(swell-.5));
                // Sun caustics dance on the shallow sand under the surface.
                vec2 ca = p*2.6 + vec2(swell*2.2+time*.35, -swell*1.7-time*.28);
                float caustic = pow(1.-abs(sin(ca.x+sin(ca.y*1.3))*cos(ca.y+sin(ca.x*.8))), 3.);
                color += vec3(.34,.42,.3)*caustic*shallows*detail;
                // Fresnel sky sheen at grazing angles.
                color = mix(color, vec3(.36,.68,.86), sky*sky*.38);
                color=mix(color,vec3(.93,.995,1.),min(foam*1.18,.94));
                color=mix(color,vec3(.09,.51,.63),smoothstep(42.,192.,dist));
                gl_FragColor=vec4(color*tone,1.);
                #include <colorspace_fragment>
            }`,
    });
    const water = new T.Mesh(new T.PlaneGeometry(width + 470, width + 470, 200, 200), surface);
    water.rotation.x = -Math.PI / 2;
    water.position.set(width * 0.5, 0, width * 0.5);
    return water;
}

export function landscape(map, time, tone) {
    const { size, cells } = map;
    const step = 3;
    const samples = size * step;
    const heights = new Float32Array(samples ** 2);
    const shade = new Uint8Array(samples ** 2);
    const depth = new Uint8Array(samples ** 2);
    const colors = new Float32Array(samples * samples * 3);
    // Each tap of the 4x4 filter is an integer number of sample steps
    // away, at most two tiles on each axis. Include the clamped borders.
    const weights = Float64Array.from({length: 8*step*step + 1},
        (_, d2) => Math.exp(-2.9 * d2 / (step*step)));
    const vertex = new T.Color();
    const region = palette(map.area);
    // Same tile order as the 4x4 retro atlas. The tidal flat (4) stays walkable.
    const soil = [
        region.sand, region.grass, 0xd19160, 0xcbb671,
        0xa2dfd8, 0x508781, 0x508781, 0xb5aa94,
        0xe4c593, region.jungle, 0xa07048, 0x2d683a,
        0x508781, 0x508781, 0x508781, 0x796256,
    ].map(rgb => new T.Color(rgb));
    const sand = soil[0], grass = soil[1], mud = soil[8], jungle = soil[9];
    const tint = new T.Color();
    const index = (x, z) => clamp(z, 0, size - 1) * size + clamp(x, 0, size - 1);
    const level = cells.map(([t]) => (isWater(t) ? -1.32 : t === 4 ? 0.12 : t === 8 ? 0.26 : 0.5));
    // The native map stores boulders in two layers. Classify them once, before
    // sampling the surrounding tiles, so bare stones never seed green ground.
    const stones = Uint8Array.from(cells, cell => cell[2] || isRockDecor(cell[1]));
    const gravel = new T.Color(0xad8562).lerp(soil[7], region.stone);
    const shelf = shelfDistance(size, level);
    for (let j = 0; j < samples; j++)
        for (let i = 0; i < samples; i++) {
            const x = (i - 1) / step,
                z = (j - 1) / step;
            const ix = Math.floor(x),
                iz = Math.floor(z);
            let h = 0,
                offshore = 0,
                leafWeight = 0, stoneWeight = 0,
                waterWeight = 0,
                weight = 0;
            vertex.set(0);
            for (let b = iz - 1; b <= iz + 2; b++)
                for (let a = ix - 1; a <= ix + 2; a++) {
                    const k = index(a, b),
                        t = cells[k][0];
                    const dx = i-1-a*step, dz = j-1-b*step;
                    const w = weights[dx*dx + dz*dz];
                    if (w < 0.001) continue;
                    const wet = isWater(t);
                    const base = soil[t] ?? sand;
                    h += level[k] * w;
                    offshore += shelf[k] * w;
                    if (wet) waterWeight += w;
                    else if (stones[k]) stoneWeight += w;
                    else if (cells[k][1]) leafWeight += w;
                    vertex.add(tint.copy(base).multiplyScalar(w));
                    weight += w;
                }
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
                const beach = 0.47 - coast + 0.23 * cove + 0.095 * grain;
                h += (beach - h) * 4 * coast * (1 - coast);
            }
            const offCenter = Math.min(1, Math.hypot(x-Math.round(x), z-Math.round(z)) * 2.2);
            // Keep the ground flatter around trees and placed items; the
            // extra relief belongs on open terrain (Levi, test87 feedback).
            const relief = plant || id >= 0 ? 0.35 : 1;
            if ([7, 9, 10, 11, 15].includes(t)) h += ridge * (0.43 + 0.22 * offCenter * relief);
            // Gentle dune berm just behind the waterline, never on tile centers.
            if (coast > 0.12 && coast < 0.62 && !isWater(t))
                h += 0.11 * Math.sin((coast - 0.12) / 0.5 * Math.PI) * offCenter * relief;
            h += grain * 0.071;
            if (!isWater(t)) h = Math.max(0.083, h);
            heights[j * samples + i] = h;
            // Only compress submerged depths below the wave trough. The ground,
            // tide, height queries and picking keep the original height samples.
            const optical = h < -.08 ? -.08 + (h + .08) * (offshore / weight / shelfTiles) : h;
            depth[j * samples + i] = clamp(Math.round(seaLevel + optical * heightScale), 0, 255);
            vertex.multiplyScalar((0.96 + 0.073 * grain) / weight);
            if (h < 0.24 && h > 0 && t !== 4) vertex.lerp(sand, 0.76);
            // Native wet sand marks the exposed ford. Keep the route clear of green edges.
            if (t === 8 && map.area === 'cove') vertex.lerp(mud, .85);
            else if (t === 9 || t === 11) vertex.lerp(jungle, Math.min(.72, leafWeight / weight));
            else vertex.lerp(grass, Math.min(t === 7 ? .38 : .95, 2.8 * leafWeight / weight));
            const dry = t !== 4 && !(t === 8 && map.area === 'cove') && h > .24;
            if (stoneWeight && dry) {
                // A broken mineral fringe follows the rock, fading into the native soil.
                const apron = T.MathUtils.smoothstep(stoneWeight / weight, .035, .82);
                vertex.lerp(gravel, apron * (.61 + .13 * grain));
            }
            vertex.multiplyScalar(1 - Math.min(.45, coast * 1.24));
            const radial = Math.hypot(x - Math.round(x), z - Math.round(z));
            if (plant || rock) {
                if (!stones[index(Math.round(x), Math.round(z))]) {
                    vertex.lerp(jungle, .61 * (1 - radial));
                    vertex.multiplyScalar(.16 + .84 * T.MathUtils.smoothstep(radial, 0, .68));
                }
            } else if (id >= 0) vertex.multiplyScalar(0.54 + Math.min(0.46, radial * 1.1));
            shade[j * samples + i] = (170 * leafWeight + 220 * stoneWeight) / weight;
            vertex.toArray(colors, (j*samples + i)*3);
        }
    const field = new T.DataTexture(depth, samples, samples, T.RedFormat);
    field.magFilter = field.minFilter = T.LinearFilter;
    field.needsUpdate = true;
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
            if (i === samples-1 || j === samples-1) continue;
            // Keep the original diagonal, winding and row-major draw ranges.
            indices[cursor++] = k;
            indices[cursor++] = k+samples;
            indices[cursor++] = k+1;
            indices[cursor++] = k+samples;
            indices[cursor++] = k+samples+1;
            indices[cursor++] = k+1;
        }
    }
    const grid = new T.BufferGeometry();
    grid.setIndex(new T.BufferAttribute(indices, 1));
    grid.setAttribute('position', new T.BufferAttribute(positions, 3));
    grid.setAttribute('color', new T.BufferAttribute(colors, 3));
    grid.setAttribute('shade', new T.BufferAttribute(shade, 1, true));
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
    const leaves = leafTexture();
    const mat = new T.MeshLambertMaterial({ vertexColors: true });
    const hearth = new T.Vector2(-100, -100);
    mat.onBeforeCompile = (shader) => {
        shader.uniforms.firePower = firePower;
        shader.uniforms.hearth = { value: hearth };
        shader.uniforms.dayTone = tone;
        shader.uniforms.seconds = time;
        shader.uniforms.leaves = { value: leaves };
        shader.vertexShader =
            'attribute float shade; varying float cover;\n' +
            'uniform vec2 hearth; varying float warmth; varying vec3 ground;\n' +
            shader.vertexShader.replace(
                '#include <begin_vertex>',
                `#include <begin_vertex>
                ground=position;
                cover=shade;
                vec2 delta=ground.xz-hearth;
                warmth=max(0.,1.-dot(delta,delta)/22.);
                warmth=warmth*warmth*warmth;`,
            );
        shader.fragmentShader =
            'uniform float firePower, seconds; uniform vec3 dayTone; varying float warmth; varying vec3 ground;\n' +
            noise +
            'uniform sampler2D leaves; varying float cover;\n' +
            shader.fragmentShader.replace(
                '#include <color_fragment>',
                `#include <color_fragment>
            float detail=fbm(ground.xz*1.91);
            // Fade detail below pixel size so the sand stays still during camera movement.
            float footprint=length(fwidth(ground.xz));
            float closeUp=1.-smoothstep(.032,.118,footprint);
            float grit=mix(.5,noise(ground.xz*62.),1.-smoothstep(.01,.033,footprint));
            float grains=smoothstep(.72,.825,noise(ground.xz*19.6))*closeUp;
            diffuseColor.rgb *= .65+.5*detail+.195*grit-.27*grains;
            float sandMask=smoothstep(.04,.31,diffuseColor.r-diffuseColor.g);
            float ridges=sin(dot(ground.xz,vec2(3.1,13.8))+detail*6.+sin(ground.x*3.));
            // Irregular tide lines and fine blades break up the terrain between the tufts.
            float strand=ground.y+.044*(detail-.5);
            float wet=1.-smoothstep(.09,.31,strand);
            float grassMask=smoothstep(.035,.22,diffuseColor.g-diffuseColor.r);
            vec2 blades=mat2(.91,-.41,.41,.91)*ground.xz*vec2(16.,5.);
            float tuft=noise(blades+detail*2.);
            diffuseColor.rgb*=1.+grassMask*closeUp*(.57*tuft-.29);
            diffuseColor.rgb*=1.+sandMask*((.03+.06*closeUp)*ridges-.12*smoothstep(.65,.89,detail));
            diffuseColor.rgb+=vec3(.11,.092,.055)*sandMask*wet*max(0.,ridges);
            diffuseColor.rgb*=mix(vec3(.85,.96,.93),vec3(1.07,1.,.91),smoothstep(.17,.8,detail));
            vec2 ripple=ground.xz*vec2(5.,3.);
            diffuseColor.rgb *= 1.+.037*sin(ripple.x+detail*6.)*cos(ripple.y+detail*3.);
            diffuseColor.rgb *= mix(vec3(1.),vec3(.58,.65,.68),wet);
            // Sand drifts and tiny pieces of shell. Stable over camera movement.
            float dune=detail;
            float damp=1.-smoothstep(.09,.27,strand+.135*(dune-.5));
            vec3 coast=diffuseColor.rgb*vec3(.99,.835,.704)*(.74+.46*dune);
            coast*=1.+.26*closeUp*(grit-.5)-.28*damp;
            float chips=smoothstep(.79,.91,tuft)*closeUp;
            coast=mix(coast,vec3(.18,.091,.044),chips*.39);
            coast+=vec3(.29,.215,.125)*smoothstep(.72,.87,grit)*closeUp;
            // Reuse world-space blade noise to break up straight grass edges.
            // Fine strands fade with distance, leaving the broad colour transition.
            float verge=diffuseColor.g-diffuseColor.r+.32*(dune-.56);
            float margin=smoothstep(.02,.23,verge+closeUp*.24*(tuft-.5));
            float canopy=1.-smoothstep(.15,.43,diffuseColor.g);
            // Small leaf clusters break up the grass in the shade. Keep the
            // open sand and walkable tidal flats free of forest litter.
            vec2 fallen=texture2D(leaves,ground.xz*.19).rg;
            vec3 leafLitter=mix(vec3(.14,.28,.028),vec3(.013,.083,.045),canopy);
            float flecks=fallen.r-.49*fallen.g;
            leafLitter*=.32+detail*1.1+tuft*.38+flecks*.98;
            float litter=smoothstep(.57,.91,fallen.r)*(.23+.77*canopy);
            leafLitter+=vec3(.31,.14,.012)*litter;
            coast=mix(coast,leafLitter,margin*grassMask*.91);
            coast*=1.-vec3(.56,.45,.28)*cover*(.8+.4*detail);
            // Thin ripples over firm wet sand at the wreck, distinct from deep water.
            float tidalFilm=wet*smoothstep(.04,.16,diffuseColor.b-diffuseColor.r);
            float wash=sin(ground.x*2.7+detail*5.+seconds)+cos(ground.z*4.4+detail*2.-seconds*.81);
            float rippleLight=(1.-smoothstep(.0,.26,abs(wash)))*(.26+.74*closeUp);
            vec3 tidalSand=vec3(.21,.57,.45)*(.64+.55*detail)+vec3(.17,.24,.21)*rippleLight;
            tidalSand+=vec3(.17,.24,.19)*(1.-smoothstep(.01,.13,strand));
            coast=mix(coast,tidalSand,tidalFilm*.73);
            // Broken patches of sunlight under the canopy, anchored in world space.
            float sun=smoothstep(.57,.84,noise(ground.xz*.52+.32*detail))*grassMask;
            // Painted meadow patches and warm dry-grass drifts.
            float meadow = fbm(ground.xz*.23+4.7);
            coast = mix(coast, coast*vec3(1.22,1.08,.62), grassMask*smoothstep(.55,.78,meadow)*.5);
            coast = mix(coast, coast*vec3(.72,1.05,.78), grassMask*(1.-smoothstep(.24,.44,meadow))*.45);
            // Exposed rock strata on steep slopes, banded by height.
            float slope = 1.-clamp(normalize(vNormal).y,0.,1.);
            float rockMask = smoothstep(.16,.42,slope);
            float strata = .5+.5*sin(ground.y*22.+detail*5.);
            vec3 rockCol = mix(vec3(.32,.27,.23),vec3(.55,.48,.4),strata)*(.8+.4*detail);
            coast = mix(coast, rockCol, rockMask*.85);
            // Sand sparkle in close-up.
            float sparkle = smoothstep(.93,.99,noise(ground.xz*140.))*sandMask*closeUp;
            coast += vec3(.35,.3,.2)*sparkle;
            diffuseColor.rgb=coast*mix(vec3(1.),vec3(1.48,1.3,1.03),sun*dayTone.r);
            // Firelight is independent of the sun and its shadow map.
            totalEmissiveRadiance += vec3(1.05,.31,.045)*warmth*firePower
                *(.24+diffuseColor.rgb)*(.75+.48*detail);
            `,
            );
    };
    const ground = new T.Mesh(grid, mat);
    ground.receiveShadow = true;
    const sea = ocean(field, size * TILE, time, tone, map);
    function height(x, z) {
        const u = clamp(x * step + 1, 0, samples - 1.001),
            v = clamp(z * step + 1, 0, samples - 1.001);
        const k = Math.floor(v) * samples + Math.floor(u);
        const lerp = T.MathUtils.lerp;
        const row = (n) => lerp(heights[n], heights[n + 1], u % 1);
        return lerp(row(k), row(k + samples), v % 1);
    }
    return { ground, sea, height, field, hearth, leaves, shadeRoots };
}
