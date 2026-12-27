import * as T from 'three';
import { noise } from './landscape.js';
import { grade } from './grade.js';
import { mirror } from './glint.js';
import { nearShare } from './hut-hide.js';

// The ultra pipeline. The island is drawn once into a multisampled HDR target.
// Everything after that works at half size or less, except the last pass:
//   small   colour and view depth, also next frame's reflections (glint.js)
//   veil    contact shade (red) and sun shafts through the leaves (green, marched at a quarter)
//   bloom   four shrinking levels, added back on the way up
//   screen  shade, clouds, shafts, glow and the shared colour grade
const vertexShader = /* glsl */ `
varying vec2 uv0;
void main() { uv0 = uv; gl_Position = vec4(position.xy,0.,1.); }`;

const unproject = /* glsl */ `
uniform mat4 unprojection, cameraWorld;
uniform float close;
// View position at a point of the picture, from the depth buffer value there.
vec3 viewAt(vec2 uv, float d) {
    // Inside the hut its walls and what is in it take the first share of the depths (hut-hide.js).
    d = d < close ? d/close : (d-close)/(1.-close);
    vec4 p = unprojection*vec4(vec3(uv,d)*2.-1.,1.);
    return p.xyz/p.w;
}
`;
// The veil carries the distance along in two of its channels, so that smoothing it reads one
// texture instead of two. Steps of a hundredth of a unit, up to 512.
const carry = /* glsl */ `
vec2 packAway(float z) {
    float v = clamp(z/512.,0.,.9999)*255.;
    return vec2(floor(v)/255.,fract(v));
}
float away(vec2 p) { return (p.x+p.y/255.)*512.; }
`;
const ditherAt = 'fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))))';

function pass(fragmentShader, uniforms) {
    return new T.ShaderMaterial({ vertexShader, fragmentShader, uniforms, depthTest: false, depthWrite: false });
}

// Two samples a pixel: four cost the phone more than they show at its pixel density,
// and what they cost is worth more as resolution.
export const SAMPLES = 2;

// three.js puts the shared grade into the pass that reaches the screen as well,
// so every function of this copy needs a name of its own.
export const ownGrade = grade.replaceAll('CustomToneMapping', 'graded').replaceAll('calmGreen', 'gradedGreen');

// Null when the WebView cannot render to a float target. `veiled` asks for the veil.
export function postPipeline(renderer, light, veiled = true) {
    const wide = renderer.extensions.has('EXT_color_buffer_float');
    if (!wide && !renderer.extensions.has('EXT_color_buffer_half_float')) return null;
    // Eleven bits per channel hold the scene at half the memory of RGBA16F.
    const scene = new T.WebGLRenderTarget(4, 4, {
        format: wide ? T.RGBFormat : T.RGBAFormat, type: wide ? T.UnsignedInt101111Type : T.HalfFloatType,
        samples: SAMPLES, depthTexture: new T.DepthTexture(4, 4, T.UnsignedIntType),
    });
    const target = (type = T.HalfFloatType) => new T.WebGLRenderTarget(4, 4, { type, depthBuffer: false });
    const small = target(), veilRaw = target(T.UnsignedByteType), veilHalf = target(T.UnsignedByteType), veil = target(T.UnsignedByteType);
    const shafts = target(T.UnsignedByteType), grid = { value: new T.Vector2() }, lens = { value: new T.Vector4() };
    const levels = [target(), target(), target(), target()];
    const pixel = { value: new T.Vector2() }, unprojection = { value: new T.Matrix4() };
    const cameraWorld = { value: new T.Matrix4() }, shadowMap = { value: null }, shadowMatrix = { value: new T.Matrix4() };
    const time = { value: 0 }, focus = { value: new T.Vector3() }, haze = { value: 0 };
    const beam = { value: new T.Vector3() };
    const depth = { value: scene.depthTexture }, picture = { value: scene.texture };
    const shared = { close: nearShare, pixel, unprojection, cameraWorld, depth, sunDir: light.direction, phase: light.phase, tone: light.tone };

    const shrink = pass(`
        varying vec2 uv0;
        uniform sampler2D picture, depth;
        uniform vec2 pixel;
        ${unproject}
        void main() {
            vec3 c = vec3(0.);
            for (int i = 0; i < 4; i++) {
                vec2 o = (vec2(i&1,i>>1)*2.-1.)*pixel;
                c += min(texture2D(picture,uv0+o).rgb,vec3(6.));
            }
            float d = texture2D(depth,uv0).r;
            gl_FragColor = vec4(c*.25,-viewAt(uv0,d).z);
        }`, { ...shared, picture });

    // Both read the distance that `small` keeps, not the depth buffer: a quarter of the texels,
    // and most neighbours are already at hand when the chip asks for them.
    const nearness = `
        varying vec2 uv0;
        uniform sampler2D small;
        uniform vec2 grid;
        uniform vec4 lens;
        vec3 viewOf(vec2 uv) {
            float z = texelFetch(small,ivec2(clamp(uv,vec2(0.),vec2(.9999))*grid),0).a;
            return vec3((uv*2.-1.+lens.zw)*lens.xy*z,-z);
        }`;
    const seen = { small: { value: small.texture }, grid, lens };

    // A spiral of samples, turned as a whole at each pixel: no sine for every one of them.
    const TAPS = 7;
    const spiral = [...Array(TAPS)].map((_, i) => [Math.cos(i * 2.4), Math.sin(i * 2.4)].map(v => (v * (i + .5) / TAPS).toFixed(5)));
    const shadePass = pass(`
        ${nearness}
        ${carry}
        const vec2 spiral[${TAPS}] = vec2[](${spiral.map(p => `vec2(${p})`).join()});
        void main() {
            vec3 p = viewOf(uv0);
            float shade = 0.;
            if (p.z > -70.) {
                // The nearer neighbour on each axis keeps edges out of the normal.
                vec2 e = 1./grid;
                vec3 r = viewOf(uv0+vec2(e.x,0.))-p, l = p-viewOf(uv0-vec2(e.x,0.));
                vec3 t = viewOf(uv0+vec2(0.,e.y))-p, b = p-viewOf(uv0-vec2(0.,e.y));
                vec3 n = normalize(cross(abs(r.z) < abs(l.z) ? r : l, abs(t.z) < abs(b.z) ? t : b));
                // About one unit wide on the ground.
                vec2 reach = 1.15*.5/lens.xy/-p.z;
                float turn = ${ditherAt}*6.2832, c = cos(turn), s = sin(turn);
                for (int i = 0; i < ${TAPS}; i++) {
                    vec2 k = spiral[i];
                    vec3 v = viewOf(uv0+vec2(k.x*c-k.y*s,k.x*s+k.y*c)*reach)-p;
                    float len = dot(v,v);
                    shade += max(0.,dot(n,v)/sqrt(len+1e-4)-.12)*max(0.,1.-len*.42);
                }
                shade = clamp(shade*${(2.4 / TAPS).toFixed(4)},0.,1.)*smoothstep(70.,45.,-p.z);
            }
            gl_FragColor = vec4(shade,0.,packAway(-p.z));
        }`, seen);

    // Beams have no sharp edges of their own: a quarter of the size is enough for them.
    const MARCH = 9;
    const shaftPass = pass(`
        #include <packing>
        ${nearness}
        uniform sampler2D shadowMap;
        uniform mat4 shadowMatrix, cameraWorld;
        uniform vec3 sunDir;
        uniform float haze, seconds;
        ${noise}
        void main() {
            vec3 p = viewOf(uv0);
            float jitter = ${ditherAt};
            // March from the lens to the surface, counting the sunlit air.
            float shaft = 0.;
            vec3 eye = cameraWorld[3].xyz, world = (cameraWorld*vec4(p,1.)).xyz;
            vec3 ray = world-eye;
            float far = min(length(ray),72.);
            ray = normalize(ray);
            // Only the slab of moist air above the ground scatters light.
            float enter = max(0.,(eye.y-9.)/max(.05,-ray.y));
            float span = far-enter;
            if (span > 0.) {
                for (int i = 0; i < ${MARCH}; i++) {
                    vec3 q = eye+ray*(enter+span*(float(i)+jitter)/${MARCH}.);
                    vec4 s = shadowMatrix*vec4(q,1.);
                    vec3 c = s.xyz/s.w;
                    vec2 inside = smoothstep(vec2(.5),vec2(.38),abs(c.xy-.5));
                    float zone = inside.x*inside.y;
                    float lit = zone > 0. ? step(c.z,unpackRGBAToDepth(texture2D(shadowMap,c.xy))) : 1.;
                    // Under a crown the light falls in beams. Open air stays clear.
                    float mist = .55+.9*noise(q.xz*.33+q.y*.2+vec2(seconds*.11,0.));
                    shaft += mix(.30,lit,zone)*mist*exp(-.24*max(q.y,0.));
                }
                shaft *= span/${MARCH}.*.05*haze;
                float toSun = dot(ray,sunDir);
                shaft *= .55+1.5*pow(max(0.,.5+.5*toSun),4.);
            }
            gl_FragColor = vec4(clamp(shaft,0.,1.),0.,0.,1.);
        }`, { ...seen, cameraWorld, sunDir: light.direction, shadowMap, shadowMatrix, haze, seconds: time });

    // The dither repeats every few pixels: a depth-aware box hides it, first along the
    // rows, then along the columns. The beams come in with the first of the two.
    const soften = (veil, more, beams) => pass(`
        varying vec2 uv0;
        uniform sampler2D veil, shafts;
        uniform vec2 grid;
        ${carry}
        void main() {
            ivec2 at = ivec2(gl_FragCoord.xy), last = ivec2(grid)-1;
            vec4 here = texelFetch(veil,at,0);
            float z = away(here.ba), total = 0., wide = 0., shaft = 0.;
            vec2 sum = vec2(0.);
            for (int i = -2; i <= 2; i++) {
                ivec2 q = clamp(at+ivec2(${beams ? 'i,0' : '0,i'}),ivec2(0),last);
                vec4 near = i == 0 ? here : texelFetch(veil,q,0);
                float w = 1./(.02+abs(away(near.ba)-z)/(1.+.05*z));
                sum += near.rg*w;
                total += w;
                ${beams ? 'if (i != -1 && i != 1) { shaft += texture2D(shafts,(vec2(q)+.5)/grid).r*w; wide += w; }' : ''}
            }
            sum /= total;
            gl_FragColor = vec4(${beams ? 'sum.r,shaft/wide' : 'sum'},here.ba);
        }`, { grid, veil: { value: veil.texture }, ...more });
    const alongRows = soften(veilRaw, { shafts: { value: shafts.texture } }, true), alongColumns = soften(veilHalf, {}, false);

    const glowIn = { value: null }, glowStep = { value: new T.Vector2() }, first = { value: 0 };
    const glowDown = pass(`
        varying vec2 uv0;
        uniform sampler2D source;
        uniform vec2 pixel;
        uniform float first;
        vec3 tap(vec2 o) {
            vec3 c = texture2D(source,uv0+o*pixel).rgb;
            // Only the light above the midtones spills, brightest first.
            float top = max(c.r,max(c.g,c.b));
            return mix(c,c*smoothstep(.72,1.5,top),first);
        }
        void main() {
            vec3 c = tap(vec2(0.))*.25;
            c += (tap(vec2(1.,1.))+tap(vec2(-1.,1.))+tap(vec2(1.,-1.))+tap(vec2(-1.,-1.)))*.125;
            c += (tap(vec2(2.,0.))+tap(vec2(-2.,0.))+tap(vec2(0.,2.))+tap(vec2(0.,-2.)))*.0625;
            gl_FragColor = vec4(c,1.);
        }`, { source: glowIn, pixel: glowStep, first });
    const glowUp = pass(`
        varying vec2 uv0;
        uniform sampler2D source;
        uniform vec2 pixel;
        void main() {
            vec3 c = texture2D(source,uv0).rgb*.25;
            for (int i = 0; i < 4; i++) {
                vec2 o = vec2(i < 2 ? float(i)*2.-1. : 0., i < 2 ? 0. : float(i)*2.-5.);
                vec2 q = vec2(i&1,i>>1)*2.-1.;
                c += texture2D(source,uv0+o*pixel).rgb*.125+texture2D(source,uv0+q*pixel).rgb*.0625;
            }
            gl_FragColor = vec4(c*.85,1.);
        }`, { source: glowIn, pixel: glowStep });
    glowUp.blending = T.AdditiveBlending;

    const screen = pass(`
        varying vec2 uv0;
        uniform sampler2D picture, depth, veil, glow;
        uniform vec2 pixel;
        uniform vec3 sunDir, phase, tone, beam;
        uniform float seconds, rain;
        #define toneMappingExposure 1.
        ${unproject}
        ${noise}
        ${ownGrade}
        void main() {
            vec3 c = texture2D(picture,uv0).rgb;
            // Bring back the crispness that multisampled foliage loses.
            vec3 n = texture2D(picture,uv0+vec2(0.,pixel.y)).rgb, s = texture2D(picture,uv0-vec2(0.,pixel.y)).rgb;
            vec3 e = texture2D(picture,uv0+vec2(pixel.x,0.)).rgb, w = texture2D(picture,uv0-vec2(pixel.x,0.)).rgb;
            vec3 low = min(c,min(min(n,s),min(e,w))), high = max(c,max(max(n,s),max(e,w)));
            c = clamp(c+(c*4.-n-s-e-w)*.11,low,high);

            float d = texture2D(depth,uv0).r;
            vec3 view = viewAt(uv0,d), world = (cameraWorld*vec4(view,1.)).xyz;
            vec2 air = texture2D(veil,uv0).rg;
            float land = step(d,.99999), away = -view.z;
            // Shade gathers at contacts and between leaves, and stays blue.
            c *= mix(vec3(1.),vec3(.20,.27,.40),air.r*land);
            // Broad cloud shadows drift over land, trees and water alike.
            vec2 drift = (world.xz+sunDir.xz/max(sunDir.y,.3)*(30.-world.y))*.021+seconds*vec2(.016,.007);
            float cloud = smoothstep(.50,.66,noise(drift)*.7+noise(drift*2.3+4.)*.3);
            c *= mix(vec3(1.),vec3(.68,.76,.90),cloud*land*phase.y*(1.-phase.z)*.85);
            // Low mist far away, tinted by the sun where the view meets it.
            vec3 ray = normalize(world-cameraWorld[3].xyz);
            float toSun = pow(max(0.,.5+.5*dot(ray,sunDir)),5.);
            float mist = land*(1.-exp(-max(0.,away-26.)*.011))*exp(-.10*max(world.y,0.));
            c = mix(c,mix(vec3(.44,.63,.70),vec3(1.,.80,.54),toSun)*mix(vec3(.10,.16,.27),vec3(1.),phase.x)*tone,
                mist*(.16+.12*(1.-phase.y)+.05*rain));
            c += beam*air.g;
            c += texture2D(glow,uv0).rgb*.17;
            c = graded(c);
            // A touch more depth than the shared grade, and darker corners.
            float luma = dot(c,vec3(.2126,.7152,.0722));
            c = max(mix(vec3(luma),c,1.13),0.);
            c = mix(c,gradedGreen(c),.4);
            c = mix(c,c*c*(3.-2.*c),.16);
            vec2 q = uv0-.5;
            c *= 1.-.42*smoothstep(.18,.62,dot(q,q)*1.25);
            c = mix(c*12.92,1.055*pow(max(c,vec3(1e-5)),vec3(1./2.4))-.055,step(vec3(.0031308),c));
            c += (${ditherAt}-.5)/255.;
            gl_FragColor = vec4(c,1.);
        }`, { ...shared, picture, veil: { value: veil.texture }, glow: { value: levels[0].texture }, beam,
        seconds: time, rain: mirror.rain });

    const quad = new T.Mesh(new T.PlaneGeometry(2, 2), screen), stage = new T.Scene(), flat = new T.OrthographicCamera();
    quad.frustumCulled = false;
    stage.add(quad);
    function draw(material, output) {
        quad.material = material;
        renderer.setRenderTarget(output);
        renderer.render(stage, flat);
    }

    const size = new T.Vector2();
    let width = 0, height = 0;
    function resize() {
        renderer.getDrawingBufferSize(size);
        if (size.x === width && size.y === height) return;
        width = size.x;
        height = size.y;
        scene.setSize(width, height);
        const half = n => [Math.max(1, Math.ceil(width / n)), Math.max(1, Math.ceil(height / n))];
        for (const t of [small, veilRaw, veilHalf, veil]) t.setSize(...half(2));
        shafts.setSize(...half(4));
        grid.value.set(small.width, small.height);
        levels.forEach((t, i) => t.setSize(...half(4 << i)));
        pixel.value.set(1 / width, 1 / height);
        mirror.ready.value = 0;
        if (!veiled) empty(veil);
    }

    let beams = true;
    function empty(target) {
        renderer.setRenderTarget(target);
        renderer.clear();
        renderer.setRenderTarget(null);
    }

    const warm = new T.Vector3();
    function render(world, camera, sun, seconds, hero, weather) {
        resize();
        renderer.info.autoReset = false;
        renderer.info.reset();
        const { autoClear } = renderer;
        renderer.setRenderTarget(scene);
        renderer.render(world, camera);

        const { x: day, y: high, z: overcast } = light.phase.value;
        time.value = seconds;
        focus.value.copy(hero);
        unprojection.value.copy(camera.projectionMatrixInverse);
        cameraWorld.value.copy(camera.matrixWorld);
        shadowMap.value = sun.shadow.map?.texture ?? null;
        shadowMatrix.value.copy(sun.shadow.matrix);
        // Morning and evening air glows, noon is clear, moonlight is faint.
        haze.value = shadowMap.value ? (.13 - .03 * high + .40 * day * (1 - high)) * (1 - .8 * overcast)
            + (weather === 4 ? .5 : 0) : 0;
        warm.set(sun.color.r, sun.color.g, sun.color.b).multiplyScalar(sun.intensity * .30);
        beam.value.copy(warm);

        draw(shrink, small);
        if (veiled) {
            const { elements } = camera.projectionMatrix;
            lens.value.set(1 / elements[0], 1 / elements[5], elements[8], elements[9]);
            draw(shadePass, veilRaw);
            // Nothing to march through at night or under thick cloud.
            const sunny = haze.value > .01;
            if (sunny) draw(shaftPass, shafts);
            else if (beams) empty(shafts);
            beams = sunny;
            draw(alongRows, veilHalf);
            draw(alongColumns, veil);
        }
        let source = small;
        levels.forEach((level, i) => {
            glowIn.value = source.texture;
            glowStep.value.set(1 / source.width, 1 / source.height);
            first.value = i ? 0 : 1;
            draw(glowDown, level);
            source = level;
        });
        renderer.autoClear = false;
        for (let i = levels.length - 1; i; i--) {
            glowIn.value = levels[i].texture;
            glowStep.value.set(1 / levels[i].width, 1 / levels[i].height);
            draw(glowUp, levels[i - 1]);
        }
        renderer.autoClear = autoClear;
        draw(screen, null);

        mirror.picture.value = small.texture;
        mirror.matrix.value.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse);
        mirror.ready.value = 1;
    }
    // Has the shaders of a new model translated before it is first seen.
    function prepare(model, camera, world) {
        renderer.setRenderTarget(scene);
        const done = renderer.compileAsync(model, camera, world);
        renderer.setRenderTarget(null);
        return done;
    }
    // For trials.js.
    function smooth(samples) {
        scene.samples = samples;
        scene.dispose();
    }
    function shades(on) {
        veiled = on;
        empty(veil);
    }
    return { render, prepare, smooth, shades };
}
