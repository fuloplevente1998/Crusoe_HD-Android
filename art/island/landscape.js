import { leafTexture } from './foliage.js';
import * as T from 'three';

export const TILE = 2.56;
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
                vec3 col = mix(vec3(1.,.904,.645),vec3(.095,.648,.908),smoothstep(0.,.21,y));
                col = mix(col,vec3(.016,.273,.661),smoothstep(.15,.83,y));
                vec2 plane = r.xz / (y+.035);
                float n = fbm(plane*.84+vec2(time*.013,16.));
                float cloud = smoothstep(.54,.65,n)*smoothstep(.019,.12,y);
                col = mix(col,mix(vec3(.754,.91,.98),vec3(1.,.985,.864),smoothstep(.52,.67,n)),cloud);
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
                point.y += .037*sin(point.x*1.6+time*1.7)+.031*sin(point.z*2.4-time*1.2);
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
                // Signed beach height interpolates across the waterline, even at low tide.
                float bed = texture2D(field,clamp(uv,vec2(0.),vec2(1.))).r;
                float depth = (point.y + (${seaLevel}.-255.*bed)/${heightScale}.)*.8;
                float edge = max(abs(uv.x-.5),abs(uv.y-.5))-.5;
                depth = mix(depth,1.,smoothstep(0.,7.,edge*width));
                float dist = length(point-cameraPosition);
                float n = fbm(p*vec2(.71,1.42)+vec2(.166,-.19)*time);
                float bank=fbm(p*.41)-.46;
                float pool=depth*(.59+.41*smoothstep(14.,55.,dist))+.26*bank+.12*n;
                // A broken curling crest travels towards land and drains back in thin strands.
                float shallows=1.-smoothstep(.13,.74,depth);
                float curl=noise(p*vec2(3.2,4.1)+n*3.-time*.36);
                float wash=depth+.14*bank+.12*(n-.5)+.07*(curl-.5);
                float front=.08+.054*sin(1.68*time+bank*5.);
                float foam=1.-smoothstep(front-.04,front+.012,wash);
                float crest=sin(wash*14.+1.68*time+bank*2.);
                foam+=shallows*smoothstep(.76,.985,crest)*smoothstep(.32,.68,curl);
                foam+=.48*shallows*smoothstep(.59,.82,curl)*smoothstep(.4,.62,n);
                vec2 flow=p*3.1+vec2(n*3.+time*.5,-n*2.-time*.37);
                float light=abs(sin(flow.x+sin(flow.y))+cos(flow.y+sin(flow.x*.8)));
                // Broad blue reflections survive at a distance. Fade subpixel sparkles.
                float glint=noise(vec2(p.x*2.4+.67*time,p.y*9.+n*5.));
                float sparkle=smoothstep(.72,.93,glint)*smoothstep(.38,.67,n);
                // Sunlit sand showing through the water, with a second web of foam.
                vec3 color=mix(sandbar,turquoise,smoothstep(.0,.32,pool));
                color=mix(color,deep,smoothstep(.26,.88,pool+.17*bank));
                float web=1.-smoothstep(.012,.14,light);
                color+=vec3(.17,.24,.18)*web*(.19+.57*shallows);
                color+=vec3(.94,.92,.79)*sparkle*.56*(1.-smoothstep(.07,.32,length(fwidth(p))))+vec3(.018,.1,.11)*smoothstep(.39,.75,n);
                foam+=shallows*(web*.54+.52*smoothstep(.72,.93,crest)*curl);
                color=mix(color,vec3(.94,1.,.97),clamp(foam*(.22+.83*curl),0.,1.));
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
    const colors = [];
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
    for (let j = 0; j < samples; j++)
        for (let i = 0; i < samples; i++) {
            const x = (i - 1) / step,
                z = (j - 1) / step;
            const ix = Math.floor(x),
                iz = Math.floor(z);
            let h = 0,
                leafWeight = 0,
                waterWeight = 0,
                weight = 0;
            vertex.set(0);
            for (let b = iz - 1; b <= iz + 2; b++)
                for (let a = ix - 1; a <= ix + 2; a++) {
                    const k = index(a, b),
                        t = cells[k][0];
                    const w = Math.exp(-2.9 * ((x - a) ** 2 + (z - b) ** 2));
                    if (w < 0.001) continue;
                    const wet = isWater(t);
                    const base = soil[t] ?? sand;
                    h += level[k] * w;
                    if (wet) waterWeight += w;
                    else if (cells[k][1] || cells[k][2]) leafWeight += w;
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
            if ([7, 9, 10, 11, 15].includes(t)) h += ridge * 0.43;
            h += grain * 0.071;
            if (!isWater(t)) h = Math.max(0.083, h);
            heights[j * samples + i] = h;
            depth[j * samples + i] = clamp(Math.round(seaLevel + h * heightScale), 0, 255);
            vertex.multiplyScalar((0.96 + 0.073 * grain) / weight);
            if (h < 0.24 && h > 0 && t !== 4) vertex.lerp(sand, 0.76);
            // Native wet sand marks the exposed ford. Keep the route clear of green edges.
            if (t === 8 && map.area === 'cove') vertex.lerp(mud, .85);
            else if (t === 9 || t === 11) vertex.lerp(jungle, Math.min(.72, leafWeight / weight));
            else vertex.lerp(grass, Math.min(t === 7 ? .38 : .95, 2.8 * leafWeight / weight));
            vertex.multiplyScalar(1 - Math.min(.45, coast * 1.24));
            const radial = Math.hypot(x - Math.round(x), z - Math.round(z));
            if (plant || rock) {
                vertex.lerp(jungle, 0.61 * (1 - radial));
                vertex.multiplyScalar(.16 + .84 * T.MathUtils.smoothstep(radial, 0, .68));
            } else if (id >= 0) vertex.multiplyScalar(0.54 + Math.min(0.46, radial * 1.1));
            shade[j * samples + i] = 170 * leafWeight / weight;
            colors.push(vertex.r, vertex.g, vertex.b);
        }
    const field = new T.DataTexture(depth, samples, samples, T.RedFormat);
    field.magFilter = field.minFilter = T.LinearFilter;
    field.needsUpdate = true;
    const w = ((samples - 1) * TILE) / step;
    const grid = new T.PlaneGeometry(w, w, samples - 1, samples - 1);
    grid.rotateX(-Math.PI / 2);
    grid.translate(w / 2 - TILE / step, 0, w / 2 - TILE / step);
    for (let i = 0; i < heights.length; i++) grid.attributes.position.setY(i, heights[i]);
    grid.setAttribute('color', new T.Float32BufferAttribute(colors, 3));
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
            'uniform float seconds; uniform vec3 dayTone; varying float warmth; varying vec3 ground;\n' +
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
            float margin=smoothstep(.02,.23,diffuseColor.g-diffuseColor.r+.32*(dune-.56));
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
            float wash=sin(ground.x*3.1+detail*4.+seconds)+cos(ground.z*4.4-seconds*.81);
            coast=mix(coast,vec3(.23,.61,.49)*(.7+.4*detail)+.27*(1.-smoothstep(.0,.21,abs(wash))),tidalFilm*.73);
            // Broken patches of sunlight under the canopy, anchored in world space.
            float sun=smoothstep(.57,.84,noise(ground.xz*.52+.32*detail))*grassMask;
            diffuseColor.rgb=coast*mix(vec3(1.),vec3(1.48,1.3,1.03),sun*dayTone.r);
            diffuseColor.rgb+=vec3(.79,.231,.038)*warmth*(1.15-dayTone.r);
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
