import * as T from 'three';

// Shared by the ultra shaders: last frame at half size (linear colour, view
// depth in alpha) with the matrix it was drawn with, and the rain level.
// post.js fills it, water and wet ground read it for their reflections.
export const mirror = {
    picture: { value: null },
    matrix: { value: new T.Matrix4() },
    ready: { value: 0 },
    rain: { value: 0 },
};

export function reflectUniforms(uniforms, sky) {
    uniforms.mirrorPicture = mirror.picture;
    uniforms.mirrorMatrix = mirror.matrix;
    uniforms.mirrorReady = mirror.ready;
    uniforms.rain = mirror.rain;
    uniforms.skyPhase = sky?.phase ?? { value: new T.Vector3(1, 1, 0) };
}

// Needs `noise` from landscape.js in front of it.
export const reflection = /* glsl */ `
uniform sampler2D mirrorPicture;
uniform mat4 mirrorMatrix;
uniform float mirrorReady, rain;
uniform vec3 skyPhase;
// The palette of sky() without its ridges, birds and stars.
vec3 skyMirror(vec3 r) {
    float day = skyPhase.x, high = skyPhase.y, dusk = day*(1.-high);
    vec3 low = mix(vec3(.05,.11,.2), mix(vec3(1.,.55,.3),vec3(.86,.93,.9),high), day);
    vec3 mid = mix(vec3(.025,.07,.16), mix(vec3(.46,.42,.6),vec3(.20,.62,.9),high), day);
    vec3 top = mix(vec3(.008,.025,.075), mix(vec3(.07,.13,.38),vec3(.03,.28,.66),high), day);
    float y = max(r.y,0.);
    vec3 c = mix(mix(low,mid,smoothstep(0.,.3+.12*dusk,y)),top,smoothstep(.2,.9,y));
    float cloud = smoothstep(.47,.7,noise(r.xz/(y+.16)*1.7+4.));
    c = mix(c,mix(vec3(.07,.1,.16),mix(vec3(1.,.68,.5),vec3(.96,.98,1.),high),day),cloud*.62);
    return mix(c,vec3(.36,.42,.47)*mix(.15,1.,day),.8*skyPhase.z);
}
// March the reflected ray through last frame's depth. Alpha fades at the rim
// of the picture and where the ray leaves what the camera could see.
vec4 mirrorTrace(vec3 p, vec3 r, float jitter) {
    if (mirrorReady < .5) return vec4(0.);
    float t = .12+.2*jitter, before = 0.;
    for (int i = 0; i < 18; i++) {
        vec4 c = mirrorMatrix*vec4(p+r*t,1.);
        vec2 uv = c.xy/c.w*.5+.5;
        if (c.w <= 0. || abs(uv.x-.5) > .5 || abs(uv.y-.5) > .5) break;
        float gap = c.w-textureLod(mirrorPicture,uv,0.).a, thick = .5+.7*(t-before);
        if (gap > .03+.0015*c.w && gap < thick) {
            float sure = 1.-smoothstep(.45*thick,thick,gap);
            float lo = before, hi = t;
            for (int k = 0; k < 4; k++) {
                float m = .5*(lo+hi);
                c = mirrorMatrix*vec4(p+r*m,1.);
                uv = c.xy/c.w*.5+.5;
                if (c.w > textureLod(mirrorPicture,uv,0.).a) hi = m; else lo = m;
            }
            vec2 rim = smoothstep(vec2(.5),vec2(.4),abs(uv-.5));
            return vec4(textureLod(mirrorPicture,uv,0.).rgb,rim.x*rim.y*sure);
        }
        before = t;
        t = t*1.24+.16;
    }
    return vec4(0.);
}
// Value noise with its slope: x is the height, yz the derivative.
vec3 swell3(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f*f*f*(f*(f*6.-15.)+10.), du = 30.*f*f*(f*(f-2.)+1.);
    float a = hash(i), b = hash(i+vec2(1,0)), c = hash(i+vec2(0,1)), d = hash(i+1.);
    float k = a-b-c+d;
    return vec3(a+(b-a)*u.x+(c-a)*u.y+k*u.x*u.y, du*(vec2(b-a,c-a)+k*u.yx));
}
// Rings that spread from raindrops: one drop per cell, a new spot every beat.
vec2 dropRings(vec2 p, float seconds) {
    vec2 slope = vec2(0.);
    for (int i = 0; i < 2; i++) {
        vec2 q = p*(1.3+.6*float(i))+7.3*float(i), cell = floor(q);
        float beat = seconds*1.3+hash(cell)*7.;
        vec2 spot = .28+.44*vec2(hash(cell+floor(beat)*1.7),hash(cell-floor(beat)*2.3));
        vec2 d = fract(q)-spot;
        float age = fract(beat), r = length(d)+1e-4;
        float ring = (r-age*.42)*26.;
        slope += d/r*sin(ring)*exp(-ring*ring*.12)*(1.-age);
    }
    return slope;
}
// Two warped ridges cross into the bright net of light on a sandy bed.
float caustic(vec2 p, float seconds) {
    vec2 q = p+.35*vec2(sin(p.y*1.7+seconds*.8),cos(p.x*1.5-seconds*.7));
    float a = 1.-abs(2.*noise(q*1.15+seconds*vec2(.21,.13))-1.);
    float b = 1.-abs(2.*noise(q*1.9-seconds*vec2(.16,.23)+9.)-1.);
    float net = a*b;
    return net*net*net*net*1.7;
}
`;

// Bend a view-space normal by a procedural height, like a bump map.
export const relief = /* glsl */ `
vec3 embossed(vec3 n, float h) {
    vec3 dx = dFdx(-vViewPosition), dy = dFdy(-vViewPosition);
    vec3 a = cross(dy,n), b = cross(n,dx);
    float det = dot(dx,a);
    vec3 g = sign(det)*(dFdx(h)*a+dFdy(h)*b);
    return normalize(abs(det)*n-g);
}
`;
