// One plant out of the list of this frame: its number in `order`, its place in `places`.
struct Plant { vec3 x, y, z, at; };
Plant plantOf(int k) {
    int id = int(texelFetch(materialParams_order, ivec2(k&1023,k>>10), 0).r+.5);
    ivec2 at = ivec2((id&511)*3,id>>9);
    highp vec4 a = texelFetch(materialParams_places, at, 0), b = texelFetch(materialParams_places, at+ivec2(1,0), 0), c = texelFetch(materialParams_places, at+ivec2(2,0), 0);
    return Plant(a.xyz,b.xyz,c.xyz,vec3(a.w,b.w,c.w));
}
highp vec3 grown(Plant p, vec3 rest, vec4 foliage) {
    highp vec3 t = rest;
    float species = materialParams.kind.x;
    highp float seed = fract(dot(p.at.xz,vec2(.27639,.82719)));
    if (species > .5) {
        float y = rest.y;
        if (species < 1.5) t.x += .05*(seed-.5)*y*y;
        else {
            float neck = smoothstep(.05,5.1,y);
            t += neck*(seed-.5)*vec3(3.2,2.1,1.2);
            t.y += foliage.w*(seed-.45)*.34*length(rest.xz-vec2(1.48,.166));
        }
    }
    float limit = materialParams.kind.y*2.56*(1.-(species > .5 ? .1 : .6)*seed);
    t *= 1.-smoothstep(.84,1.,distance(p.at.xz,materialParams.focus.xz)/limit);
    vec2 breeze = vec2(.94,.34), axis = normalize(vec2(dot(p.x.xz,breeze),dot(p.z.xz,breeze)));
    highp float phase = materialParams.seconds*1.72-dot(p.at.xz,vec2(.39,.14));
    float gust = sin(phase)+.32*sin(phase*1.63+.9);
    float flutter = sin(phase*2.35+dot(rest.xz,vec2(2.6,1.9))+rest.y);
    t.xz += axis*(.207*foliage.x*gust+.093*foliage.y*flutter);
    t.y += foliage.y*(.18*flutter+.084*gust);
    return t;
}
// Which share of the pixels this model fills while it hands over to the next one (levels.js).
float shareAt(float seen, float limit) { return clamp((limit*1.18-seen)/(limit*.18),0.,1.); }
vec2 shownOf(Plant p) {
    highp float seen = materialParams.unit*length(p.y)/distance(p.at,materialParams.eye);
    vec2 swap = materialParams.kind.zw;
    return vec2(swap.y > 0. ? shareAt(seen,swap.y) : 0., swap.x > 0. ? shareAt(seen,swap.x) : 1.1);
}
