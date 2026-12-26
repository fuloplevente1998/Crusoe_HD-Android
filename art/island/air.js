import * as T from 'three';
import { mirror } from './glint.js';

// Life in the air of the ultra tier: rain, pollen and fireflies, butterflies.
// Positions are a fixed hash inside a box that wraps around Robinson, so
// nothing is simulated or uploaded per frame beyond a few uniforms.
const hash = seed => { const n = Math.sin(seed * 91.17) * 43758.5453; return n - Math.floor(n); };

function instanced(geometry, count, parts, material) {
    const mesh = new T.InstancedBufferGeometry();
    mesh.index = geometry.index;
    for (const key in geometry.attributes) mesh.setAttribute(key, geometry.attributes[key]);
    const seeds = new Float32Array(count * 4);
    for (let i = 0; i < seeds.length; i++) seeds[i] = hash(i + parts);
    mesh.setAttribute('seed', new T.InstancedBufferAttribute(seeds, 4));
    mesh.instanceCount = count;
    const object = new T.Mesh(mesh, material);
    object.frustumCulled = false;
    object.castShadow = object.receiveShadow = false;
    return object;
}

const wrap = `
    vec3 wrapped(vec3 p, vec3 around, vec3 box) { return around+mod(p-around+.5*box,box)-.5*box; }`;

export function atmosphere(light) {
    const root = new T.Group();
    const seconds = { value: 0 }, focus = { value: new T.Vector3() }, pixels = { value: 1 };
    const tone = light.tone, phase = light.phase;
    const strip = new T.PlaneGeometry(1, 1);

    const rain = instanced(new T.PlaneGeometry(1, 1, 1, 2), 1500, 3, new T.ShaderMaterial({
        uniforms: { seconds, focus, tone, amount: mirror.rain },
        side: T.DoubleSide, transparent: true, depthWrite: false,
        vertexShader: `
            attribute vec4 seed; uniform float seconds, amount; uniform vec3 focus; varying float edge, fade;
            ${wrap}
            void main() {
                vec3 wind = vec3(1.9,-19.-5.*seed.w,.8);
                vec3 p = wrapped(seed.xyz*vec3(34.,17.,34.)+wind*seconds,focus+vec3(0.,6.,0.),vec3(34.,17.,34.));
                vec3 along = normalize(wind), eye = normalize(cameraPosition-p);
                vec3 side = normalize(cross(along,eye));
                float range = distance(cameraPosition,p);
                p += side*position.x*(.010+.0011*range)+along*position.y*(.7+.5*seed.w);
                edge = 1.-abs(position.y)*2.;
                fade = amount*smoothstep(1.5,5.,range)*step(seed.w,.45+.55*amount)*step(0.,p.y);
                // Drops that do not fall now are folded away instead of drawn clear.
                gl_Position = fade > 0. ? projectionMatrix*viewMatrix*vec4(p,1.) : vec4(2.,2.,2.,1.);
            }`,
        fragmentShader: `
            varying float edge, fade; uniform vec3 tone;
            void main() { gl_FragColor = vec4(vec3(.74,.85,.95)*max(tone,vec3(.3)),fade*edge*.42); }`,
    }));

    const motes = instanced(strip, 220, 11, new T.ShaderMaterial({
        uniforms: { seconds, focus, tone, phase },
        transparent: true, depthWrite: false, blending: T.AdditiveBlending,
        vertexShader: `
            attribute vec4 seed; uniform float seconds; uniform vec3 focus, phase; varying vec2 q; varying vec3 glow;
            ${wrap}
            void main() {
                float t = seconds*(.5+seed.w)+seed.x*40.;
                vec3 p = seed.xyz*vec3(26.,5.,26.)+vec3(.5*sin(t*.7)+.32*seconds,.35*sin(t*.9+seed.z*9.),.5*cos(t*.6));
                p = wrapped(p,vec3(focus.x,2.7,focus.z),vec3(26.,5.,26.));
                float night = 1.-smoothstep(.05,.5,phase.x);
                // Fireflies stay low and blink in their own time.
                p.y = mix(p.y,.3+p.y*.38,night);
                float blink = smoothstep(.25,.95,sin(t*1.7+seed.y*30.));
                float dusk = phase.x*(1.-phase.y);
                vec3 pollen = vec3(1.,.84,.5)*(.16+.30*dusk)*(.5+.5*sin(t*2.));
                glow = mix(pollen,vec3(1.5,1.9,.42)*blink*step(seed.w,.45),night)*(1.-.8*phase.z);
                vec2 rim = abs(p.xz-focus.xz)/13.;
                glow *= 1.-smoothstep(.75,1.,max(rim.x,rim.y));
                q = position.xy*2.;
                vec4 view = viewMatrix*vec4(p,1.);
                view.xy += position.xy*mix(.055+.05*seed.w,.34,night);
                gl_Position = projectionMatrix*view;
            }`,
        fragmentShader: `
            varying vec2 q; varying vec3 glow;
            void main() {
                float r = dot(q,q);
                if (r > 1.) discard;
                float core = exp(-r*9.)+.22*(1.-r)*(1.-r);
                gl_FragColor = vec4(glow*core,1.);
            }`,
    }));

    // Two wings hinged on the body line, x is the distance from the hinge.
    const wing = new T.BufferGeometry();
    wing.setAttribute('position', new T.Float32BufferAttribute([
        0, 0, .05, 1, 0, .62, .82, 0, -.02, 0, 0, .05, .82, 0, -.02, .58, 0, -.62, 0, 0, .05, .58, 0, -.62, 0, 0, -.22,
        0, 0, .05, -.82, 0, -.02, -1, 0, .62, 0, 0, .05, -.58, 0, -.62, -.82, 0, -.02, 0, 0, .05, 0, 0, -.22, -.58, 0, -.62,
    ], 3));
    const butterflies = instanced(wing, 16, 29, new T.ShaderMaterial({
        uniforms: { seconds, focus, tone, phase },
        side: T.DoubleSide,
        vertexShader: `
            attribute vec4 seed; uniform float seconds; uniform vec3 focus; varying vec3 paint; varying vec2 q;
            ${wrap}
            void main() {
                float t = seconds*(.35+.25*seed.w)+seed.x*60.;
                vec3 way = vec3(2.4*sin(t)+1.1*sin(t*2.7),.45*sin(t*3.1)+.22*sin(t*7.),2.4*cos(t*.8)+1.1*cos(t*2.3));
                vec3 step2 = vec3(2.4*cos(t)+2.97*cos(t*2.7),0.,-1.92*sin(t*.8)-2.53*sin(t*2.3));
                vec3 home = wrapped(seed.xyz*vec3(24.,1.,24.),vec3(focus.x,1.,focus.z),vec3(24.,2.,24.));
                vec3 forward = normalize(step2), right = vec3(forward.z,0.,-forward.x);
                float beat = .25+1.05*abs(sin(seconds*(9.+4.*seed.w)+seed.y*20.));
                float size = .105+.05*seed.z;
                vec3 p = home+way*.8+vec3(0.,.6,0.);
                p += size*(right*position.x*cos(beat)+vec3(0.,1.,0.)*abs(position.x)*sin(beat)+forward*position.z);
                paint = seed.w < .33 ? vec3(.02,.22,.86) : seed.w < .66 ? vec3(1.,.36,.03) : vec3(1.,.82,.16);
                q = position.xz;
                gl_Position = projectionMatrix*viewMatrix*vec4(p,1.);
            }`,
        fragmentShader: `
            varying vec3 paint; varying vec2 q; uniform vec3 tone;
            void main() {
                // Dark margins and a pale spot near each tip.
                float edge = smoothstep(.62,.92,length(q*vec2(.86,1.1)));
                vec3 c = mix(paint*1.25,vec3(.02,.015,.02),max(edge,1.-smoothstep(.02,.09,abs(q.x))));
                c = mix(c,vec3(.95),1.-smoothstep(.04,.08,distance(abs(q),vec2(.80,.42))));
                gl_FragColor = vec4(c*tone,1.);
            }`,
    }));
    root.add(rain, motes, butterflies);
    // Weather 2 is rain and 3 a storm (WeatherSystem). Ease between states.
    let wet;
    return {
        root,
        update(hero, time, dt, weather) {
            const goal = weather === 3 ? 1 : weather === 2 ? .62 : 0;
            wet = wet === undefined ? goal : T.MathUtils.damp(wet, goal, .8, dt);
            if (Math.abs(wet - goal) < .004) wet = goal;
            mirror.rain.value = wet;
            seconds.value = time;
            focus.value.copy(hero);
            rain.visible = wet > .01;
            motes.visible = wet < .3;
            butterflies.visible = light.phase.value.y > .45 && weather !== 4 && wet < .05;
        },
    };
}
