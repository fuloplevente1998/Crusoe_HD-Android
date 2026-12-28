precision highp float;
// `weather` (daylight.js): how much it rains, clouds, daylight (0 at night) and high sun; `tone` tints what has its own colours.
// The shaders of the game (art/island) in the native engine. Shared by every surface.
// LIGHT: for weak chips (Trial::LIGHT, the low tier). PLAIN: without the relief of a surface as well.
#if !defined(LIGHT)
#define LIGHT false
#endif
#if !defined(PLAIN)
#define PLAIN false
#endif
// The four texels around a point where they meet, like textureGather.
highp vec4 around4(highp sampler2D map, highp vec2 uv) {
#if defined(TARGET_VULKAN_ENVIRONMENT)
    return textureGather(map,uv);
#else
    highp ivec2 size = textureSize(map,0), at = ivec2(floor(uv*vec2(size)-.5));
    ivec2 a = (at%size+size)%size, b = ((at+1)%size+size)%size;
    return vec4(texelFetch(map,ivec2(a.x,b.y),0).r,texelFetch(map,b,0).r,texelFetch(map,ivec2(b.x,a.y),0).r,texelFetch(map,a,0).r);
#endif
}
#include "noise.glsl"
float fbm(highp vec2 p) {
    if (LIGHT) return noise(p)*.54+noise(p*2.15)*.27+.095;
    return noise(p)*.54+noise(p*2.15)*.27+noise(p*4.4)*.13+noise(p*8.9)*.06;
}
float hash1(highp vec2 p) { return textureLod(materialParams_table, (floor(p)+.5)/256., 0.).r; }
// Value noise with its slope: x is the height, yz the derivative.
vec3 swell3(highp vec2 p) {
    highp vec2 i = floor(p), f = fract(p);
    vec2 u = f*f*f*(f*(f*6.-15.)+10.), du = 30.*f*f*(f*(f-2.)+1.);
    vec4 g = around4(materialParams_table, (i+1.)/256.);
    float a = g.w, b = g.z, c = g.x, d = g.y, k = a-b-c+d;
    return vec3(a+(b-a)*u.x+(c-a)*u.y+k*u.x*u.y, du*(vec2(b-a,c-a)+k*u.yx));
}
vec2 dropRings(highp vec2 p, highp float seconds) {
    vec2 slope = vec2(0.);
    for (int i = 0; i < 2; i++) {
        highp vec2 q = p*(1.3+.6*float(i))+7.3*float(i), cell = floor(q);
        highp float beat = seconds*1.3+hash1(cell)*7.;
        vec2 spot = .28+.44*vec2(hash1(cell+floor(beat)*3.),hash1(cell-floor(beat)*5.+31.));
        vec2 d = fract(q)-spot;
        float age = fract(beat), r = length(d)+1e-4, ring = (r-age*.42)*26.;
        slope += d/r*sin(ring)*exp(-ring*ring*.12)*(1.-age);
    }
    return slope;
}
float caustic(highp vec2 p, highp float seconds) {
    highp vec2 q = p+.35*vec2(sin(p.y*1.7+seconds*.8),cos(p.x*1.5-seconds*.7));
    float a = 1.-abs(2.*noise(q*1.15+seconds*vec2(.21,.13))-1.);
    float b = 1.-abs(2.*noise(q*1.9-seconds*vec2(.16,.23)+9.)-1.);
    float net = a*b;
    return net*net*net*net*1.7;
}
highp float ditherAt() { return fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584)))); }

// Bend a normal by a procedural height, like a bump map. `p` in the same space as the normal.
vec3 embossed(vec3 n, highp vec3 p, float h) {
    if (PLAIN) return n;
    highp vec3 dx = dFdx(p), dy = dFdy(p), a = cross(dy,n), b = cross(n,dx);
    highp float det = dot(dx,a);
    highp vec3 g = sign(det)*(dFdx(h)*a+dFdy(h)*b);
    return normalize(abs(det)*n-g+vec3(0.,1e-9,0.));
}
// Sixteen texels in four reads, weighed like a box of three texels that slides.
float openAt(highp sampler2D map, highp vec2 uv, highp float e, highp float ref) {
    if (LIGHT) {
        // The four nearest in one read, softly from one to the next.
        highp vec2 to = uv/e-.5, k = floor(to);
        vec2 s = to-k;
        vec4 g = step(around4(map,(k+1.)*e),vec4(ref));
        return mix(mix(g.w,g.z,s.x),mix(g.x,g.y,s.x),s.y);
    }
    highp vec2 at = uv/e-.5, i = floor(at), f = at-i;
    vec4 a = step(around4(map,i*e),vec4(ref)), b = step(around4(map,(i+vec2(2.,0.))*e),vec4(ref));
    vec4 c = step(around4(map,(i+vec2(0.,2.))*e),vec4(ref)), d = step(around4(map,(i+2.)*e),vec4(ref));
    vec4 across = vec4(1.-f.x,1.,1.,f.x);
    vec4 rows = vec4(dot(across,vec4(a.wz,b.wz)),dot(across,vec4(a.xy,b.xy)),dot(across,vec4(c.wz,d.wz)),dot(across,vec4(c.xy,d.xy)));
    return dot(rows,vec4(1.-f.y,1.,1.,f.y))/9.;
}
// How much of the sun reaches the point: 0 in the shade.
float sunAt(highp vec3 p, vec3 n) {
    highp vec4 s = materialParams.shadowFrom*vec4(p+n*.035,1.);
    vec2 inside = smoothstep(vec2(1.),vec2(.86),abs(s.xy));
    float zone = inside.x*inside.y;
    if (zone <= 0.) return 1.;
    highp vec2 there = s.xy*.5+.5;
    // shadowOwn: where his own map begins, the texels of the large one, and those of his.
    highp vec4 own = materialParams.shadowOwn;
    highp float ref = .5-.5*s.z+.0012, e = 1./own.z;
    float open = openAt(materialParams_shadow,uvToRenderTargetUV(there),e,ref);
    // His own shadow lies in a small map of the same texels: a new one for every picture, the large one is older.
    highp vec2 his = (there*own.z-own.xy)/own.w;
    if (abs(his.x-.5) < .485 && abs(his.y-.5) < .485) open = min(open,openAt(materialParams_shadowHis,uvToRenderTargetUV(his),e*own.z/own.w,ref));
    return mix(1.,open,zone);
}
vec3 skyLight(vec3 n) { return mix(materialParams.earthColor,materialParams.skyColor,.5+.5*n.y); }

// The palette of the sky without its ridges, birds and stars, for what mirrors it.
vec3 skyMirror(vec3 r) {
    float y = max(r.y,0.), over = materialParams.weather.y, day = materialParams.weather.z, high = materialParams.weather.w, dusk = day*(1.-high);
    vec3 low = mix(vec3(.05,.11,.2),mix(vec3(1.,.55,.3),vec3(.86,.93,.9),high),day);
    vec3 mid = mix(vec3(.025,.07,.16),mix(vec3(.46,.42,.6),vec3(.20,.62,.9),high),day);
    vec3 top = mix(vec3(.008,.025,.075),mix(vec3(.07,.13,.38),vec3(.03,.28,.66),high),day);
    vec3 c = mix(mix(low,mid,smoothstep(0.,.3+.12*dusk,y)),top,smoothstep(.2,.9,y));
    float cloud = smoothstep(.47,.7,noise(r.xz/(y+.16)*1.7+4.));
    c = mix(c,mix(vec3(.07,.1,.16),mix(vec3(1.,.68,.5),vec3(.96,.98,1.),high),day),cloud*.62);
    return mix(c,vec3(.36,.42,.47)*mix(.15,1.,day),.8*over);
}
// The sunlit air up to a distance: shafts.mat keeps the sum at four of them, softened by soft.mat.
vec3 sunlitAir(highp float d) {
    if (LIGHT) return vec3(0.);
    vec4 s = textureLod(materialParams_shafts,uvToRenderTargetUV(getNormalizedPhysicalViewportCoord().xy),0.);
    float sum = d < 6. ? s.x*d/6. : d < 16. ? mix(s.x,s.y,(d-6.)*.1) : d < 36. ? mix(s.y,s.z,(d-16.)*.05) : mix(s.z,s.w,min(1.,(d-36.)/36.));
    return materialParams.sunColor*.942*min(1.,sum);
}
#include "far.glsl"
// Haze, corner shade, cloud shadows and low mist, in the order of the game's post.js. `far` is farOf of that place.
vec3 inFar(vec3 c, vec4 far, highp float way, float shaded) {
    // A slope too steep for its pixel must not blaze.
    c = mix(clamp(c,vec3(0.),vec3(12.)),materialParams.fog.rgb,far.x);
#if (defined(BLEND_MODE_OPAQUE) || defined(BLEND_MODE_MASKED)) && !defined(VARIANT_HAS_SSR) && !defined(VARIANT_DEPTH)
    if (!LIGHT && frameUniforms.aoSamplingQualityAndEdgeDistance >= 0.) {
        float free = textureLod(sampler0_ssao, vec3(uvToRenderTargetUV(getNormalizedPhysicalViewportCoord().xy),0.), 0.).r;
        c *= mix(vec3(1.),vec3(.20,.27,.40),(1.-free)*shaded);
    }
#endif
    c *= mix(vec3(1.),vec3(.68,.76,.90),far.y);
    vec3 mist = mix(vec3(.44,.63,.70),vec3(1.,.80,.54),far.w)*mix(vec3(.10,.16,.27),vec3(1.),materialParams.weather.z)*materialParams.tone;
    return mix(c,mist,far.z)+sunlitAir(way);
}
// `haze`: how much of the weather lies over it; the open water has none on a clear day.
vec3 inHaze(vec3 c, highp vec3 p, float shaded, float haze) { return inFar(c,farOf(p,haze),distance(p,materialParams.eye),shaded); }
vec3 inAir(vec3 c, highp vec3 p, float shaded) { return inHaze(c,p,shaded,1.); }
